#include "storm_windos_core.h"

#include <algorithm>
#include <atomic>
#include <cctype>
#include <cstdint>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <filesystem>
#include <fstream>
#include <map>
#include <mutex>
#include <string>
#include <vector>

#include "libretro.h"

namespace fs = std::filesystem;

/* -------------------------------------------------------------------------- */
/* Prefixed libretro core entry points (isolated inside storm_windos_core)     */
/* -------------------------------------------------------------------------- */
extern "C" {
    /* dosbox-pure */
    void     dbp_retro_set_environment(retro_environment_t);
    void     dbp_retro_set_video_refresh(retro_video_refresh_t);
    void     dbp_retro_set_audio_sample(retro_audio_sample_t);
    void     dbp_retro_set_audio_sample_batch(retro_audio_sample_batch_t);
    void     dbp_retro_set_input_poll(retro_input_poll_t);
    void     dbp_retro_set_input_state(retro_input_state_t);
    void     dbp_retro_init(void);
    void     dbp_retro_deinit(void);
    unsigned dbp_retro_api_version(void);
    void     dbp_retro_get_system_info(struct retro_system_info*);
    void     dbp_retro_get_system_av_info(struct retro_system_av_info*);
    void     dbp_retro_set_controller_port_device(unsigned, unsigned);
    void     dbp_retro_reset(void);
    void     dbp_retro_run(void);
    size_t   dbp_retro_serialize_size(void);
    bool     dbp_retro_serialize(void*, size_t);
    bool     dbp_retro_unserialize(const void*, size_t);
    bool     dbp_retro_load_game(const struct retro_game_info*);
    void     dbp_retro_unload_game(void);
    void*    dbp_retro_get_memory_data(unsigned);
    size_t   dbp_retro_get_memory_size(unsigned);

    /* blueMSX */
    void     bmsx_retro_set_environment(retro_environment_t);
    void     bmsx_retro_set_video_refresh(retro_video_refresh_t);
    void     bmsx_retro_set_audio_sample(retro_audio_sample_t);
    void     bmsx_retro_set_audio_sample_batch(retro_audio_sample_batch_t);
    void     bmsx_retro_set_input_poll(retro_input_poll_t);
    void     bmsx_retro_set_input_state(retro_input_state_t);
    void     bmsx_retro_init(void);
    void     bmsx_retro_deinit(void);
    unsigned bmsx_retro_api_version(void);
    void     bmsx_retro_get_system_info(struct retro_system_info*);
    void     bmsx_retro_get_system_av_info(struct retro_system_av_info*);
    void     bmsx_retro_set_controller_port_device(unsigned, unsigned);
    void     bmsx_retro_reset(void);
    void     bmsx_retro_run(void);
    size_t   bmsx_retro_serialize_size(void);
    bool     bmsx_retro_serialize(void*, size_t);
    bool     bmsx_retro_unserialize(const void*, size_t);
    bool     bmsx_retro_load_game(const struct retro_game_info*);
    void     bmsx_retro_unload_game(void);
    void*    bmsx_retro_get_memory_data(unsigned);
    size_t   bmsx_retro_get_memory_size(unsigned);
}

namespace {

constexpr int32_t MAX_FRAME_W = 1920;
constexpr int32_t MAX_FRAME_H = 1200;
constexpr size_t  AUDIO_RING_FRAMES = 32768;

std::string to_lower_ascii(std::string s) {
    for (char& c : s) {
        c = static_cast<char>(std::tolower(static_cast<unsigned char>(c)));
    }
    return s;
}

bool ends_with(const std::string& s, const std::string& suffix) {
    if (s.size() < suffix.size()) return false;
    return s.compare(s.size() - suffix.size(), suffix.size(), suffix) == 0;
}

uint32_t read_le32(const uint8_t* p) {
    return static_cast<uint32_t>(p[0]) |
           (static_cast<uint32_t>(p[1]) << 8) |
           (static_cast<uint32_t>(p[2]) << 16) |
           (static_cast<uint32_t>(p[3]) << 24);
}

uint16_t read_le16(const uint8_t* p) {
    return static_cast<uint16_t>(p[0]) | (static_cast<uint16_t>(p[1]) << 8);
}

struct ZipInspectResult {
    bool is_zip = false;
    bool has_dosbox_bat = false;
    bool has_win3x_sig = false;
    bool has_win9x_sig = false;
    bool has_msx_rom = false;
    std::string best_launch_entry;
    int32_t best_score = -1000;
};

int score_dos_entry(const std::string& entry) {
    std::string low = to_lower_ascii(entry);
    std::string base = low;
    auto slash = base.find_last_of("/\\");
    if (slash != std::string::npos) base = base.substr(slash + 1);

    if (base == "dosbox.bat") return 1000;
    if (base == "run.bat") return 900;
    if (base == "start.bat" || base == "play.bat" || base == "game.bat") return 850;
    if (base == "setup.exe" || base == "install.exe" || base == "setsound.exe" ||
        base == "sound.exe" || base == "config.exe" || base == "uninst.exe" ||
        base == "dos4gw.exe" || base == "dos32a.exe" || base == "cwsdpmi.exe" ||
        base == "readme.exe" || base == "unzip.exe" || base == "pkunzip.exe") {
        return -200;
    }

    int depth = 0;
    for (char c : low) if (c == '/' || c == '\\') depth++;

    if (ends_with(base, ".bat")) return 500 - depth * 10;
    if (ends_with(base, ".exe")) return 400 - depth * 10;
    if (ends_with(base, ".com")) return 350 - depth * 10;
    return -1000;
}

ZipInspectResult inspect_zip_file(const std::string& path) {
    ZipInspectResult res;
    std::ifstream f(fs::u8path(path), std::ios::binary | std::ios::ate);
    if (!f) return res;
    std::streamoff fsize = f.tellg();
    if (fsize < 22) return res;

    size_t tail_len = static_cast<size_t>(std::min<std::streamoff>(fsize, 65558));
    std::vector<uint8_t> tail(tail_len);
    f.seekg(fsize - static_cast<std::streamoff>(tail_len), std::ios::beg);
    f.read(reinterpret_cast<char*>(tail.data()), static_cast<std::streamsize>(tail_len));

    std::streamoff eocd_off = -1;
    for (size_t i = tail_len - 22; ; --i) {
        if (tail[i] == 0x50 && tail[i + 1] == 0x4B && tail[i + 2] == 0x05 && tail[i + 3] == 0x06) {
            eocd_off = static_cast<std::streamoff>(i);
            break;
        }
        if (i == 0) break;
    }
    if (eocd_off < 0) return res;

    res.is_zip = true;
    uint32_t cd_size = read_le32(&tail[static_cast<size_t>(eocd_off) + 12]);
    uint32_t cd_off  = read_le32(&tail[static_cast<size_t>(eocd_off) + 16]);
    if (static_cast<std::streamoff>(cd_off) + static_cast<std::streamoff>(cd_size) > fsize || cd_size > 16u * 1024u * 1024u) {
        return res;
    }

    std::vector<uint8_t> cd(cd_size);
    f.seekg(cd_off, std::ios::beg);
    f.read(reinterpret_cast<char*>(cd.data()), cd_size);

    size_t pos = 0;
    while (pos + 46 <= cd.size()) {
        if (cd[pos] != 0x50 || cd[pos + 1] != 0x4B || cd[pos + 2] != 0x01 || cd[pos + 3] != 0x02) break;
        uint16_t nlen = read_le16(&cd[pos + 28]);
        uint16_t elen = read_le16(&cd[pos + 30]);
        uint16_t clen = read_le16(&cd[pos + 32]);
        if (pos + 46 + nlen > cd.size()) break;
        std::string name(reinterpret_cast<const char*>(&cd[pos + 46]), nlen);
        std::string low = to_lower_ascii(name);
        if (!low.empty() && low.back() != '/') {
            if (low == "dosbox.bat") res.has_dosbox_bat = true;
            if (low.find("win386.exe") != std::string::npos || low.find("progman.exe") != std::string::npos) {
                res.has_win3x_sig = true;
            }
            if (low.find("vmm32.vxd") != std::string::npos || low.find("kernel32.dll") != std::string::npos) {
                res.has_win9x_sig = true;
            }
            if (ends_with(low, ".mx1") || ends_with(low, ".mx2") || ends_with(low, ".dsk") || ends_with(low, ".cas")) {
                res.has_msx_rom = true;
            }
            int sc = score_dos_entry(name);
            if (sc > res.best_score) {
                res.best_score = sc;
                res.best_launch_entry = name;
            }
        }
        pos += 46 + nlen + elen + clen;
    }
    return res;
}

uint32_t crc32_simple(const uint8_t* data, size_t len) {
    uint32_t crc = 0xFFFFFFFFu;
    for (size_t i = 0; i < len; ++i) {
        crc ^= data[i];
        for (int b = 0; b < 8; ++b) {
            crc = (crc & 1u) ? ((crc >> 1) ^ 0xEDB88320u) : (crc >> 1);
        }
    }
    return crc ^ 0xFFFFFFFFu;
}

} // namespace

struct StormWindosContext {
    std::mutex api_mutex;
    int32_t platform = STORM_PLATFORM_NONE;
    int32_t platform_hint = STORM_PLATFORM_NONE;
    int32_t backend = STORM_CORE_AUTO;
    bool loaded = false;

    std::string system_dir;
    std::string save_dir;
    std::string os_disk_image;
    std::string loaded_path;
    std::string effective_launch_path;
    std::string machine_name;

    std::map<std::string, std::string> core_options;
    std::map<std::string, std::string> active_options;

    /* Video state */
    std::vector<uint32_t> frame_rgba;
    std::mutex video_mutex;
    int32_t frame_w = 320;
    int32_t frame_h = 240;
    uint32_t frame_pixel_format = RETRO_PIXEL_FORMAT_XRGB8888;
    double fps = 60.0;
    float aspect_ratio = 4.0f / 3.0f;

    /* Audio ring buffer (stereo int16) */
    std::vector<int16_t> audio_ring;
    std::mutex audio_mutex;
    size_t audio_read_pos = 0;
    size_t audio_write_pos = 0;
    size_t audio_count = 0;
    int32_t sample_rate = 44100;

    /* Input state */
    uint32_t gamepad_mask[2] = {0, 0};
    int16_t analog_lx[2] = {0, 0};
    int16_t analog_ly[2] = {0, 0};
    int16_t analog_rx[2] = {0, 0};
    int16_t analog_ry[2] = {0, 0};
    uint8_t key_state[RETROK_LAST] = {};

    std::mutex mouse_mutex;
    int32_t mouse_dx = 0;
    int32_t mouse_dy = 0;
    int32_t mouse_abs_x = 0;
    int32_t mouse_abs_y = 0;
    uint32_t mouse_buttons = 0;
    int32_t mouse_wheel = 0;

    retro_keyboard_callback dbp_keyboard_cb = {nullptr};
    StormWindosRomInfo rom_info{};
};

static std::atomic<StormWindosContext*> g_active_ctx{nullptr};

static const char* lookup_option(StormWindosContext* ctx, const char* key) {
    if (!ctx || !key) return nullptr;
    auto it = ctx->core_options.find(key);
    if (it != ctx->core_options.end()) return it->second.c_str();
    auto it2 = ctx->active_options.find(key);
    if (it2 != ctx->active_options.end()) return it2->second.c_str();
    return nullptr;
}

static void storm_noop_retro_log(enum retro_log_level, const char*, ...) {}

static bool RETRO_CALLCONV storm_environ_cb(unsigned cmd, void* data) {
    StormWindosContext* ctx = g_active_ctx.load(std::memory_order_acquire);
    switch (cmd) {
        case RETRO_ENVIRONMENT_SET_PIXEL_FORMAT: {
            if (!data || !ctx) return false;
            auto fmt = *reinterpret_cast<const enum retro_pixel_format*>(data);
            if (fmt == RETRO_PIXEL_FORMAT_XRGB8888 || fmt == RETRO_PIXEL_FORMAT_RGB565) {
                ctx->frame_pixel_format = static_cast<uint32_t>(fmt);
                return true;
            }
            return false;
        }
        case RETRO_ENVIRONMENT_GET_SYSTEM_DIRECTORY: {
            if (!data || !ctx) return false;
            *reinterpret_cast<const char**>(data) = ctx->system_dir.empty() ? "." : ctx->system_dir.c_str();
            return true;
        }
        case RETRO_ENVIRONMENT_GET_SAVE_DIRECTORY: {
            if (!data || !ctx) return false;
            *reinterpret_cast<const char**>(data) = ctx->save_dir.empty() ? "." : ctx->save_dir.c_str();
            return true;
        }
        case RETRO_ENVIRONMENT_GET_VARIABLE: {
            if (!data || !ctx) return false;
            auto* var = reinterpret_cast<struct retro_variable*>(data);
            var->value = lookup_option(ctx, var->key);
            return var->value != nullptr;
        }
        case RETRO_ENVIRONMENT_GET_VARIABLE_UPDATE: {
            if (data) *reinterpret_cast<bool*>(data) = false;
            return true;
        }
        case RETRO_ENVIRONMENT_GET_CAN_DUPE: {
            if (data) *reinterpret_cast<bool*>(data) = true;
            return true;
        }
        case RETRO_ENVIRONMENT_SET_KEYBOARD_CALLBACK: {
            if (data && ctx) {
                ctx->dbp_keyboard_cb = *reinterpret_cast<const struct retro_keyboard_callback*>(data);
            }
            return true;
        }
        case RETRO_ENVIRONMENT_SET_GEOMETRY: {
            if (data && ctx) {
                const auto* geom = reinterpret_cast<const struct retro_game_geometry*>(data);
                if (geom->base_width > 0 && geom->base_height > 0) {
                    ctx->frame_w = static_cast<int32_t>(geom->base_width);
                    ctx->frame_h = static_cast<int32_t>(geom->base_height);
                }
                if (geom->aspect_ratio > 0.0f) {
                    ctx->aspect_ratio = geom->aspect_ratio;
                }
            }
            return true;
        }
        case RETRO_ENVIRONMENT_SET_SYSTEM_AV_INFO: {
            if (data && ctx) {
                const auto* av = reinterpret_cast<const struct retro_system_av_info*>(data);
                if (av->geometry.base_width > 0 && av->geometry.base_height > 0) {
                    ctx->frame_w = static_cast<int32_t>(av->geometry.base_width);
                    ctx->frame_h = static_cast<int32_t>(av->geometry.base_height);
                }
                if (av->geometry.aspect_ratio > 0.0f) ctx->aspect_ratio = av->geometry.aspect_ratio;
                if (av->timing.fps > 1.0) ctx->fps = av->timing.fps;
                if (av->timing.sample_rate > 1000.0) ctx->sample_rate = static_cast<int32_t>(av->timing.sample_rate);
            }
            return true;
        }
        case RETRO_ENVIRONMENT_SET_HW_RENDER:
        case RETRO_ENVIRONMENT_GET_PREFERRED_HW_RENDER:
            return false;
        case RETRO_ENVIRONMENT_GET_LOG_INTERFACE: {
            if (data) {
                auto* log = reinterpret_cast<struct retro_log_callback*>(data);
                log->log = storm_noop_retro_log;
                return true;
            }
            return false;
        }
        case RETRO_ENVIRONMENT_GET_INPUT_BITMASKS:
        case RETRO_ENVIRONMENT_SET_INPUT_DESCRIPTORS:
        case RETRO_ENVIRONMENT_SET_VARIABLES:
        case RETRO_ENVIRONMENT_SET_CORE_OPTIONS:
        case RETRO_ENVIRONMENT_SET_CORE_OPTIONS_V2:
        case RETRO_ENVIRONMENT_SET_CORE_OPTIONS_DISPLAY:
        case RETRO_ENVIRONMENT_SET_CONTROLLER_INFO:
        case RETRO_ENVIRONMENT_SET_SUPPORT_ACHIEVEMENTS:
        case RETRO_ENVIRONMENT_SET_DISK_CONTROL_INTERFACE:
        case RETRO_ENVIRONMENT_SET_DISK_CONTROL_EXT_INTERFACE:
        case RETRO_ENVIRONMENT_SET_MEMORY_MAPS:
        case RETRO_ENVIRONMENT_SHUTDOWN:
            return true;
        default:
            return false;
    }
}

static void RETRO_CALLCONV storm_video_cb(const void* data, unsigned width, unsigned height, size_t pitch) {
    StormWindosContext* ctx = g_active_ctx.load(std::memory_order_acquire);
    if (!ctx || !data || width == 0 || height == 0) return;

    int32_t w = std::min<int32_t>(static_cast<int32_t>(width), MAX_FRAME_W);
    int32_t h = std::min<int32_t>(static_cast<int32_t>(height), MAX_FRAME_H);

    std::lock_guard<std::mutex> lock(ctx->video_mutex);
    if (static_cast<int32_t>(ctx->frame_rgba.size()) < w * h) {
        ctx->frame_rgba.resize(static_cast<size_t>(w) * static_cast<size_t>(h));
    }
    ctx->frame_w = w;
    ctx->frame_h = h;

    const uint8_t* src_bytes = reinterpret_cast<const uint8_t*>(data);
    if (ctx->frame_pixel_format == RETRO_PIXEL_FORMAT_XRGB8888) {
        for (int32_t y = 0; y < h; ++y) {
            const uint32_t* row = reinterpret_cast<const uint32_t*>(src_bytes + static_cast<size_t>(y) * pitch);
            uint32_t* dst = &ctx->frame_rgba[static_cast<size_t>(y) * w];
            for (int32_t x = 0; x < w; ++x) {
                uint32_t px = row[x];
                uint32_t r = (px >> 16) & 0xFFu;
                uint32_t g = (px >> 8) & 0xFFu;
                uint32_t b = px & 0xFFu;
                dst[x] = 0xFF000000u | (b << 16) | (g << 8) | r;
            }
        }
    } else {
        for (int32_t y = 0; y < h; ++y) {
            const uint16_t* row = reinterpret_cast<const uint16_t*>(src_bytes + static_cast<size_t>(y) * pitch);
            uint32_t* dst = &ctx->frame_rgba[static_cast<size_t>(y) * w];
            for (int32_t x = 0; x < w; ++x) {
                uint16_t px = row[x];
                uint32_t r5 = (px >> 11) & 0x1Fu;
                uint32_t g6 = (px >> 5) & 0x3Fu;
                uint32_t b5 = px & 0x1Fu;
                uint32_t r = (r5 << 3) | (r5 >> 2);
                uint32_t g = (g6 << 2) | (g6 >> 4);
                uint32_t b = (b5 << 3) | (b5 >> 2);
                dst[x] = 0xFF000000u | (b << 16) | (g << 8) | r;
            }
        }
    }
}

static size_t RETRO_CALLCONV storm_audio_batch_cb(const int16_t* data, size_t frames) {
    StormWindosContext* ctx = g_active_ctx.load(std::memory_order_acquire);
    if (!ctx || !data || frames == 0) return frames;

    std::lock_guard<std::mutex> lock(ctx->audio_mutex);
    const size_t cap = AUDIO_RING_FRAMES;
    for (size_t i = 0; i < frames; ++i) {
        if (ctx->audio_count >= cap) {
            ctx->audio_read_pos = (ctx->audio_read_pos + 1) % cap;
            ctx->audio_count--;
        }
        size_t idx = ctx->audio_write_pos * 2;
        ctx->audio_ring[idx] = data[i * 2];
        ctx->audio_ring[idx + 1] = data[i * 2 + 1];
        ctx->audio_write_pos = (ctx->audio_write_pos + 1) % cap;
        ctx->audio_count++;
    }
    return frames;
}

static void RETRO_CALLCONV storm_audio_sample_cb(int16_t left, int16_t right) {
    int16_t buf[2] = {left, right};
    storm_audio_batch_cb(buf, 1);
}

static void RETRO_CALLCONV storm_input_poll_cb(void) {
}

static int16_t RETRO_CALLCONV storm_input_state_cb(unsigned port, unsigned device, unsigned index, unsigned id) {
    StormWindosContext* ctx = g_active_ctx.load(std::memory_order_acquire);
    if (!ctx) return 0;

    if (device == RETRO_DEVICE_JOYPAD) {
        if (port >= 2) return 0;
        uint32_t mask = ctx->gamepad_mask[port];
        if (id == RETRO_DEVICE_ID_JOYPAD_MASK) {
            return static_cast<int16_t>(mask & 0xFFFFu);
        }
        if (id < 16) {
            return (mask & (1u << id)) ? 1 : 0;
        }
        return 0;
    }

    if (device == RETRO_DEVICE_ANALOG) {
        if (port >= 2) return 0;
        if (index == RETRO_DEVICE_INDEX_ANALOG_LEFT) {
            if (id == RETRO_DEVICE_ID_ANALOG_X) return ctx->analog_lx[port];
            if (id == RETRO_DEVICE_ID_ANALOG_Y) return ctx->analog_ly[port];
        } else if (index == RETRO_DEVICE_INDEX_ANALOG_RIGHT) {
            if (id == RETRO_DEVICE_ID_ANALOG_X) return ctx->analog_rx[port];
            if (id == RETRO_DEVICE_ID_ANALOG_Y) return ctx->analog_ry[port];
        }
        return 0;
    }

    if (device == RETRO_DEVICE_KEYBOARD) {
        if (id < RETROK_LAST) {
            return ctx->key_state[id] ? 1 : 0;
        }
        return 0;
    }

    if (device == RETRO_DEVICE_MOUSE) {
        std::lock_guard<std::mutex> lock(ctx->mouse_mutex);
        switch (id) {
            case RETRO_DEVICE_ID_MOUSE_X: {
                int16_t v = static_cast<int16_t>(std::clamp<int32_t>(ctx->mouse_dx, -32767, 32767));
                ctx->mouse_dx = 0;
                return v;
            }
            case RETRO_DEVICE_ID_MOUSE_Y: {
                int16_t v = static_cast<int16_t>(std::clamp<int32_t>(ctx->mouse_dy, -32767, 32767));
                ctx->mouse_dy = 0;
                return v;
            }
            case RETRO_DEVICE_ID_MOUSE_LEFT: return (ctx->mouse_buttons & STORM_MOUSE_LEFT) ? 1 : 0;
            case RETRO_DEVICE_ID_MOUSE_RIGHT: return (ctx->mouse_buttons & STORM_MOUSE_RIGHT) ? 1 : 0;
            case RETRO_DEVICE_ID_MOUSE_MIDDLE: return (ctx->mouse_buttons & STORM_MOUSE_MIDDLE) ? 1 : 0;
            case RETRO_DEVICE_ID_MOUSE_WHEELUP: {
                if (ctx->mouse_wheel > 0) { ctx->mouse_wheel--; return 1; }
                return 0;
            }
            case RETRO_DEVICE_ID_MOUSE_WHEELDOWN: {
                if (ctx->mouse_wheel < 0) { ctx->mouse_wheel++; return 1; }
                return 0;
            }
            default: return 0;
        }
    }

    if ((device & 0xFFu) == RETRO_DEVICE_POINTER) {
        if (index > 0) return 0;
        std::lock_guard<std::mutex> lock(ctx->mouse_mutex);
        switch (id) {
            case RETRO_DEVICE_ID_POINTER_X: return static_cast<int16_t>(std::clamp<int32_t>(ctx->mouse_abs_x, -0x7fff, 0x7fff));
            case RETRO_DEVICE_ID_POINTER_Y: return static_cast<int16_t>(std::clamp<int32_t>(ctx->mouse_abs_y, -0x7fff, 0x7fff));
            case RETRO_DEVICE_ID_POINTER_PRESSED: return (ctx->mouse_buttons & (STORM_MOUSE_LEFT | STORM_MOUSE_RIGHT)) ? 1 : 0;
            case RETRO_DEVICE_ID_POINTER_COUNT: return (ctx->mouse_buttons & (STORM_MOUSE_LEFT | STORM_MOUSE_RIGHT)) ? 1 : 0;
            default: return 0;
        }
    }

    return 0;
}

static bool is_msx_platform(int32_t plat) {
    return plat == STORM_PLATFORM_MSX ||
           plat == STORM_PLATFORM_MSX2 ||
           plat == STORM_PLATFORM_MSX2_PLUS ||
           plat == STORM_PLATFORM_MSX_TURBO_R;
}

static std::string select_msx_machine(const std::string& sys_dir, int32_t plat) {
    auto has_dir = [&](const char* name) {
        std::error_code ec;
        return !sys_dir.empty() && fs::exists(fs::u8path(sys_dir) / "Machines" / name / "config.ini", ec);
    };
    auto has_rom = [&](const char* rel) {
        std::error_code ec;
        return !sys_dir.empty() && fs::exists(fs::u8path(sys_dir) / rel, ec);
    };

    switch (plat) {
        case STORM_PLATFORM_MSX_TURBO_R:
            if (has_rom("Machines/Shared Roms/MSXTR.ROM") && has_dir("MSXturboR")) return "MSXturboR";
            if (has_dir("MSXturboR - C-BIOS")) return "MSXturboR - C-BIOS";
            return "MSX2+ - C-BIOS";
        case STORM_PLATFORM_MSX2_PLUS:
            if (has_rom("Machines/Shared Roms/MSX2P.ROM") && has_dir("MSX2+")) return "MSX2+";
            return "MSX2+ - C-BIOS";
        case STORM_PLATFORM_MSX2:
            if (has_rom("Machines/Shared Roms/MSX2.ROM") && has_dir("MSX2")) return "MSX2";
            return "MSX2 - C-BIOS";
        case STORM_PLATFORM_MSX:
        default:
            if (has_rom("Machines/Shared Roms/MSX.ROM") && has_dir("MSX")) return "MSX";
            return "MSX - C-BIOS";
    }
}

static void configure_backend_options(StormWindosContext* ctx) {
    ctx->active_options.clear();
    int32_t cmode = storm_compiler_get_mode();

    if (ctx->backend == STORM_CORE_BLUEMSX) {
        std::string mname = select_msx_machine(ctx->system_dir, ctx->platform);
        ctx->machine_name = mname;
        ctx->active_options["bluemsx_msxtype"] = mname;
        ctx->active_options["bluemsx_vdp_synctype"] = "Auto";
        ctx->active_options["bluemsx_ym2413_enable"] = "enabled";
        ctx->active_options["bluemsx_nospritelimits"] = (cmode >= STORM_COMPILER_TURBO) ? "ON" : "OFF";
        ctx->active_options["bluemsx_overscan"] = "disabled";
        ctx->active_options["bluemsx_rtc_source"] = "Host Clock";
        ctx->active_options["bluemsx_auto_rewind_cas"] = "ON";
        ctx->active_options["bluemsx_cartmapper"] = "Auto";
        return;
    }

    ctx->active_options["dosbox_pure_cpu_core"] = (cmode == STORM_COMPILER_OFF) ? "normal" : "dynamic";
    ctx->active_options["dosbox_pure_voodoo_perf"] = "1";
    ctx->active_options["dosbox_pure_menu_time"] = "99";
    ctx->active_options["dosbox_pure_savestate"] = "on";
    ctx->active_options["dosbox_pure_aspect_correction"] = "false";
    ctx->active_options["dosbox_pure_mouse_input"] = "true";
    ctx->active_options["dosbox_pure_sblaster_type"] = "sb16";
    ctx->active_options["dosbox_pure_gus"] = "true";

    if (ctx->platform == STORM_PLATFORM_WINDOWS_9X) {
        ctx->machine_name = "Pentium MMX + S3 Trio64 + 3dfx Voodoo";
        ctx->active_options["dosbox_pure_machine"] = "svga";
        ctx->active_options["dosbox_pure_svga"] = "s3";
        ctx->active_options["dosbox_pure_svgamem"] = "4";
        ctx->active_options["dosbox_pure_voodoo"] = "12mb";
        ctx->active_options["dosbox_pure_memory_size"] = "64";
        ctx->active_options["dosbox_pure_cpu_type"] = "pentium";
        ctx->active_options["dosbox_pure_cycles"] = (cmode >= STORM_COMPILER_TURBO) ? "max" : "auto";
        ctx->active_options["dosbox_pure_cycles_scale"] = (cmode >= STORM_COMPILER_MAX) ? "1.2" : "1.0";
    } else if (ctx->platform == STORM_PLATFORM_WINDOWS_3X) {
        ctx->machine_name = "486DX2 + S3 Trio64 SVGA";
        ctx->active_options["dosbox_pure_machine"] = "svga";
        ctx->active_options["dosbox_pure_svga"] = "s3";
        ctx->active_options["dosbox_pure_svgamem"] = "2";
        ctx->active_options["dosbox_pure_voodoo"] = "off";
        ctx->active_options["dosbox_pure_memory_size"] = "16";
        ctx->active_options["dosbox_pure_cpu_type"] = "486_slow";
        ctx->active_options["dosbox_pure_cycles"] = (cmode >= STORM_COMPILER_TURBO) ? "max" : "auto";
    } else {
        ctx->machine_name = "MS-DOS PC (SVGA + SB16 + GUS + 3dfx)";
        ctx->active_options["dosbox_pure_machine"] = "svga";
        ctx->active_options["dosbox_pure_svga"] = "s3";
        ctx->active_options["dosbox_pure_voodoo"] = "4mb";
        ctx->active_options["dosbox_pure_memory_size"] = "16";
        ctx->active_options["dosbox_pure_cpu_type"] = "auto";
        ctx->active_options["dosbox_pure_cycles"] = (cmode >= STORM_COMPILER_MAX) ? "max" : "auto";
    }
}

static void unload_game_locked(StormWindosContext* ctx) {
    if (!ctx || !ctx->loaded) return;
    g_active_ctx.store(ctx, std::memory_order_release);
    if (ctx->backend == STORM_CORE_BLUEMSX) {
        bmsx_retro_unload_game();
        bmsx_retro_deinit();
    } else if (ctx->backend == STORM_CORE_DOSBOX_PURE) {
        dbp_retro_unload_game();
        dbp_retro_deinit();
    }
    ctx->loaded = false;
    ctx->dbp_keyboard_cb.callback = nullptr;
    std::memset(ctx->key_state, 0, sizeof(ctx->key_state));
}

extern "C" {

STORM_WINDOS_API const char* storm_windos_version(void) {
    return STORM_WINDOS_VERSION_STRING;
}

STORM_WINDOS_API StormWindosContext* storm_windos_create(void) {
    auto* ctx = new StormWindosContext();
    ctx->frame_rgba.resize(static_cast<size_t>(MAX_FRAME_W) * static_cast<size_t>(MAX_FRAME_H), 0xFF000000u);
    ctx->audio_ring.resize(AUDIO_RING_FRAMES * 2, 0);
    return ctx;
}

STORM_WINDOS_API void storm_windos_destroy(StormWindosContext* ctx) {
    if (!ctx) return;
    {
        std::lock_guard<std::mutex> lock(ctx->api_mutex);
        unload_game_locked(ctx);
    }
    delete ctx;
}

STORM_WINDOS_API void storm_windos_set_system_dir(StormWindosContext* ctx, const char* path) {
    if (!ctx) return;
    ctx->system_dir = path ? path : "";
}

STORM_WINDOS_API void storm_windos_set_save_dir(StormWindosContext* ctx, const char* path) {
    if (!ctx) return;
    ctx->save_dir = path ? path : "";
}

STORM_WINDOS_API void storm_windos_set_platform_hint(StormWindosContext* ctx, int32_t platform) {
    if (!ctx) return;
    ctx->platform_hint = platform;
}

STORM_WINDOS_API void storm_windos_set_os_disk_image(StormWindosContext* ctx, const char* path) {
    if (!ctx) return;
    ctx->os_disk_image = path ? path : "";
}

STORM_WINDOS_API void storm_windos_set_core_option(StormWindosContext* ctx, const char* key, const char* value) {
    if (!ctx || !key) return;
    if (value) ctx->core_options[key] = value;
    else ctx->core_options.erase(key);
}

STORM_WINDOS_API void storm_windos_set_compiler_mode(StormWindosContext* ctx, int32_t mode) {
    (void)ctx;
    storm_compiler_set_mode(mode);
}

STORM_WINDOS_API int32_t storm_windos_get_compiler_mode(const StormWindosContext* ctx) {
    (void)ctx;
    return storm_compiler_get_mode();
}

STORM_WINDOS_API void storm_windos_get_compiler_stats(const StormWindosContext* ctx, StormWindosCompilerStats* out_stats) {
    (void)ctx;
    storm_compiler_get_stats(out_stats);
}

STORM_WINDOS_API int32_t storm_windos_detect_platform_file(const char* path) {
    if (!path || !*path) return STORM_PLATFORM_NONE;
    std::string low = to_lower_ascii(path);

    if (low.find("turbo r") != std::string::npos || low.find("turbor") != std::string::npos) return STORM_PLATFORM_MSX_TURBO_R;
    if (low.find("msx2+") != std::string::npos || low.find("msx 2+") != std::string::npos) return STORM_PLATFORM_MSX2_PLUS;
    if (low.find("msx2") != std::string::npos || low.find("msx 2") != std::string::npos || ends_with(low, ".mx2")) return STORM_PLATFORM_MSX2;
    if (low.find("windows 9") != std::string::npos || low.find("win95") != std::string::npos || low.find("win98") != std::string::npos || low.find("win9x") != std::string::npos) return STORM_PLATFORM_WINDOWS_9X;
    if (low.find("windows 3") != std::string::npos || low.find("win31") != std::string::npos || low.find("win3x") != std::string::npos) return STORM_PLATFORM_WINDOWS_3X;

    if (ends_with(low, ".mx1") || ends_with(low, ".cas") || ends_with(low, ".rom") || ends_with(low, ".dsk")) {
        return STORM_PLATFORM_MSX;
    }

    if (ends_with(low, ".dosz") || ends_with(low, ".exe") || ends_with(low, ".com") || ends_with(low, ".bat") || ends_with(low, ".exo")) {
        return STORM_PLATFORM_MS_DOS;
    }

    if (ends_with(low, ".zip")) {
        ZipInspectResult zr = inspect_zip_file(path);
        if (zr.has_win9x_sig) return STORM_PLATFORM_WINDOWS_9X;
        if (zr.has_win3x_sig) return STORM_PLATFORM_WINDOWS_3X;
        if (zr.has_msx_rom && zr.best_score < 0) return STORM_PLATFORM_MSX;
        return STORM_PLATFORM_MS_DOS;
    }

    if (ends_with(low, ".img") || ends_with(low, ".vhd") || ends_with(low, ".iso") || ends_with(low, ".cue") || ends_with(low, ".chd")) {
        std::ifstream f(fs::u8path(path), std::ios::binary);
        if (f) {
            std::vector<char> buf(512 * 1024);
            f.read(buf.data(), static_cast<std::streamsize>(buf.size()));
            std::streamsize n = f.gcount();
            std::string view(buf.data(), static_cast<size_t>(n));
            if (view.find("WIN98") != std::string::npos || view.find("WIN95") != std::string::npos ||
                view.find("VMM32") != std::string::npos || view.find("FAT32") != std::string::npos) {
                return STORM_PLATFORM_WINDOWS_9X;
            }
            if (view.find("WIN386") != std::string::npos || view.find("WINDOWS 3") != std::string::npos) {
                return STORM_PLATFORM_WINDOWS_3X;
            }
        }
        return STORM_PLATFORM_MS_DOS;
    }

    return STORM_PLATFORM_MS_DOS;
}

STORM_WINDOS_API int32_t storm_windos_load_game(StormWindosContext* ctx, const char* path, int32_t platform_override) {
    if (!ctx || !path || !*path) return -1;
    std::lock_guard<std::mutex> lock(ctx->api_mutex);

    unload_game_locked(ctx);

    int32_t plat = platform_override;
    if (plat == STORM_PLATFORM_NONE) plat = storm_windos_detect_platform_file(path);
    if (plat == STORM_PLATFORM_NONE) plat = ctx->platform_hint;
    if (plat == STORM_PLATFORM_NONE) plat = STORM_PLATFORM_MS_DOS;

    ctx->platform = plat;
    ctx->backend = is_msx_platform(plat) ? STORM_CORE_BLUEMSX : STORM_CORE_DOSBOX_PURE;
    ctx->loaded_path = path;
    ctx->effective_launch_path = path;

    configure_backend_options(ctx);
    if (ctx->backend == STORM_CORE_DOSBOX_PURE) {
        std::string low = to_lower_ascii(path);
        if (ends_with(low, ".zip") && low.find('#') == std::string::npos) {
            ZipInspectResult zr = inspect_zip_file(path);
            if (!zr.has_dosbox_bat && !zr.best_launch_entry.empty() && zr.best_score >= 300) {
                ctx->active_options["storm_autoboot_target"] = zr.best_launch_entry;
            }
        } else if (ends_with(low, ".img") || ends_with(low, ".vhd")) {
            /* Boot directly from mounted floppy/disk image if it has a valid bootsector */
            std::ifstream bf(fs::u8path(path), std::ios::binary);
            uint8_t sec[512] = {};
            if (bf && bf.read(reinterpret_cast<char*>(sec), 512) && sec[510] == 0x55 && sec[511] == 0xAA) {
                ctx->active_options["storm_boot_drive"] = "A";
            }
        }
    }
    storm_compiler_reset_stats(
        ctx->backend == STORM_CORE_BLUEMSX
            ? "blueMSX-STORM (Z80/R800 Superblock)"
            : "DOSBox-Pure-STORM (x86 Dynrec + 8K FastDispatch)"
    );

    g_active_ctx.store(ctx, std::memory_order_release);

    bool ok = false;
    struct retro_system_av_info av_info{};
    struct retro_game_info game_info{};
    game_info.path = ctx->effective_launch_path.c_str();
    game_info.data = nullptr;
    game_info.size = 0;
    game_info.meta = nullptr;

    uint64_t fsize = 0;
    uint32_t fcrc = 0;
    {
        std::ifstream f(fs::u8path(path), std::ios::binary | std::ios::ate);
        if (f) {
            fsize = static_cast<uint64_t>(f.tellg());
            f.seekg(0, std::ios::beg);
            size_t to_read = static_cast<size_t>(std::min<uint64_t>(fsize, 8ull * 1024ull * 1024ull));
            std::vector<uint8_t> buf(to_read);
            f.read(reinterpret_cast<char*>(buf.data()), static_cast<std::streamsize>(to_read));
            fcrc = crc32_simple(buf.data(), to_read);
        }
    }

    if (ctx->backend == STORM_CORE_BLUEMSX) {
        bmsx_retro_set_environment(storm_environ_cb);
        bmsx_retro_set_video_refresh(storm_video_cb);
        bmsx_retro_set_audio_sample(storm_audio_sample_cb);
        bmsx_retro_set_audio_sample_batch(storm_audio_batch_cb);
        bmsx_retro_set_input_poll(storm_input_poll_cb);
        bmsx_retro_set_input_state(storm_input_state_cb);
        bmsx_retro_init();
        ok = bmsx_retro_load_game(&game_info);
        if (ok) {
            bmsx_retro_get_system_av_info(&av_info);
            bmsx_retro_set_controller_port_device(0, RETRO_DEVICE_JOYPAD);
            bmsx_retro_set_controller_port_device(1, RETRO_DEVICE_JOYPAD);
        } else {
            bmsx_retro_deinit();
        }
    } else {
        dbp_retro_set_environment(storm_environ_cb);
        dbp_retro_set_video_refresh(storm_video_cb);
        dbp_retro_set_audio_sample(storm_audio_sample_cb);
        dbp_retro_set_audio_sample_batch(storm_audio_batch_cb);
        dbp_retro_set_input_poll(storm_input_poll_cb);
        dbp_retro_set_input_state(storm_input_state_cb);
        dbp_retro_init();
        ok = dbp_retro_load_game(&game_info);
        if (ok) {
            dbp_retro_get_system_av_info(&av_info);
            dbp_retro_set_controller_port_device(0, RETRO_DEVICE_JOYPAD);
        } else {
            dbp_retro_deinit();
        }
    }

    if (!ok) {
        ctx->loaded = false;
        return -2;
    }

    ctx->loaded = true;
    ctx->frame_w = av_info.geometry.base_width > 0 ? static_cast<int32_t>(av_info.geometry.base_width) : 320;
    ctx->frame_h = av_info.geometry.base_height > 0 ? static_cast<int32_t>(av_info.geometry.base_height) : 240;
    ctx->fps = av_info.timing.fps > 1.0 ? av_info.timing.fps : 60.0;
    ctx->aspect_ratio = av_info.geometry.aspect_ratio > 0.0f ? av_info.geometry.aspect_ratio : 4.0f / 3.0f;
    ctx->sample_rate = av_info.timing.sample_rate > 1000.0 ? static_cast<int32_t>(av_info.timing.sample_rate) : 44100;

    std::memset(&ctx->rom_info, 0, sizeof(ctx->rom_info));
    ctx->rom_info.platform = ctx->platform;
    ctx->rom_info.backend = ctx->backend;
    ctx->rom_info.crc32 = fcrc;
    ctx->rom_info.rom_size = fsize;
    std::string stem = fs::u8path(path).stem().u8string();
    std::snprintf(ctx->rom_info.title, sizeof(ctx->rom_info.title), "%s", stem.c_str());
    std::snprintf(ctx->rom_info.launch_target, sizeof(ctx->rom_info.launch_target), "%s", ctx->effective_launch_path.c_str());
    std::snprintf(ctx->rom_info.active_core, sizeof(ctx->rom_info.active_core), "%s",
                  ctx->backend == STORM_CORE_BLUEMSX ? "blueMSX-STORM" : "DOSBox-Pure-STORM");
    std::snprintf(ctx->rom_info.machine_name, sizeof(ctx->rom_info.machine_name), "%s", ctx->machine_name.c_str());

    return 0;
}

STORM_WINDOS_API void storm_windos_unload_game(StormWindosContext* ctx) {
    if (!ctx) return;
    std::lock_guard<std::mutex> lock(ctx->api_mutex);
    unload_game_locked(ctx);
}

STORM_WINDOS_API void storm_windos_reset(StormWindosContext* ctx) {
    if (!ctx || !ctx->loaded) return;
    std::lock_guard<std::mutex> lock(ctx->api_mutex);
    g_active_ctx.store(ctx, std::memory_order_release);
    if (ctx->backend == STORM_CORE_BLUEMSX) {
        storm_compiler_msx_invalidate_all();
        bmsx_retro_reset();
    } else {
        storm_compiler_x86_invalidate_all();
        dbp_retro_reset();
    }
}

STORM_WINDOS_API int32_t storm_windos_is_loaded(const StormWindosContext* ctx) {
    return (ctx && ctx->loaded) ? 1 : 0;
}

STORM_WINDOS_API void storm_windos_get_rom_info(const StormWindosContext* ctx, StormWindosRomInfo* out_info) {
    if (!ctx || !out_info) return;
    *out_info = ctx->rom_info;
}

STORM_WINDOS_API void storm_windos_run_frame(StormWindosContext* ctx) {
    if (!ctx || !ctx->loaded) return;
    std::lock_guard<std::mutex> lock(ctx->api_mutex);
    g_active_ctx.store(ctx, std::memory_order_release);
    if (ctx->backend == STORM_CORE_BLUEMSX) bmsx_retro_run();
    else dbp_retro_run();
}

STORM_WINDOS_API void storm_windos_get_video_info(const StormWindosContext* ctx, StormWindosVideoInfo* out_info) {
    if (!ctx || !out_info) return;
    std::lock_guard<std::mutex> lock(const_cast<std::mutex&>(ctx->video_mutex));
    out_info->width = ctx->frame_w;
    out_info->height = ctx->frame_h;
    out_info->fps = ctx->fps;
    out_info->aspect_ratio = ctx->aspect_ratio;
}

STORM_WINDOS_API int32_t storm_windos_copy_frame(const StormWindosContext* ctx, uint32_t* dst, int32_t max_pixels, int32_t pixel_format, int32_t* out_w, int32_t* out_h) {
    if (!ctx || !dst || max_pixels <= 0) return 0;
    std::lock_guard<std::mutex> lock(const_cast<std::mutex&>(ctx->video_mutex));
    int32_t w = ctx->frame_w;
    int32_t h = ctx->frame_h;
    int32_t count = w * h;
    if (count <= 0 || count > max_pixels) return 0;
    if (out_w) *out_w = w;
    if (out_h) *out_h = h;

    if (pixel_format == STORM_PIXEL_FORMAT_BGRA8888) {
        for (int32_t i = 0; i < count; ++i) {
            uint32_t rgba = ctx->frame_rgba[static_cast<size_t>(i)];
            uint32_t r = rgba & 0xFFu;
            uint32_t g = (rgba >> 8) & 0xFFu;
            uint32_t b = (rgba >> 16) & 0xFFu;
            uint32_t a = (rgba >> 24) & 0xFFu;
            dst[i] = (a << 24) | (r << 16) | (g << 8) | b;
        }
    } else {
        std::memcpy(dst, ctx->frame_rgba.data(), static_cast<size_t>(count) * sizeof(uint32_t));
    }
    return count;
}

STORM_WINDOS_API void storm_windos_get_audio_info(const StormWindosContext* ctx, StormWindosAudioInfo* out_info) {
    if (!ctx || !out_info) return;
    out_info->sample_rate = ctx->sample_rate;
    out_info->channels = 2;
}

STORM_WINDOS_API int32_t storm_windos_read_audio(StormWindosContext* ctx, int16_t* dst_stereo, int32_t max_frames) {
    if (!ctx || !dst_stereo || max_frames <= 0) return 0;
    std::lock_guard<std::mutex> lock(ctx->audio_mutex);
    int32_t to_read = static_cast<int32_t>(std::min<size_t>(ctx->audio_count, static_cast<size_t>(max_frames)));
    for (int32_t i = 0; i < to_read; ++i) {
        size_t idx = ctx->audio_read_pos * 2;
        dst_stereo[i * 2] = ctx->audio_ring[idx];
        dst_stereo[i * 2 + 1] = ctx->audio_ring[idx + 1];
        ctx->audio_read_pos = (ctx->audio_read_pos + 1) % AUDIO_RING_FRAMES;
    }
    ctx->audio_count -= static_cast<size_t>(to_read);
    return to_read;
}

STORM_WINDOS_API void storm_windos_set_gamepad_state(StormWindosContext* ctx, int32_t port, uint32_t buttons_mask, int16_t lx, int16_t ly, int16_t rx, int16_t ry) {
    if (!ctx || port < 0 || port >= 2) return;
    ctx->gamepad_mask[port] = buttons_mask;
    ctx->analog_lx[port] = lx;
    ctx->analog_ly[port] = ly;
    ctx->analog_rx[port] = rx;
    ctx->analog_ry[port] = ry;
}

STORM_WINDOS_API void storm_windos_send_key_event(StormWindosContext* ctx, uint32_t retro_key, int32_t pressed, uint32_t unicode_char, uint16_t modifiers) {
    if (!ctx || retro_key >= RETROK_LAST) return;
    ctx->key_state[retro_key] = pressed ? 1 : 0;
    if (ctx->dbp_keyboard_cb.callback) {
        ctx->dbp_keyboard_cb.callback(pressed != 0, retro_key, unicode_char, modifiers);
    }
}

STORM_WINDOS_API void storm_windos_send_mouse_event(StormWindosContext* ctx, int32_t dx, int32_t dy, int32_t abs_x, int32_t abs_y, int32_t is_absolute, uint32_t buttons_mask, int32_t wheel_delta) {
    if (!ctx) return;
    std::lock_guard<std::mutex> lock(ctx->mouse_mutex);
    ctx->mouse_dx += dx;
    ctx->mouse_dy += dy;
    if (is_absolute) {
        ctx->mouse_abs_x = abs_x;
        ctx->mouse_abs_y = abs_y;
    }
    ctx->mouse_buttons = buttons_mask;
    ctx->mouse_wheel += wheel_delta;
}

STORM_WINDOS_API size_t storm_windos_get_state_size(StormWindosContext* ctx) {
    if (!ctx || !ctx->loaded) return 0;
    std::lock_guard<std::mutex> lock(ctx->api_mutex);
    g_active_ctx.store(ctx, std::memory_order_release);
    return (ctx->backend == STORM_CORE_BLUEMSX) ? bmsx_retro_serialize_size() : dbp_retro_serialize_size();
}

STORM_WINDOS_API int32_t storm_windos_save_state(StormWindosContext* ctx, void* dst, size_t capacity) {
    if (!ctx || !ctx->loaded || !dst || capacity == 0) return 0;
    std::lock_guard<std::mutex> lock(ctx->api_mutex);
    g_active_ctx.store(ctx, std::memory_order_release);
    bool ok = (ctx->backend == STORM_CORE_BLUEMSX) ? bmsx_retro_serialize(dst, capacity) : dbp_retro_serialize(dst, capacity);
    return ok ? 1 : 0;
}

STORM_WINDOS_API int32_t storm_windos_load_state(StormWindosContext* ctx, const void* src, size_t size) {
    if (!ctx || !ctx->loaded || !src || size == 0) return 0;
    std::lock_guard<std::mutex> lock(ctx->api_mutex);
    g_active_ctx.store(ctx, std::memory_order_release);
    bool ok = (ctx->backend == STORM_CORE_BLUEMSX) ? bmsx_retro_unserialize(src, size) : dbp_retro_unserialize(src, size);
    return ok ? 1 : 0;
}

STORM_WINDOS_API size_t storm_windos_get_memory_size(StormWindosContext* ctx, int32_t region_id) {
    if (!ctx || !ctx->loaded) return 0;
    return (ctx->backend == STORM_CORE_BLUEMSX) ? bmsx_retro_get_memory_size(static_cast<unsigned>(region_id)) : dbp_retro_get_memory_size(static_cast<unsigned>(region_id));
}

STORM_WINDOS_API void* storm_windos_get_memory_data(StormWindosContext* ctx, int32_t region_id) {
    if (!ctx || !ctx->loaded) return nullptr;
    return (ctx->backend == STORM_CORE_BLUEMSX) ? bmsx_retro_get_memory_data(static_cast<unsigned>(region_id)) : dbp_retro_get_memory_data(static_cast<unsigned>(region_id));
}

} // extern "C"
