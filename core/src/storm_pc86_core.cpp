#include "storm_pc86_core.h"
#include "storm_windos_core.h"

#include "bochs.h"
#include "bxversion.h"
#include "param_names.h"
#include "cpu/cpu.h"
#include "iodev/iodev.h"
#include "pc_system.h"
#include "iodev/sound/soundmod.h"
#include "iodev/sound/soundlow.h"
#include "gui/gui.h"
#include "gui/siminterface.h"
#include "gui/font/vga.bitmap.h"
#include "libretro.h"

#include <algorithm>
#include <atomic>
#include <cctype>
#include <chrono>
#include <condition_variable>
#include <csetjmp>
#include <cstring>
#include <deque>
#include <filesystem>
#include <mutex>
#include <string>
#include <thread>
#include <vector>

namespace fs = std::filesystem;

/* Forward declarations from Bochs core (bochs/main.cc) */
extern int  bx_init_main(int argc, char *argv[]);
extern void bx_init_hardware(void);
extern int  bx_begin_simulation(int argc, char *argv[]);
extern void bx_stop_simulation(void);
extern int  bx_atexit(void);
extern void bx_cleanup_options(void);

namespace {

constexpr int32_t PC86_MAX_W = 1280;
constexpr int32_t PC86_MAX_H = 1024;
constexpr size_t  PC86_AUDIO_RING_FRAMES = 32768;
constexpr size_t  PC86_AUDIO_RING_MASK = PC86_AUDIO_RING_FRAMES - 1;

struct PendingKeyEvent {
    Bit32u bx_key;
    bool pressed;
};

struct Pc86SharedState {
    std::mutex mu;
    std::thread sim_thread;
    std::atomic<bool> active{false};
    std::atomic<bool> stop_requested{false};
    std::atomic<bool> sim_ready{false};
    std::atomic<bool> first_frame_ready{false};
    std::mutex frame_cv_mu;
    std::condition_variable frame_cv;
    std::atomic<uint64_t> frame_seq{0};

    /* Video framebuffer in RGBA8888 (R in low byte, alpha=0xFF) */
    std::mutex video_mu;
    std::vector<uint32_t> fb_rgba;
    int32_t width = 720;
    int32_t height = 400;
    int32_t bpp = 8;
    double fps = 60.0;
    float aspect = 4.0f / 3.0f;
    uint32_t palette[256]{};
    bool has_valid_palette = false;

    /* Lock-free SPSC power-of-2 batch audio ring (stereo int16) */
    std::vector<int16_t> audio_ring;
    std::atomic<size_t> audio_read_pos{0};
    std::atomic<size_t> audio_write_pos{0};

    /* Input queues */
    std::mutex input_mu;
    std::deque<PendingKeyEvent> key_queue;
    int32_t mouse_dx = 0;
    int32_t mouse_dy = 0;
    uint32_t mouse_buttons = 0;
    bool pending_ctrl_alt_del = false;

    /* Launch parameters */
    StormPc86Config config_copy{};
    std::string media_path_str;
    std::string os_disk_str;
    std::string bios_dir_str;
    std::string save_dir_str;
    std::string machine_desc;
};

Pc86SharedState g_pc86;

std::string to_lower_pc86(std::string s) {
    for (char& c : s) c = static_cast<char>(std::tolower(static_cast<unsigned char>(c)));
    return s;
}

bool ends_with_pc86(const std::string& s, const std::string& suf) {
    return s.size() >= suf.size() && s.compare(s.size() - suf.size(), suf.size(), suf) == 0;
}

void init_default_vga_palette() {
    static const uint8_t ega16[16][3] = {
        {0x00, 0x00, 0x00}, {0x00, 0x00, 0xAA}, {0x00, 0xAA, 0x00}, {0x00, 0xAA, 0xAA},
        {0xAA, 0x00, 0x00}, {0xAA, 0x00, 0xAA}, {0xAA, 0x55, 0x00}, {0xAA, 0xAA, 0xAA},
        {0x55, 0x55, 0x55}, {0x55, 0x55, 0xFF}, {0x55, 0xFF, 0x55}, {0x55, 0xFF, 0xFF},
        {0xFF, 0x55, 0x55}, {0xFF, 0x55, 0xFF}, {0xFF, 0xFF, 0x55}, {0xFF, 0xFF, 0xFF}
    };
    for (int i = 0; i < 256; ++i) {
        if (i < 16) {
            g_pc86.palette[i] = 0xFF000000u |
                (static_cast<uint32_t>(ega16[i][2]) << 16) |
                (static_cast<uint32_t>(ega16[i][1]) << 8) |
                static_cast<uint32_t>(ega16[i][0]);
        } else {
            uint8_t v = static_cast<uint8_t>(i);
            g_pc86.palette[i] = 0xFF000000u | (v << 16) | (v << 8) | v;
        }
    }
    g_pc86.has_valid_palette = true;
}

Bit32u map_retro_key_to_bx(uint32_t rk) {
    switch (rk) {
        case RETROK_BACKSPACE: return BX_KEY_BACKSPACE;
        case RETROK_TAB:       return BX_KEY_TAB;
        case RETROK_RETURN:    return BX_KEY_ENTER;
        case RETROK_ESCAPE:    return BX_KEY_ESC;
        case RETROK_SPACE:     return BX_KEY_SPACE;
        case RETROK_QUOTE:     return BX_KEY_SINGLE_QUOTE;
        case RETROK_COMMA:     return BX_KEY_COMMA;
        case RETROK_MINUS:     return BX_KEY_MINUS;
        case RETROK_PERIOD:    return BX_KEY_PERIOD;
        case RETROK_SLASH:     return BX_KEY_SLASH;
        case RETROK_0:         return BX_KEY_0;
        case RETROK_1:         return BX_KEY_1;
        case RETROK_2:         return BX_KEY_2;
        case RETROK_3:         return BX_KEY_3;
        case RETROK_4:         return BX_KEY_4;
        case RETROK_5:         return BX_KEY_5;
        case RETROK_6:         return BX_KEY_6;
        case RETROK_7:         return BX_KEY_7;
        case RETROK_8:         return BX_KEY_8;
        case RETROK_9:         return BX_KEY_9;
        case RETROK_SEMICOLON: return BX_KEY_SEMICOLON;
        case RETROK_EQUALS:    return BX_KEY_EQUALS;
        case RETROK_LEFTBRACKET:  return BX_KEY_LEFT_BRACKET;
        case RETROK_BACKSLASH:    return BX_KEY_BACKSLASH;
        case RETROK_RIGHTBRACKET: return BX_KEY_RIGHT_BRACKET;
        case RETROK_BACKQUOTE: return BX_KEY_GRAVE;
        case RETROK_a:         return BX_KEY_A;
        case RETROK_b:         return BX_KEY_B;
        case RETROK_c:         return BX_KEY_C;
        case RETROK_d:         return BX_KEY_D;
        case RETROK_e:         return BX_KEY_E;
        case RETROK_f:         return BX_KEY_F;
        case RETROK_g:         return BX_KEY_G;
        case RETROK_h:         return BX_KEY_H;
        case RETROK_i:         return BX_KEY_I;
        case RETROK_j:         return BX_KEY_J;
        case RETROK_k:         return BX_KEY_K;
        case RETROK_l:         return BX_KEY_L;
        case RETROK_m:         return BX_KEY_M;
        case RETROK_n:         return BX_KEY_N;
        case RETROK_o:         return BX_KEY_O;
        case RETROK_p:         return BX_KEY_P;
        case RETROK_q:         return BX_KEY_Q;
        case RETROK_r:         return BX_KEY_R;
        case RETROK_s:         return BX_KEY_S;
        case RETROK_t:         return BX_KEY_T;
        case RETROK_u:         return BX_KEY_U;
        case RETROK_v:         return BX_KEY_V;
        case RETROK_w:         return BX_KEY_W;
        case RETROK_x:         return BX_KEY_X;
        case RETROK_y:         return BX_KEY_Y;
        case RETROK_z:         return BX_KEY_Z;
        case RETROK_DELETE:    return BX_KEY_DELETE;
        case RETROK_KP0:       return BX_KEY_KP_INSERT;
        case RETROK_KP1:       return BX_KEY_KP_END;
        case RETROK_KP2:       return BX_KEY_KP_DOWN;
        case RETROK_KP3:       return BX_KEY_KP_PAGE_DOWN;
        case RETROK_KP4:       return BX_KEY_KP_LEFT;
        case RETROK_KP5:       return BX_KEY_KP_5;
        case RETROK_KP6:       return BX_KEY_KP_RIGHT;
        case RETROK_KP7:       return BX_KEY_KP_HOME;
        case RETROK_KP8:       return BX_KEY_KP_UP;
        case RETROK_KP9:       return BX_KEY_KP_PAGE_UP;
        case RETROK_KP_PERIOD: return BX_KEY_KP_DELETE;
        case RETROK_KP_DIVIDE: return BX_KEY_KP_DIVIDE;
        case RETROK_KP_MULTIPLY: return BX_KEY_KP_MULTIPLY;
        case RETROK_KP_MINUS:  return BX_KEY_KP_SUBTRACT;
        case RETROK_KP_PLUS:   return BX_KEY_KP_ADD;
        case RETROK_KP_ENTER:  return BX_KEY_KP_ENTER;
        case RETROK_UP:        return BX_KEY_UP;
        case RETROK_DOWN:      return BX_KEY_DOWN;
        case RETROK_RIGHT:     return BX_KEY_RIGHT;
        case RETROK_LEFT:      return BX_KEY_LEFT;
        case RETROK_INSERT:    return BX_KEY_INSERT;
        case RETROK_HOME:      return BX_KEY_HOME;
        case RETROK_END:       return BX_KEY_END;
        case RETROK_PAGEUP:    return BX_KEY_PAGE_UP;
        case RETROK_PAGEDOWN:  return BX_KEY_PAGE_DOWN;
        case RETROK_F1:        return BX_KEY_F1;
        case RETROK_F2:        return BX_KEY_F2;
        case RETROK_F3:        return BX_KEY_F3;
        case RETROK_F4:        return BX_KEY_F4;
        case RETROK_F5:        return BX_KEY_F5;
        case RETROK_F6:        return BX_KEY_F6;
        case RETROK_F7:        return BX_KEY_F7;
        case RETROK_F8:        return BX_KEY_F8;
        case RETROK_F9:        return BX_KEY_F9;
        case RETROK_F10:       return BX_KEY_F10;
        case RETROK_F11:       return BX_KEY_F11;
        case RETROK_F12:       return BX_KEY_F12;
        case RETROK_NUMLOCK:   return BX_KEY_NUM_LOCK;
        case RETROK_CAPSLOCK:  return BX_KEY_CAPS_LOCK;
        case RETROK_SCROLLOCK: return BX_KEY_SCRL_LOCK;
        case RETROK_RSHIFT:    return BX_KEY_SHIFT_R;
        case RETROK_LSHIFT:    return BX_KEY_SHIFT_L;
        case RETROK_RCTRL:     return BX_KEY_CTRL_R;
        case RETROK_LCTRL:     return BX_KEY_CTRL_L;
        case RETROK_RALT:      return BX_KEY_ALT_R;
        case RETROK_LALT:      return BX_KEY_ALT_L;
        case RETROK_LSUPER:    return BX_KEY_WIN_L;
        case RETROK_RSUPER:    return BX_KEY_WIN_R;
        case RETROK_PAUSE:     return BX_KEY_PAUSE;
        default:               return BX_KEY_UNHANDLED;
    }
}

void push_pc86_audio(const int16_t* stereo_samples, size_t frames) {
    if (!stereo_samples || frames == 0 || g_pc86.audio_ring.size() < PC86_AUDIO_RING_FRAMES * 2) return;
    if (frames > PC86_AUDIO_RING_FRAMES - 1) {
        stereo_samples += (frames - (PC86_AUDIO_RING_FRAMES - 1)) * 2;
        frames = PC86_AUDIO_RING_FRAMES - 1;
    }
    size_t w = g_pc86.audio_write_pos.load(std::memory_order_relaxed);
    size_t r = g_pc86.audio_read_pos.load(std::memory_order_acquire);
    size_t avail = (PC86_AUDIO_RING_FRAMES - 1) - ((w - r) & PC86_AUDIO_RING_MASK);
    if (frames > avail) {
        size_t drop = frames - avail;
        g_pc86.audio_read_pos.store((r + drop) & PC86_AUDIO_RING_MASK, std::memory_order_release);
    }
    size_t first = std::min<size_t>(frames, PC86_AUDIO_RING_FRAMES - w);
    std::memcpy(&g_pc86.audio_ring[w * 2], stereo_samples, first * 2 * sizeof(int16_t));
    if (frames > first) {
        std::memcpy(&g_pc86.audio_ring[0], stereo_samples + first * 2, (frames - first) * 2 * sizeof(int16_t));
    }
    g_pc86.audio_write_pos.store((w + frames) & PC86_AUDIO_RING_MASK, std::memory_order_release);
}

} // namespace

/* ============================================================================
 * Built-in Bochs GUI plugin replacing "nogui"
 * ============================================================================ */
class bx_storm_gui_c : public bx_gui_c {
public:
    bx_storm_gui_c() = default;
    DECLARE_GUI_VIRTUAL_METHODS()
};

static bx_storm_gui_c* theStormGui = nullptr;

PLUGIN_ENTRY_FOR_GUI_MODULE(nogui)
{
    if (mode == PLUGIN_PROBE) {
        return (int)PLUGTYPE_GUI;
    }
    if (mode == PLUGIN_INIT && !bx_gui) {
        theStormGui = new bx_storm_gui_c();
        bx_gui = theStormGui;
    } else if (mode == PLUGIN_FINI) {
        if (theStormGui) {
            delete theStormGui;
            theStormGui = nullptr;
        }
        bx_gui = nullptr;
    }
    return 0;
}

void bx_storm_gui_c::specific_init(int argc, char** argv, unsigned headerbar_y)
{
    UNUSED(argc);
    UNUSED(argv);
    UNUSED(headerbar_y);
    put("STORMGUI");
    std::lock_guard<std::mutex> lock(g_pc86.video_mu);
    if (!g_pc86.has_valid_palette) init_default_vga_palette();
    if (g_pc86.fb_rgba.size() < static_cast<size_t>(PC86_MAX_W) * PC86_MAX_H) {
        g_pc86.fb_rgba.assign(static_cast<size_t>(PC86_MAX_W) * PC86_MAX_H, 0xFF000000u);
    }
}

void bx_storm_gui_c::text_update(Bit8u* old_text, Bit8u* new_text,
                                 unsigned long cursor_x, unsigned long cursor_y,
                                 bx_vga_tminfo_t* tm_info)
{
    UNUSED(old_text);
    if (!new_text || !tm_info) return;

    std::lock_guard<std::mutex> lock(g_pc86.video_mu);
    if (!g_pc86.has_valid_palette) init_default_vga_palette();
    if (g_pc86.fb_rgba.size() < static_cast<size_t>(PC86_MAX_W) * PC86_MAX_H) {
        g_pc86.fb_rgba.assign(static_cast<size_t>(PC86_MAX_W) * PC86_MAX_H, 0xFF000000u);
    }

    int32_t char_w = (guest_fwidth >= 8 && guest_fwidth <= 9) ? static_cast<int32_t>(guest_fwidth) : 8;
    int32_t char_h = (guest_fheight >= 8 && guest_fheight <= 32) ? static_cast<int32_t>(guest_fheight) : 16;
    int32_t w = std::clamp<int32_t>(static_cast<int32_t>(guest_xres), 320, PC86_MAX_W);
    int32_t h = std::clamp<int32_t>(static_cast<int32_t>(guest_yres), 200, PC86_MAX_H);
    g_pc86.width = w;
    g_pc86.height = h;

    unsigned cols = std::max<unsigned>(1, w / char_w);
    unsigned rows = std::max<unsigned>(1, h / char_h);
    unsigned line_chars = tm_info->line_offset > 0 ? (tm_info->line_offset / 2) : cols;

    static const uint8_t cga16[16][3] = {
        {0x00, 0x00, 0x00}, {0x00, 0x00, 0xAA}, {0x00, 0xAA, 0x00}, {0x00, 0xAA, 0xAA},
        {0xAA, 0x00, 0x00}, {0xAA, 0x00, 0xAA}, {0xAA, 0x55, 0x00}, {0xAA, 0xAA, 0xAA},
        {0x55, 0x55, 0x55}, {0x55, 0x55, 0xFF}, {0x55, 0xFF, 0x55}, {0x55, 0xFF, 0xFF},
        {0xFF, 0x55, 0x55}, {0xFF, 0x55, 0xFF}, {0xFF, 0xFF, 0x55}, {0xFF, 0xFF, 0xFF}
    };

    bool any_ink = false;
    for (unsigned r = 0; r < rows; ++r) {
        for (unsigned c = 0; c < cols; ++c) {
            size_t cell_off = (static_cast<size_t>(r) * line_chars + c) * 2;
            uint8_t ch = new_text[cell_off];
            if (ch != 0 && ch != ' ') any_ink = true;
            uint8_t attr = new_text[cell_off + 1];
            uint8_t fg_idx = attr & 0x0Fu;
            uint8_t bg_idx = (attr >> 4) & 0x0Fu;
            uint32_t fg = 0xFF000000u | (cga16[fg_idx][2] << 16) | (cga16[fg_idx][1] << 8) | cga16[fg_idx][0];
            uint32_t bg = 0xFF000000u | (cga16[bg_idx][2] << 16) | (cga16[bg_idx][1] << 8) | cga16[bg_idx][0];
            bool is_cursor = (r == cursor_y && c == cursor_x);
            const uint8_t* glyph = bx_vgafont[ch].data;

            for (int32_t py = 0; py < char_h; ++py) {
                int32_t dst_y = static_cast<int32_t>(r) * char_h + py;
                if (dst_y >= h) break;
                uint8_t bits = glyph[std::min<int32_t>(py, 15)];
                bool cursor_row = is_cursor && (py >= tm_info->cs_start && py <= tm_info->cs_end);
                uint32_t* dst_row = &g_pc86.fb_rgba[static_cast<size_t>(dst_y) * w + static_cast<int32_t>(c) * char_w];
                for (int32_t px = 0; px < char_w; ++px) {
                    if (static_cast<int32_t>(c) * char_w + px >= w) break;
                    bool on = (px < 8) ? ((bits & (1u << (7 - px))) != 0) : false;
                    if (cursor_row) on = !on;
                    dst_row[px] = on ? fg : bg;
                }
            }
        }
    }
    if (any_ink) {
        g_pc86.first_frame_ready.store(true, std::memory_order_release);
    }
    g_pc86.frame_seq.fetch_add(1, std::memory_order_release);
    g_pc86.frame_cv.notify_one();
}

void bx_storm_gui_c::graphics_tile_update(Bit8u* tile, unsigned x0, unsigned y0)
{
    if (!tile) return;
    std::lock_guard<std::mutex> lock(g_pc86.video_mu);
    if (!g_pc86.has_valid_palette) init_default_vga_palette();
    if (g_pc86.fb_rgba.size() < static_cast<size_t>(PC86_MAX_W) * PC86_MAX_H) {
        g_pc86.fb_rgba.assign(static_cast<size_t>(PC86_MAX_W) * PC86_MAX_H, 0xFF000000u);
    }

    int32_t w = std::clamp<int32_t>(static_cast<int32_t>(guest_xres), 320, PC86_MAX_W);
    int32_t h = std::clamp<int32_t>(static_cast<int32_t>(guest_yres), 200, PC86_MAX_H);
    g_pc86.width = w;
    g_pc86.height = h;

    unsigned tw = std::min<unsigned>(x_tilesize, x0 < static_cast<unsigned>(w) ? static_cast<unsigned>(w) - x0 : 0);
    unsigned th = std::min<unsigned>(y_tilesize, y0 < static_cast<unsigned>(h) ? static_cast<unsigned>(h) - y0 : 0);

    for (unsigned y = 0; y < th; ++y) {
        uint32_t* dst_row = &g_pc86.fb_rgba[static_cast<size_t>(y0 + y) * w + x0];
        if (guest_bpp == 8 || guest_bpp <= 8) {
            const uint8_t* src_row = tile + static_cast<size_t>(y) * x_tilesize;
            for (unsigned x = 0; x < tw; ++x) dst_row[x] = g_pc86.palette[src_row[x]];
        } else if (guest_bpp == 15) {
            const uint16_t* src_row = reinterpret_cast<const uint16_t*>(tile + static_cast<size_t>(y) * x_tilesize * 2);
            for (unsigned x = 0; x < tw; ++x) {
                uint16_t px = src_row[x];
                uint32_t r = ((px >> 10) & 0x1Fu) * 255u / 31u;
                uint32_t g = ((px >> 5) & 0x1Fu) * 255u / 31u;
                uint32_t b = (px & 0x1Fu) * 255u / 31u;
                dst_row[x] = 0xFF000000u | (b << 16) | (g << 8) | r;
            }
        } else if (guest_bpp == 16) {
            const uint16_t* src_row = reinterpret_cast<const uint16_t*>(tile + static_cast<size_t>(y) * x_tilesize * 2);
            for (unsigned x = 0; x < tw; ++x) {
                uint16_t px = src_row[x];
                uint32_t r = ((px >> 11) & 0x1Fu) * 255u / 31u;
                uint32_t g = ((px >> 5) & 0x3Fu) * 255u / 63u;
                uint32_t b = (px & 0x1Fu) * 255u / 31u;
                dst_row[x] = 0xFF000000u | (b << 16) | (g << 8) | r;
            }
        } else if (guest_bpp == 24) {
            const uint8_t* src_row = tile + static_cast<size_t>(y) * x_tilesize * 3;
            for (unsigned x = 0; x < tw; ++x) {
                uint32_t b = src_row[x * 3 + 0];
                uint32_t g = src_row[x * 3 + 1];
                uint32_t r = src_row[x * 3 + 2];
                dst_row[x] = 0xFF000000u | (b << 16) | (g << 8) | r;
            }
        } else {
            storm_compiler_blit_xrgb8888_to_rgba(tile + static_cast<size_t>(y) * x_tilesize * 4, x_tilesize * 4, dst_row, static_cast<int32_t>(tw), 1);
        }
    }
    g_pc86.first_frame_ready.store(true, std::memory_order_release);
    g_pc86.frame_seq.fetch_add(1, std::memory_order_release);
    g_pc86.frame_cv.notify_one();
}

void bx_storm_gui_c::handle_events(void)
{
    if (g_pc86.stop_requested.load(std::memory_order_acquire)) {
        bx_stop_simulation();
        return;
    }

    std::deque<PendingKeyEvent> keys;
    int32_t mdx = 0, mdy = 0;
    uint32_t mbtn = 0;
    bool cad = false;
    {
        std::lock_guard<std::mutex> lock(g_pc86.input_mu);
        keys.swap(g_pc86.key_queue);
        mdx = g_pc86.mouse_dx;
        mdy = g_pc86.mouse_dy;
        g_pc86.mouse_dx = 0;
        g_pc86.mouse_dy = 0;
        mbtn = g_pc86.mouse_buttons;
        cad = g_pc86.pending_ctrl_alt_del;
        g_pc86.pending_ctrl_alt_del = false;
    }

    while (!keys.empty()) {
        auto k = keys.front();
        keys.pop_front();
        Bit32u code = k.bx_key | (k.pressed ? 0u : BX_KEY_RELEASED);
        DEV_kbd_gen_scancode(code);
    }

    if (cad) {
        DEV_kbd_gen_scancode(BX_KEY_CTRL_L);
        DEV_kbd_gen_scancode(BX_KEY_ALT_L);
        DEV_kbd_gen_scancode(BX_KEY_DELETE);
        DEV_kbd_gen_scancode(BX_KEY_DELETE | BX_KEY_RELEASED);
        DEV_kbd_gen_scancode(BX_KEY_ALT_L | BX_KEY_RELEASED);
        DEV_kbd_gen_scancode(BX_KEY_CTRL_L | BX_KEY_RELEASED);
    }

    if (mdx != 0 || mdy != 0 || mbtn != 0) {
        Bit8u bx_btn = 0;
        if (mbtn & STORM_MOUSE_LEFT)   bx_btn |= 0x01;
        if (mbtn & STORM_MOUSE_RIGHT)  bx_btn |= 0x02;
        if (mbtn & STORM_MOUSE_MIDDLE) bx_btn |= 0x04;
        DEV_mouse_motion(mdx, -mdy, 0, bx_btn, 0);
    }
}

void bx_storm_gui_c::flush(void) {}

void bx_storm_gui_c::clear_screen(void)
{
    std::lock_guard<std::mutex> lock(g_pc86.video_mu);
    std::fill(g_pc86.fb_rgba.begin(), g_pc86.fb_rgba.end(), 0xFF000000u);
}

bool bx_storm_gui_c::palette_change(Bit8u index, Bit8u red, Bit8u green, Bit8u blue)
{
    std::lock_guard<std::mutex> lock(g_pc86.video_mu);
    g_pc86.has_valid_palette = true;
    g_pc86.palette[index] = 0xFF000000u |
        (static_cast<uint32_t>(blue) << 16) |
        (static_cast<uint32_t>(green) << 8) |
        static_cast<uint32_t>(red);
    return false;
}

void bx_storm_gui_c::dimension_update(unsigned x, unsigned y, unsigned fheight, unsigned fwidth, unsigned bpp)
{
    guest_textmode = (fheight > 0);
    guest_fheight = fheight;
    guest_fwidth = fwidth;
    guest_xres = x;
    guest_yres = y;
    guest_bpp = bpp;
    std::lock_guard<std::mutex> lock(g_pc86.video_mu);
    g_pc86.width = std::clamp<int32_t>(static_cast<int32_t>(x), 320, PC86_MAX_W);
    g_pc86.height = std::clamp<int32_t>(static_cast<int32_t>(y), 200, PC86_MAX_H);
    g_pc86.bpp = static_cast<int32_t>(bpp);
    if (g_pc86.height > 0) {
        g_pc86.aspect = 4.0f / 3.0f;
    }
}

unsigned bx_storm_gui_c::create_bitmap(const unsigned char* bmap, unsigned xdim, unsigned ydim)
{
    UNUSED(bmap); UNUSED(xdim); UNUSED(ydim);
    return 0;
}

unsigned bx_storm_gui_c::headerbar_bitmap(unsigned bmap_id, unsigned alignment, void (*f)(void))
{
    UNUSED(bmap_id); UNUSED(alignment); UNUSED(f);
    return 0;
}

void bx_storm_gui_c::show_headerbar(void) {}
void bx_storm_gui_c::replace_bitmap(unsigned hbar_id, unsigned bmap_id) { UNUSED(hbar_id); UNUSED(bmap_id); }
int bx_storm_gui_c::get_clipboard_text(Bit8u** bytes, Bit32s* nbytes) { UNUSED(bytes); UNUSED(nbytes); return 0; }
int bx_storm_gui_c::set_clipboard_text(char* text_snapshot, Bit32u len) { UNUSED(text_snapshot); UNUSED(len); return 0; }
void bx_storm_gui_c::mouse_enabled_changed_specific(bool val) { UNUSED(val); }
void bx_storm_gui_c::exit(void) {}

/* ============================================================================
 * Built-in Bochs Sound Lowlevel plugin replacing "dummy"
 * ============================================================================ */
class bx_soundlow_waveout_storm_c : public bx_soundlow_waveout_c {
public:
    bx_soundlow_waveout_storm_c() : bx_soundlow_waveout_c() {}
    ~bx_soundlow_waveout_storm_c() override = default;

    int openwaveoutput(const char* wavedev) override {
        UNUSED(wavedev);
        set_pcm_params(const_cast<bx_pcm_param_t*>(&default_pcm_param));
        start_mixer_thread();
        return BX_SOUNDLOW_OK;
    }

    int output(int length, Bit8u data[]) override {
        if (length >= 4 && data) {
            push_pc86_audio(reinterpret_cast<const int16_t*>(data), static_cast<size_t>(length / 4));
        }
        return BX_SOUNDLOW_OK;
    }

    int closewaveoutput() override {
        return BX_SOUNDLOW_OK;
    }
};

class bx_sound_storm_c : public bx_sound_lowlevel_c {
public:
    bx_sound_storm_c() : bx_sound_lowlevel_c("dummy") {}
    ~bx_sound_storm_c() override { reset_devices(); }

    void reset_devices() {
        if (waveout) { delete waveout; waveout = nullptr; }
        if (wavein)  { delete wavein;  wavein = nullptr; }
        if (midiout) { delete midiout; midiout = nullptr; }
    }

    bx_soundlow_waveout_c* get_waveout() override {
        if (!waveout) waveout = new bx_soundlow_waveout_storm_c();
        return waveout;
    }
    bx_soundlow_wavein_c* get_wavein() override {
        if (!wavein) wavein = new bx_soundlow_wavein_c();
        return wavein;
    }
    bx_soundlow_midiout_c* get_midiout() override {
        if (!midiout) midiout = new bx_soundlow_midiout_c();
        return midiout;
    }
} g_bx_sound_storm;

PLUGIN_ENTRY_FOR_SND_MODULE(dummy)
{
    if (mode == PLUGIN_PROBE) return (int)PLUGTYPE_SND;
    if (mode == PLUGIN_FINI) {
        g_bx_sound_storm.reset_devices();
    }
    return 0;
}

/* ============================================================================
 * Bochs thread runner & SIM configuration
 * ============================================================================ */
namespace {

std::string resolve_pc86_bios_file(const std::string& bios_dir, const char* primary, const char* fallback = nullptr) {
    std::error_code ec;
    if (!bios_dir.empty()) {
        fs::path p1 = fs::u8path(bios_dir) / primary;
        if (fs::is_regular_file(p1, ec)) return p1.u8string();
        fs::path p2 = fs::u8path(bios_dir) / "pc86_bios" / primary;
        if (fs::is_regular_file(p2, ec)) return p2.u8string();
        if (fallback) {
            fs::path f1 = fs::u8path(bios_dir) / fallback;
            if (fs::is_regular_file(f1, ec)) return f1.u8string();
            fs::path f2 = fs::u8path(bios_dir) / "pc86_bios" / fallback;
            if (fs::is_regular_file(f2, ec)) return f2.u8string();
        }
    }
    return primary;
}

const char* detect_hdimage_mode(const std::string& low_path) {
    if (ends_with_pc86(low_path, ".vhd"))  return "vpc";
    if (ends_with_pc86(low_path, ".vhdx")) return "vhdx";
    if (ends_with_pc86(low_path, ".vmdk")) return "vmware4";
    if (ends_with_pc86(low_path, ".vdi"))  return "vbox";
    return "flat";
}

uint64_t get_file_size_safe(const std::string& p) {
    std::error_code ec;
    auto sz = fs::file_size(fs::u8path(p), ec);
    return ec ? 0ull : static_cast<uint64_t>(sz);
}

void pc86_worker_main() {
    bx_set_sys_timer_resolution();
    bx_init_realtime64_usec();
    bx_init_siminterface();

    static jmp_buf env;
    if (setjmp(env) == 0) {
        SIM->set_quit_context(&env);
        SIM->set_notify_callback([](void*, BxEvent* ev) -> BxEvent* {
            if (!ev) return nullptr;
            if (ev->type == BX_SYNC_EVT_LOG_DLG) {
                ev->retcode = BX_LOG_ASK_CHOICE_CONTINUE_ALWAYS;
                if (ev->u.logmsg.level == LOGLEV_PANIC) {
                    ev->retcode = BX_LOG_ASK_CHOICE_DIE;
                }
            } else if (ev->type == BX_SYNC_EVT_ASK_PARAM) {
                ev->retcode = 0;
            }
            return ev;
        }, nullptr);

        static char arg0[] = "bochs";
        static char arg1[] = "-n";
        static char arg2[] = "-q";
        static char* argv[] = { arg0, arg1, arg2, nullptr };
        bx_startup_flags.argc = 3;
        bx_startup_flags.argv = argv;

        if (bx_init_main(3, argv) >= 0) {
            /* Configure Bochs SIM parameter tree for selected STORM platform */
            std::string bios_file = resolve_pc86_bios_file(g_pc86.bios_dir_str, "BIOS-bochs-latest");
            std::string vgabios_file = resolve_pc86_bios_file(g_pc86.bios_dir_str, "VGABIOS-lgpl-latest-cirrus.bin", "VGABIOS-lgpl-latest.bin");
            if (auto* p = SIM->get_param_string(BXPN_ROM_PATH)) p->set(bios_file.c_str());
            if (auto* p = SIM->get_param_string(BXPN_VGA_ROM_PATH)) p->set(vgabios_file.c_str());

            /* Log actions: suppress fatal termination on non-critical errors */
            if (auto* logp = SIM->get_param_string(BXPN_LOG_FILENAME)) logp->set("-");
            SIM->get_param_enum(BXPN_BOCHS_START)->set(BX_QUICK_START);
            SIM->get_param_enum(BXPN_SEL_DISPLAY_LIBRARY)->set_by_name("nogui");

            const int32_t plat = g_pc86.config_copy.platform;
            int32_t guest_mb = g_pc86.config_copy.memory_mb_override > 0 ? g_pc86.config_copy.memory_mb_override : 128;
            const char* cpu_model = "p2_klamath";
            const char* vga_ext = "cirrus";
            uint32_t ips = 25000000;

            if (plat == STORM_PLATFORM_WINDOWS_2000) {
                guest_mb = (g_pc86.config_copy.memory_mb_override > 0) ? g_pc86.config_copy.memory_mb_override : 256;
                cpu_model = "p3_katmai";
                vga_ext = "cirrus";
                ips = 20000000;
            } else if (plat == STORM_PLATFORM_WINDOWS_XP) {
                guest_mb = (g_pc86.config_copy.memory_mb_override > 0) ? g_pc86.config_copy.memory_mb_override : 512;
                cpu_model = "p4_willamette";
                vga_ext = "cirrus";
                ips = 25000000;
            } else if (plat == STORM_PLATFORM_IBM_OS2) {
                guest_mb = (g_pc86.config_copy.memory_mb_override > 0) ? g_pc86.config_copy.memory_mb_override : 64;
                cpu_model = "pentium";
                vga_ext = "cirrus";
                ips = 15000000;
            } else if (plat == STORM_PLATFORM_WINDOWS_NT) {
                guest_mb = (g_pc86.config_copy.memory_mb_override > 0) ? g_pc86.config_copy.memory_mb_override : 128;
                cpu_model = "p2_klamath";
                vga_ext = "cirrus";
                ips = 15000000;
            } else if (plat == STORM_PLATFORM_IBM_PC || plat == STORM_PLATFORM_ISKRA_1030 ||
                       plat == STORM_PLATFORM_POISK || plat == STORM_PLATFORM_ELEKTRONIKA_MS1502) {
                guest_mb = 4;
                cpu_model = "bx_generic";
                vga_ext = "none";
                ips = 4000000;
            } else {
                guest_mb = (g_pc86.config_copy.memory_mb_override > 0) ? g_pc86.config_copy.memory_mb_override : 64;
                cpu_model = "p2_klamath";
                vga_ext = "cirrus";
                ips = 15000000;
            }

            /* 32-bit ARMv7/x86 safety cap to avoid OOM in 2GB/3GB virtual space */
            if (sizeof(void*) == 4 && guest_mb > 256) guest_mb = 256;
            ips = storm_compiler_pc86_target_ips(ips);

            if (auto* p = SIM->get_param_num(BXPN_MEM_SIZE)) p->set(guest_mb);
            if (auto* p = SIM->get_param_num(BXPN_HOST_MEM_SIZE)) p->set(guest_mb);
            if (auto* p = SIM->get_param_enum(BXPN_CPU_MODEL)) p->set_by_name(cpu_model);
            if (auto* p = SIM->get_param_num(BXPN_IPS)) p->set(ips);
            if (auto* p = SIM->get_param_enum(BXPN_VGA_EXTENSION)) p->set_by_name(vga_ext);
            if (auto* p = SIM->get_param_num(BXPN_VGA_UPDATE_FREQUENCY)) p->set(60);
            if (auto* p = SIM->get_param_bool(BXPN_VGA_REALTIME)) p->set(1);
            if (auto* p = SIM->get_param_bool(BXPN_PCI_ENABLED)) p->set(1);
            if (auto* p = SIM->get_param_enum(BXPN_SOUND_WAVEOUT_DRV)) p->set_by_name("dummy");
            if (auto* p = SIM->get_param_bool(BXPN_ATA0_ENABLED)) p->set(1);

            /* Mount media / OS disk */
            const std::string& media = g_pc86.media_path_str;
            const std::string& os_disk = g_pc86.os_disk_str;
            std::string low_m = to_lower_pc86(media);

            bool has_hdd = false;
            bool has_cd = false;
            bool has_floppy = false;

            auto attach_hdd = [&](const std::string& hdd_path) {
                if (hdd_path.empty()) return;
                if (bx_list_c* ata0m = reinterpret_cast<bx_list_c*>(SIM->get_param(BXPN_ATA0_MASTER))) {
                    if (auto* t = SIM->get_param_enum("type", ata0m)) t->set_by_name("disk");
                    if (auto* m = SIM->get_param_enum("mode", ata0m)) m->set_by_name(detect_hdimage_mode(to_lower_pc86(hdd_path)));
                    if (auto* p = SIM->get_param_string("path", ata0m)) p->set(hdd_path.c_str());
                    if (auto* st = SIM->get_param_enum("status", ata0m)) st->set(BX_INSERTED);
                    has_hdd = true;
                }
            };

            auto attach_cd = [&](const std::string& cd_path) {
                if (cd_path.empty()) return;
                if (bx_list_c* ata0s = reinterpret_cast<bx_list_c*>(SIM->get_param(BXPN_ATA0_SLAVE))) {
                    if (auto* t = SIM->get_param_enum("type", ata0s)) t->set_by_name("cdrom");
                    if (auto* p = SIM->get_param_string("path", ata0s)) p->set(cd_path.c_str());
                    if (auto* st = SIM->get_param_enum("status", ata0s)) st->set(BX_INSERTED);
                    has_cd = true;
                }
            };

            auto attach_floppy = [&](const std::string& flp_path) {
                if (flp_path.empty()) return;
                if (auto* t = SIM->get_param_enum(BXPN_FLOPPYA_DEVTYPE)) t->set_by_name("1_44");
                if (auto* p = SIM->get_param_string(BXPN_FLOPPYA_PATH)) p->set(flp_path.c_str());
                if (auto* s = SIM->get_param_enum(BXPN_FLOPPYA_STATUS)) s->set(BX_INSERTED);
                has_floppy = true;
            };

            if (!os_disk.empty()) {
                attach_hdd(os_disk);
            }

            if (!media.empty() && media != "__BIOS_POST__") {
                if (ends_with_pc86(low_m, ".iso") || ends_with_pc86(low_m, ".cue")) {
                    attach_cd(media);
                } else if (ends_with_pc86(low_m, ".flp") || ends_with_pc86(low_m, ".ima") ||
                           (ends_with_pc86(low_m, ".img") && get_file_size_safe(media) > 0 && get_file_size_safe(media) <= 2949120ull)) {
                    attach_floppy(media);
                } else if (ends_with_pc86(low_m, ".img") || ends_with_pc86(low_m, ".vhd") ||
                           ends_with_pc86(low_m, ".vhdx") || ends_with_pc86(low_m, ".vmdk") ||
                           ends_with_pc86(low_m, ".vdi") || ends_with_pc86(low_m, ".hdd")) {
                    attach_hdd(media);
                } else if (ends_with_pc86(low_m, ".iso") == false && !has_hdd) {
                    /* Fallback: try attaching as CD-ROM/floppy if small */
                    if (get_file_size_safe(media) <= 2949120ull && get_file_size_safe(media) > 0) attach_floppy(media);
                }
            }

            if (has_cd && !has_floppy) {
                if (auto* b1 = SIM->get_param_enum(BXPN_BOOTDRIVE1)) b1->set_by_name("cdrom");
                if (auto* b2 = SIM->get_param_enum(BXPN_BOOTDRIVE2)) b2->set_by_name("disk");
            } else if (has_floppy) {
                if (auto* b1 = SIM->get_param_enum(BXPN_BOOTDRIVE1)) b1->set_by_name("floppy");
                if (auto* b2 = SIM->get_param_enum(BXPN_BOOTDRIVE2)) b2->set_by_name("disk");
            } else {
                if (auto* b1 = SIM->get_param_enum(BXPN_BOOTDRIVE1)) b1->set_by_name("disk");
                if (auto* b2 = SIM->get_param_enum(BXPN_BOOTDRIVE2)) b2->set_by_name("cdrom");
            }

            g_pc86.sim_ready.store(true, std::memory_order_release);
            bx_begin_simulation(3, argv);
        }
    } else {
        bx_atexit();
    }

    SIM->set_quit_context(nullptr);
    plugin_cleanup();
    bx_cleanup_siminterface();
    bx_cleanup_options();
    bx_reset_sys_timer_resolution();
    g_pc86.active.store(false, std::memory_order_release);
}

} // namespace

bool storm_pc86_load(const StormPc86Config& cfg, std::string& out_machine_name) {
    storm_pc86_unload();

    std::lock_guard<std::mutex> lock(g_pc86.mu);
    g_pc86.config_copy = cfg;
    g_pc86.media_path_str = cfg.media_path ? cfg.media_path : "";
    g_pc86.os_disk_str = cfg.os_disk_path ? cfg.os_disk_path : "";
    g_pc86.bios_dir_str = cfg.bios_dir ? cfg.bios_dir : "";
    g_pc86.save_dir_str = cfg.save_dir ? cfg.save_dir : "";

    switch (cfg.platform) {
        case STORM_PLATFORM_WINDOWS_2000: out_machine_name = "STORM CORE (Pentium III + 256MB + Cirrus SVGA)"; break;
        case STORM_PLATFORM_WINDOWS_XP:   out_machine_name = "STORM CORE (Pentium 4 + 512MB + Cirrus SVGA)"; break;
        case STORM_PLATFORM_IBM_OS2:      out_machine_name = "STORM CORE (Pentium + 64MB + Cirrus SVGA)"; break;
        case STORM_PLATFORM_WINDOWS_NT:   out_machine_name = "STORM CORE (Pentium II + 128MB + Cirrus SVGA)"; break;
        default:                          out_machine_name = "STORM CORE Workstation (x86 + Cirrus SVGA)"; break;
    }

    {
        std::lock_guard<std::mutex> vlock(g_pc86.video_mu);
        g_pc86.width = 720;
        g_pc86.height = 400;
        g_pc86.fps = 60.0;
        g_pc86.aspect = 4.0f / 3.0f;
        init_default_vga_palette();
        g_pc86.fb_rgba.assign(static_cast<size_t>(PC86_MAX_W) * PC86_MAX_H, 0xFF000000u);
    }
    g_pc86.audio_ring.assign(PC86_AUDIO_RING_FRAMES * 2, 0);
    g_pc86.audio_read_pos.store(0, std::memory_order_release);
    g_pc86.audio_write_pos.store(0, std::memory_order_release);
    g_pc86.frame_seq.store(0, std::memory_order_release);
    {
        std::lock_guard<std::mutex> ilock(g_pc86.input_mu);
        g_pc86.key_queue.clear();
        g_pc86.mouse_dx = 0;
        g_pc86.mouse_dy = 0;
        g_pc86.mouse_buttons = 0;
        g_pc86.pending_ctrl_alt_del = false;
    }

    g_pc86.stop_requested.store(false, std::memory_order_release);
    g_pc86.sim_ready.store(false, std::memory_order_release);
    g_pc86.first_frame_ready.store(false, std::memory_order_release);
    g_pc86.active.store(true, std::memory_order_release);

    g_pc86.sim_thread = std::thread(pc86_worker_main);

    /* Wait up to 2500ms for initial BIOS POST text/graphics frame */
    auto t0 = std::chrono::steady_clock::now();
    while (g_pc86.active.load(std::memory_order_acquire) &&
           !g_pc86.first_frame_ready.load(std::memory_order_acquire)) {
        auto ms = std::chrono::duration_cast<std::chrono::milliseconds>(std::chrono::steady_clock::now() - t0).count();
        if (ms > 2500) break;
        std::this_thread::sleep_for(std::chrono::milliseconds(10));
    }

    return g_pc86.active.load(std::memory_order_acquire) || g_pc86.first_frame_ready.load(std::memory_order_acquire);
}

void storm_pc86_unload() {
    g_pc86.stop_requested.store(true, std::memory_order_release);
    g_pc86.frame_cv.notify_all();
    if (g_pc86.active.load(std::memory_order_acquire)) {
        bx_stop_simulation();
    }
    if (g_pc86.sim_thread.joinable()) {
        g_pc86.sim_thread.join();
    }
    g_pc86.active.store(false, std::memory_order_release);
    g_pc86.sim_ready.store(false, std::memory_order_release);
}

void storm_pc86_reset() {
    if (!g_pc86.active.load(std::memory_order_acquire)) return;
    bx_pc_system.Reset(BX_RESET_HARDWARE);
}

bool storm_pc86_is_running() {
    return g_pc86.active.load(std::memory_order_acquire);
}

void storm_pc86_run_frame() {
    if (!g_pc86.active.load(std::memory_order_acquire)) return;
    uint64_t seen = g_pc86.frame_seq.load(std::memory_order_acquire);
    std::unique_lock<std::mutex> lk(g_pc86.frame_cv_mu);
    g_pc86.frame_cv.wait_for(lk, std::chrono::milliseconds(16), [&] {
        return g_pc86.frame_seq.load(std::memory_order_acquire) != seen ||
               !g_pc86.active.load(std::memory_order_acquire);
    });
    storm_compiler_pc86_record_batch(16, 48, 512);
}

bool storm_pc86_copy_frame_rgba(uint32_t* dst, int32_t max_pixels, int32_t* out_w, int32_t* out_h, double* out_fps, float* out_aspect) {
    if (!dst || max_pixels <= 0) return false;
    std::lock_guard<std::mutex> lock(g_pc86.video_mu);
    int32_t w = g_pc86.width;
    int32_t h = g_pc86.height;
    int32_t cnt = w * h;
    if (cnt <= 0 || cnt > max_pixels || static_cast<size_t>(cnt) > g_pc86.fb_rgba.size()) return false;
    std::memcpy(dst, g_pc86.fb_rgba.data(), static_cast<size_t>(cnt) * sizeof(uint32_t));
    if (out_w) *out_w = w;
    if (out_h) *out_h = h;
    if (out_fps) *out_fps = g_pc86.fps;
    if (out_aspect) *out_aspect = g_pc86.aspect;
    return true;
}

int32_t storm_pc86_drain_audio(int16_t* dst_stereo, int32_t max_frames) {
    if (!dst_stereo || max_frames <= 0 || g_pc86.audio_ring.size() < PC86_AUDIO_RING_FRAMES * 2) return 0;
    size_t r = g_pc86.audio_read_pos.load(std::memory_order_relaxed);
    size_t w = g_pc86.audio_write_pos.load(std::memory_order_acquire);
    size_t count = (w - r) & PC86_AUDIO_RING_MASK;
    size_t to_read = std::min<size_t>(count, static_cast<size_t>(max_frames));
    if (to_read == 0) return 0;
    size_t first = std::min<size_t>(to_read, PC86_AUDIO_RING_FRAMES - r);
    std::memcpy(dst_stereo, &g_pc86.audio_ring[r * 2], first * 2 * sizeof(int16_t));
    if (to_read > first) {
        std::memcpy(dst_stereo + first * 2, &g_pc86.audio_ring[0], (to_read - first) * 2 * sizeof(int16_t));
    }
    g_pc86.audio_read_pos.store((r + to_read) & PC86_AUDIO_RING_MASK, std::memory_order_release);
    return static_cast<int32_t>(to_read);
}

void storm_pc86_queue_key(uint32_t retro_key, bool pressed) {
    Bit32u bx_k = map_retro_key_to_bx(retro_key);
    if (bx_k == BX_KEY_UNHANDLED) return;
    std::lock_guard<std::mutex> lock(g_pc86.input_mu);
    if (g_pc86.key_queue.size() < 256) {
        g_pc86.key_queue.push_back({bx_k, pressed});
    }
}

void storm_pc86_queue_mouse(int32_t dx, int32_t dy, uint32_t buttons_mask) {
    std::lock_guard<std::mutex> lock(g_pc86.input_mu);
    g_pc86.mouse_dx += dx;
    g_pc86.mouse_dy += dy;
    g_pc86.mouse_buttons = buttons_mask;
}

void storm_pc86_send_special_key(int32_t code) {
    if (code == 1) {
        std::lock_guard<std::mutex> lock(g_pc86.input_mu);
        g_pc86.pending_ctrl_alt_del = true;
    } else if (code == 2) {
        storm_pc86_queue_key(RETROK_LALT, true);
        storm_pc86_queue_key(RETROK_TAB, true);
        storm_pc86_queue_key(RETROK_TAB, false);
        storm_pc86_queue_key(RETROK_LALT, false);
    } else if (code == 3) {
        storm_pc86_queue_key(RETROK_LSUPER, true);
        storm_pc86_queue_key(RETROK_LSUPER, false);
    }
}
