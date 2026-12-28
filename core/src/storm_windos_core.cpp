#include "storm_windos_core.h"
#include "storm_pc86_core.h"
#include "storm_netplay_transport.hpp"
#include "../jni/storm_postprocess.hpp"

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
constexpr size_t  AUDIO_RING_MASK = AUDIO_RING_FRAMES - 1;

std::string to_lower_ascii(std::string s) {
    for (size_t i = 0; i < s.size(); ++i) {
        unsigned char c = static_cast<unsigned char>(s[i]);
        if (c < 0x80) {
            s[i] = static_cast<char>(std::tolower(c));
        } else if (c == 0xD0 && i + 1 < s.size()) {
            unsigned char c2 = static_cast<unsigned char>(s[i + 1]);
            if (c2 >= 0x90 && c2 <= 0x9F) {
                s[i + 1] = static_cast<char>(c2 + 0x20);
                ++i;
            } else if (c2 >= 0xA0 && c2 <= 0xAF) {
                s[i] = static_cast<char>(0xD1);
                s[i + 1] = static_cast<char>(c2 - 0x20);
                ++i;
            } else if (c2 == 0x81) {
                s[i] = static_cast<char>(0xD1);
                s[i + 1] = static_cast<char>(0x91);
                ++i;
            }
        }
    }
    return s;
}

bool ends_with(const std::string& s, const std::string& suffix) {
    if (s.size() < suffix.size()) return false;
    return s.compare(s.size() - suffix.size(), suffix.size(), suffix) == 0;
}

bool contains_any(const std::string& s, std::initializer_list<const char*> needles) {
    for (const char* n : needles) {
        if (s.find(n) != std::string::npos) return true;
    }
    return false;
}

bool is_rejected_system_file(const std::string& low_path) {
    return ends_with(low_path, ".col") ||
           ends_with(low_path, ".sg") ||
           ends_with(low_path, ".sc") ||
           ends_with(low_path, ".sf") ||
           ends_with(low_path, ".sf7") ||
           ends_with(low_path, ".mv") ||
           ends_with(low_path, ".omv") ||
           contains_any(low_path, {"colecovision", "sg-1000", "sg1000", "sc-3000", "sc3000", "sf-7000"});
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
    std::string solo_root_dir;
    std::string cd_subdir;
    bool has_dosbox_bat = false;
    bool has_dosbox_conf = false;
    bool has_win3x_sig = false;
    bool has_win9x_sig = false;
    bool has_msx_rom = false;
    bool has_rejected_rom = false;
    bool has_exo_layout = false;
    std::string best_launch_entry;
    int32_t best_score = -1000;
    std::string best_direct_exec;
    int32_t best_direct_score = -1000;
    bool has_exo_marker = false;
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
        base == "sound.exe" || base == "config.exe" || base == "unins000.exe" ||
        base == "unins001.exe" || base == "uninst.exe" || base == "sndsetup.exe" ||
        base == "soundset.exe" || base == "setmain.exe" || base == "configur.exe" ||
        base == "setup2.exe" || base == "install2.exe" ||
        base == "setup.bat" || base == "install.bat" || base == "setsound.bat" ||
        base == "sound.bat" || base == "config.bat" || base == "sndsetup.bat" ||
        base == "readme.bat" || base == "uninst.bat" ||
        base == "dos4gw.exe" || base == "pmodew.exe" || base == "cwsdpmi.exe" ||
        base == "dos32a.exe" || base == "rtm.exe" || base == "dpmi16bi.exe") {
        return 50;
    }

    int depth = static_cast<int>(std::count(low.begin(), low.end(), '/') + std::count(low.begin(), low.end(), '\\'));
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
    std::string common_root;
    bool root_conflict = false;
    bool has_win_or_root_script = false;
    while (pos + 46 <= cd.size()) {
        if (cd[pos] != 0x50 || cd[pos + 1] != 0x4B || cd[pos + 2] != 0x01 || cd[pos + 3] != 0x02) break;
        uint16_t nlen = read_le16(&cd[pos + 28]);
        uint16_t elen = read_le16(&cd[pos + 30]);
        uint16_t clen = read_le16(&cd[pos + 32]);
        if (pos + 46 + nlen > cd.size()) break;
        std::string name(reinterpret_cast<const char*>(&cd[pos + 46]), nlen);
        std::string low = to_lower_ascii(name);
        if (!root_conflict) {
            size_t fs_pos = name.find_first_of("/\\");
            if (fs_pos == std::string::npos || fs_pos == 0) {
                if (!low.empty() && low.back() != '/' && low.back() != '\\') root_conflict = true;
            } else {
                std::string top = name.substr(0, fs_pos);
                if (common_root.empty()) common_root = top;
                else if (to_lower_ascii(common_root) != to_lower_ascii(top)) root_conflict = true;
                std::string rel_low = (fs_pos + 1 < low.size()) ? low.substr(fs_pos + 1) : std::string();
                if (rel_low == "autoexec.bat" || rel_low == "run.bat" || rel_low == "dosbox.bat" ||
                    rel_low == "dosbox.conf" || rel_low.rfind("windows/", 0) == 0 ||
                    rel_low.find("win.com") != std::string::npos || rel_low.find("win386.exe") != std::string::npos) {
                    has_win_or_root_script = true;
                }
            }
        }
        if (!low.empty() && low.back() != '/') {
            if (low == "dosbox.bat") res.has_dosbox_bat = true;
            if (low == "dosbox.conf" || ends_with(low, "/dosbox.conf") || low == "dosbox.con") res.has_dosbox_conf = true;
            if (contains_any(low, {"!dos/", "!win3x/", "!win9x/", "/util/launch", "exception.bat"})) res.has_exo_layout = true;
            if (low.find("win386.exe") != std::string::npos || low.find("progman.exe") != std::string::npos) {
                res.has_win3x_sig = true;
            }
            if (low.find("vmm32.vxd") != std::string::npos || low.find("kernel32.dll") != std::string::npos) {
                res.has_win9x_sig = true;
            }
            if (ends_with(low, ".mx1") || ends_with(low, ".mx2") || ends_with(low, ".dsk") || ends_with(low, ".cas")) {
                res.has_msx_rom = true;
            }
            if (ends_with(low, ".col") || ends_with(low, ".sg") || ends_with(low, ".sc") || ends_with(low, ".sf") || ends_with(low, ".sf7")) {
                res.has_rejected_rom = true;
            }
            int sc = score_dos_entry(name);
            if (sc > res.best_score) {
                res.best_score = sc;
                res.best_launch_entry = name;
            }
            // Detect nested cd/ or cdrom/ folder (either at root or inside solo root)
            {
                std::string norm_low = low;
                std::replace(norm_low.begin(), norm_low.end(), '\\', '/');
                std::string norm_raw = name;
                std::replace(norm_raw.begin(), norm_raw.end(), '\\', '/');
                size_t cd_pos = std::string::npos;
                if (norm_low.rfind("cd/", 0) == 0) cd_pos = 3;
                else if (norm_low.rfind("cdrom/", 0) == 0) cd_pos = 6;
                else if (!common_root.empty()) {
                    std::string p1 = to_lower_ascii(common_root) + "/cd/";
                    std::string p2 = to_lower_ascii(common_root) + "/cdrom/";
                    if (norm_low.rfind(p1, 0) == 0) cd_pos = p1.size();
                    else if (norm_low.rfind(p2, 0) == 0) cd_pos = p2.size();
                }
                if (cd_pos != std::string::npos && res.cd_subdir.empty() && cd_pos < norm_raw.size()) {
                    res.cd_subdir = norm_raw.substr(0, cd_pos);
                }
            }
        }
        pos += 46 + nlen + elen + clen;
    }
    if (!root_conflict && !common_root.empty() && has_win_or_root_script) {
        res.solo_root_dir = common_root;
        std::string pref = to_lower_ascii(common_root) + "/";
        std::string b_low = to_lower_ascii(res.best_launch_entry);
        if (b_low.size() > pref.size() && (b_low.rfind(pref, 0) == 0 || b_low.rfind(to_lower_ascii(common_root) + "\\", 0) == 0)) {
            res.best_launch_entry = res.best_launch_entry.substr(pref.size());
        }
        std::string d_low = to_lower_ascii(res.best_direct_exec);
        if (d_low.size() > pref.size() && (d_low.rfind(pref, 0) == 0 || d_low.rfind(to_lower_ascii(common_root) + "\\", 0) == 0)) {
            res.best_direct_exec = res.best_direct_exec.substr(pref.size());
        }
    }
    return res;
}

uint32_t crc32_simple(const uint8_t* data, size_t len) {
    static uint32_t table[256];
    static bool initialized = false;
    if (!initialized) {
        for (uint32_t i = 0; i < 256u; ++i) {
            uint32_t c = i;
            for (int b = 0; b < 8; ++b) {
                c = (c & 1u) ? ((c >> 1) ^ 0xEDB88320u) : (c >> 1);
            }
            table[i] = c;
        }
        initialized = true;
    }
    uint32_t crc = 0xFFFFFFFFu;
    for (size_t i = 0; i < len; ++i) {
        crc = table[(crc ^ data[i]) & 0xFFu] ^ (crc >> 8);
    }
    return crc ^ 0xFFFFFFFFu;
}

bool is_msx_family(int32_t plat) {
    return plat == STORM_PLATFORM_MSX ||
           plat == STORM_PLATFORM_MSX2 ||
           plat == STORM_PLATFORM_MSX2_PLUS ||
           plat == STORM_PLATFORM_MSX_TURBO_R ||
           plat == STORM_PLATFORM_SPECTRAVIDEO_SV318;
}

bool is_pc86_default_platform(int32_t plat) {
    (void)plat;
    return false;
}

bool exists_case_insensitive_in_dir(const fs::path& dir, const std::string& filename_lower) {
    std::error_code ec;
    if (!fs::is_directory(dir, ec)) return false;
    if (fs::is_regular_file(dir / filename_lower, ec)) return true;
    for (const auto& entry : fs::directory_iterator(dir, ec)) {
        if (entry.is_regular_file(ec) && to_lower_ascii(entry.path().filename().u8string()) == filename_lower) {
            return true;
        }
    }
    return false;
}

uint64_t fnv1a_64(const std::string& s) {
    uint64_t h = 14695981039346656037ull;
    for (unsigned char c : s) {
        h ^= static_cast<uint64_t>(c);
        h *= 1099511628211ull;
    }
    return h;
}

std::string sanitize_slug(const std::string& s, size_t max_len = 40) {
    std::string out;
    out.reserve(std::min(s.size(), max_len));
    for (unsigned char c : s) {
        if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '-' || c == '_') {
            out.push_back(static_cast<char>(c));
        } else if (c == ' ' || c == '.') {
            if (!out.empty() && out.back() != '_') out.push_back('_');
        }
        if (out.size() >= max_len) break;
    }
    while (!out.empty() && out.back() == '_') out.pop_back();
    return out.empty() ? std::string("game") : out;
}

const char* platform_slug(int32_t plat) {
    switch (plat) {
        case STORM_PLATFORM_MS_DOS: return "dos";
        case STORM_PLATFORM_IBM_PCJR: return "pcjr";
        case STORM_PLATFORM_TANDY_VIS: return "vis";
        case STORM_PLATFORM_WINDOWS_3X: return "win3x";
        case STORM_PLATFORM_WINDOWS_9X: return "win9x";
        case STORM_PLATFORM_MSX: return "msx";
        case STORM_PLATFORM_MSX2: return "msx2";
        case STORM_PLATFORM_MSX2_PLUS: return "msx2p";
        case STORM_PLATFORM_MSX_TURBO_R: return "msxtr";
        case STORM_PLATFORM_SPECTRAVIDEO_SV318: return "svi";
        default: return "windos";
    }
}

std::string resolve_pc86_bios_dir(const std::string& sys_dir) {
    if (sys_dir.empty()) return ".";
    std::error_code ec;
    fs::path base = fs::u8path(sys_dir);
    fs::path p1 = base / "pc86_bios";
    if (fs::is_regular_file(p1 / "BIOS-bochs-latest", ec)) return p1.u8string();
    if (fs::is_regular_file(base / "BIOS-bochs-latest", ec)) return base.u8string();
    fs::path p3 = base.parent_path() / "pc86_bios";
    if (fs::is_regular_file(p3 / "BIOS-bochs-latest", ec)) return p3.u8string();
    return sys_dir;
}

} // namespace

struct StormWindosContext {
    std::mutex api_mutex;
    int32_t platform = STORM_PLATFORM_NONE;
    int32_t platform_hint = STORM_PLATFORM_NONE;
    int32_t backend_override = STORM_CORE_AUTO;
    int32_t backend = STORM_CORE_AUTO;
    bool loaded = false;

    std::string system_dir;
    std::string save_dir;
    std::string effective_save_dir;
    std::string os_disk_image;
    std::string loaded_path;
    std::string effective_launch_path;
    std::string machine_name;

    std::map<std::string, std::string> core_options;
    std::map<std::string, std::string> active_options;
    std::atomic<bool> options_dirty{false};

    /* Lock-free triple-buffered video frames */
    struct FrameSlot {
        std::vector<uint32_t> pixels;
        int32_t w = 320;
        int32_t h = 240;
    };
    FrameSlot frame_slots[3];
    std::atomic<int> back_idx{0};
    std::atomic<int> ready_idx{1};
    std::atomic<int> front_idx{2};
    std::atomic<bool> has_new_ready{false};
    std::atomic<uint64_t> frame_seq{0};
    std::mutex video_mutex; /* Lightweight dimensions/metadata guard */
    int32_t frame_w = 320;
    int32_t frame_h = 240;
    int32_t upscale_scale = 1;
    int32_t upscale_mode = 0;
    std::atomic<float> fast_forward_mult{1.0f};
    uint32_t frame_pixel_format = RETRO_PIXEL_FORMAT_XRGB8888;
    double fps = 60.0;
    float aspect_ratio = 4.0f / 3.0f;

    /* Forte VFX1 VR state */
    std::atomic<int32_t> vr_mode{0}; /* 0=Off, 1=SBS Stereo, 2=Anaglyph Red-Cyan */
    float vr_prev_yaw = 0.0f;
    float vr_prev_pitch = 0.0f;
    bool vr_has_prev = false;

    /* Lock-free SPSC power-of-2 batch audio ring buffer (stereo int16) */
    std::vector<int16_t> audio_ring;
    std::atomic<size_t> audio_read_pos{0};
    std::atomic<size_t> audio_write_pos{0};
    int32_t sample_rate = 44100;

    /* Input state */
    struct PendingKeyEvent {
        uint32_t retro_key;
        bool pressed;
        uint32_t unicode_char;
        uint16_t modifiers;
    };
    uint32_t gamepad_mask[2] = {0, 0};
    int16_t analog_lx[2] = {0, 0};
    int16_t analog_ly[2] = {0, 0};
    int16_t analog_rx[2] = {0, 0};
    int16_t analog_ry[2] = {0, 0};
    uint8_t key_state[RETROK_LAST] = {};
    std::mutex key_mutex;
    std::vector<PendingKeyEvent> pending_keys;
    std::vector<PendingKeyEvent> pending_keys_scratch;
    bool key_phys_down[RETROK_LAST] = {};
    int key_hold_frames[RETROK_LAST] = {};
    uint32_t key_last_unicode[RETROK_LAST] = {};
    uint16_t key_last_mods[RETROK_LAST] = {};

    std::mutex mouse_mutex;
    int32_t mouse_dx = 0;
    int32_t mouse_dy = 0;
    int32_t mouse_abs_x = 0;
    int32_t mouse_abs_y = 0;
    uint32_t mouse_buttons = 0;
    int32_t mouse_wheel = 0;

    retro_keyboard_callback dbp_keyboard_cb = {nullptr};
    retro_disk_control_ext_callback disk_cb_ext = {};
    retro_disk_control_callback disk_cb = {};
    bool has_disk_cb_ext = false;
    bool has_disk_cb = false;
    StormWindosRomInfo rom_info{};
    storm::StormNetplayTransport netplay{};
    storm::StormTripleBuffer<std::vector<uint32_t>> b2_triple_buf{};
};

static std::atomic<StormWindosContext*> g_active_ctx{nullptr};
static std::atomic<int> g_mouse_absolute_mode{0};

extern "C" int storm_windos_mouse_is_absolute(void) {
    return g_mouse_absolute_mode.load(std::memory_order_relaxed);
}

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
            const std::string& sdir = !ctx->effective_save_dir.empty() ? ctx->effective_save_dir : ctx->save_dir;
            *reinterpret_cast<const char**>(data) = sdir.empty() ? "." : sdir.c_str();
            return true;
        }
        case RETRO_ENVIRONMENT_GET_VARIABLE: {
            if (!data || !ctx) return false;
            auto* var = reinterpret_cast<struct retro_variable*>(data);
            var->value = lookup_option(ctx, var->key);
            return var->value != nullptr;
        }
        case RETRO_ENVIRONMENT_GET_VARIABLE_UPDATE: {
            if (data && ctx) {
                *reinterpret_cast<bool*>(data) = ctx->options_dirty.exchange(false, std::memory_order_acq_rel);
            } else if (data) {
                *reinterpret_cast<bool*>(data) = false;
            }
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
        case RETRO_ENVIRONMENT_SET_DISK_CONTROL_INTERFACE: {
            if (data && ctx) {
                ctx->disk_cb = *reinterpret_cast<const struct retro_disk_control_callback*>(data);
                ctx->has_disk_cb = true;
            }
            return true;
        }
        case RETRO_ENVIRONMENT_SET_DISK_CONTROL_EXT_INTERFACE: {
            if (data && ctx) {
                ctx->disk_cb_ext = *reinterpret_cast<const struct retro_disk_control_ext_callback*>(data);
                ctx->has_disk_cb_ext = true;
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

    int bi = ctx->back_idx.load(std::memory_order_relaxed);
    auto& slot = ctx->frame_slots[bi];
    size_t needed = static_cast<size_t>(w) * static_cast<size_t>(h);
    if (slot.pixels.size() < needed) slot.pixels.resize(needed);
    slot.w = w;
    slot.h = h;

    const uint8_t* src_bytes = reinterpret_cast<const uint8_t*>(data);
    if (ctx->frame_pixel_format == RETRO_PIXEL_FORMAT_XRGB8888) {
        storm_compiler_blit_xrgb8888_to_rgba(src_bytes, pitch, slot.pixels.data(), w, h);
    } else {
        storm_compiler_blit_rgb565_to_rgba(src_bytes, pitch, slot.pixels.data(), w, h);
    }

    int prev_ready = ctx->ready_idx.exchange(bi, std::memory_order_acq_rel);
    ctx->back_idx.store(prev_ready, std::memory_order_release);
    ctx->has_new_ready.store(true, std::memory_order_release);
    ctx->frame_seq.fetch_add(1, std::memory_order_release);
    storm::pp_bump_frame_seq();
    ctx->frame_w = w;
    ctx->frame_h = h;
}

static size_t RETRO_CALLCONV storm_audio_batch_cb(const int16_t* data, size_t frames) {
    StormWindosContext* ctx = g_active_ctx.load(std::memory_order_acquire);
    if (!ctx || !data || frames == 0 || ctx->audio_ring.size() < AUDIO_RING_FRAMES * 2) return frames;
    if (frames > AUDIO_RING_FRAMES - 1) {
        data += (frames - (AUDIO_RING_FRAMES - 1)) * 2;
        frames = AUDIO_RING_FRAMES - 1;
    }
    size_t w = ctx->audio_write_pos.load(std::memory_order_relaxed);
    size_t r = ctx->audio_read_pos.load(std::memory_order_acquire);
    size_t free_slots = (AUDIO_RING_FRAMES - 1) - ((w - r) & AUDIO_RING_MASK);
    if (frames > free_slots) {
        ctx->audio_read_pos.store((r + (frames - free_slots)) & AUDIO_RING_MASK, std::memory_order_release);
    }
    size_t first = std::min<size_t>(frames, AUDIO_RING_FRAMES - w);
    std::memcpy(&ctx->audio_ring[w * 2], data, first * 2 * sizeof(int16_t));
    if (frames > first) {
        std::memcpy(&ctx->audio_ring[0], data + first * 2, (frames - first) * 2 * sizeof(int16_t));
    }
    ctx->audio_write_pos.store((w + frames) & AUDIO_RING_MASK, std::memory_order_release);
    return frames;
}

static void RETRO_CALLCONV storm_audio_sample_cb(int16_t left, int16_t right) {
    int16_t buf[2] = {left, right};
    storm_audio_batch_cb(buf, 1);
}

static void RETRO_CALLCONV storm_input_poll_cb(void) {}

static int16_t RETRO_CALLCONV storm_input_state_cb(unsigned port, unsigned device, unsigned index, unsigned id) {
    StormWindosContext* ctx = g_active_ctx.load(std::memory_order_acquire);
    if (!ctx) return 0;

    auto effective_joy_mask = [&](int p) -> uint32_t {
        uint32_t m = ctx->gamepad_mask[p];
        if (ctx->analog_lx[p] < -8000) m |= (1u << RETRO_DEVICE_ID_JOYPAD_LEFT);
        if (ctx->analog_lx[p] >  8000) m |= (1u << RETRO_DEVICE_ID_JOYPAD_RIGHT);
        if (ctx->analog_ly[p] < -8000) m |= (1u << RETRO_DEVICE_ID_JOYPAD_UP);
        if (ctx->analog_ly[p] >  8000) m |= (1u << RETRO_DEVICE_ID_JOYPAD_DOWN);
        return m;
    };

    if (device == RETRO_DEVICE_JOYPAD) {
        int p = (port < 2) ? static_cast<int>(port) : 0;
        uint32_t m = effective_joy_mask(p);
        if (id == RETRO_DEVICE_ID_JOYPAD_MASK) {
            return static_cast<int16_t>(m & 0xFFFFu);
        }
        if (id < 16) {
            return (m & (1u << id)) ? 1 : 0;
        }
        return 0;
    }

    if (device == RETRO_DEVICE_ANALOG) {
        int p = (port < 2) ? static_cast<int>(port) : 0;
        if (index == RETRO_DEVICE_INDEX_ANALOG_LEFT) {
            return (id == RETRO_DEVICE_ID_ANALOG_X) ? ctx->analog_lx[p] : ctx->analog_ly[p];
        }
        if (index == RETRO_DEVICE_INDEX_ANALOG_RIGHT) {
            return (id == RETRO_DEVICE_ID_ANALOG_X) ? ctx->analog_rx[p] : ctx->analog_ry[p];
        }
        return 0;
    }

    if (device == RETRO_DEVICE_KEYBOARD) {
        if (id < RETROK_LAST && ctx->key_state[id]) return 1;
        return 0;
    }

    if (device == RETRO_DEVICE_MOUSE) {
        std::lock_guard<std::mutex> lock(ctx->mouse_mutex);
        switch (id) {
            case RETRO_DEVICE_ID_MOUSE_X: {
                int16_t d = static_cast<int16_t>(std::clamp<int32_t>(ctx->mouse_dx, -32767, 32767));
                ctx->mouse_dx = 0;
                return d;
            }
            case RETRO_DEVICE_ID_MOUSE_Y: {
                int16_t d = static_cast<int16_t>(std::clamp<int32_t>(ctx->mouse_dy, -32767, 32767));
                ctx->mouse_dy = 0;
                return d;
            }
            case RETRO_DEVICE_ID_MOUSE_LEFT:   return (ctx->mouse_buttons & STORM_MOUSE_LEFT) ? 1 : 0;
            case RETRO_DEVICE_ID_MOUSE_RIGHT:  return (ctx->mouse_buttons & STORM_MOUSE_RIGHT) ? 1 : 0;
            case RETRO_DEVICE_ID_MOUSE_MIDDLE: return (ctx->mouse_buttons & STORM_MOUSE_MIDDLE) ? 1 : 0;
            case RETRO_DEVICE_ID_MOUSE_WHEELUP: {
                int16_t w = (ctx->mouse_wheel > 0) ? 1 : 0;
                if (w) ctx->mouse_wheel = 0;
                return w;
            }
            case RETRO_DEVICE_ID_MOUSE_WHEELDOWN: {
                int16_t w = (ctx->mouse_wheel < 0) ? 1 : 0;
                if (w) ctx->mouse_wheel = 0;
                return w;
            }
            default: return 0;
        }
    }

    if (device == RETRO_DEVICE_POINTER) {
        std::lock_guard<std::mutex> lock(ctx->mouse_mutex);
        switch (id) {
            case RETRO_DEVICE_ID_POINTER_X: return static_cast<int16_t>(std::clamp<int32_t>(ctx->mouse_abs_x, -32767, 32767));
            case RETRO_DEVICE_ID_POINTER_Y: return static_cast<int16_t>(std::clamp<int32_t>(ctx->mouse_abs_y, -32767, 32767));
            case RETRO_DEVICE_ID_POINTER_PRESSED:
            case RETRO_DEVICE_ID_POINTER_COUNT: return (ctx->mouse_buttons & (STORM_MOUSE_LEFT | STORM_MOUSE_RIGHT)) ? 1 : 0;
            default: return 0;
        }
    }

    return 0;
}

static std::string select_msx_machine(const std::string& sys_dir, int32_t plat, const std::string& loaded_path) {
    fs::path sys_p = fs::u8path(sys_dir);
    fs::path shared_dir = sys_p / "Machines" / "Shared Roms";
    auto has_dir = [&](const char* name) {
        std::error_code ec;
        return !sys_dir.empty() && fs::exists(sys_p / "Machines" / name / "config.ini", ec);
    };
    auto has_shared_rom = [&](const char* lower_name) {
        return !sys_dir.empty() && exists_case_insensitive_in_dir(shared_dir, lower_name);
    };

    switch (plat) {
        case STORM_PLATFORM_SPECTRAVIDEO_SV318: {
            std::string low_path = to_lower_ascii(loaded_path);
            if (contains_any(low_path, {"svi-328", "svi 328", "sv-328", "sv328"}) &&
                has_dir("SVI - Spectravideo SVI-328")) {
                return "SVI - Spectravideo SVI-328";
            }
            if (has_dir("SVI - Spectravideo SVI-318")) return "SVI - Spectravideo SVI-318";
            if (has_dir("SVI - Spectravideo SVI-328")) return "SVI - Spectravideo SVI-328";
            return "MSX - C-BIOS";
        }
        case STORM_PLATFORM_MSX_TURBO_R: {
            std::string low_path = to_lower_ascii(loaded_path);
            const bool is_disk = ends_with(low_path, ".dsk") || ends_with(low_path, ".m3u");
            const bool has_full_tr = has_shared_rom("msxtr.rom") && has_shared_rom("msxtrmus.rom") &&
                                     has_shared_rom("msxtropt.rom") && has_shared_rom("msxtrext.rom") &&
                                     has_shared_rom("msxkanji.rom") && has_shared_rom("msxdos23.rom") &&
                                     has_shared_rom("xbasic2.rom") && has_shared_rom("kanji.rom");
            if (has_full_tr) {
                if (contains_any(low_path, {"fs-a1gt", "a1gt"}) && has_dir("MSXturboR - Panasonic FS-A1GT")) {
                    return "MSXturboR - Panasonic FS-A1GT";
                }
                if (contains_any(low_path, {"fs-a1st", "a1st"}) && has_dir("MSXturboR - Panasonic FS-A1ST")) {
                    return "MSXturboR - Panasonic FS-A1ST";
                }
                if (has_dir("MSXturboR")) return "MSXturboR";
            }
            if (!is_disk && has_dir("MSXturboR - C-BIOS")) return "MSXturboR - C-BIOS";
            if (has_shared_rom("msx2p.rom") && has_dir("MSX2+")) return "MSX2+";
            return "MSX2+ - C-BIOS";
        }
        case STORM_PLATFORM_MSX2_PLUS:
            if (has_shared_rom("msx2p.rom") && has_dir("MSX2+")) return "MSX2+";
            return "MSX2+ - C-BIOS";
        case STORM_PLATFORM_MSX2:
            if (has_shared_rom("msx2.rom") && has_dir("MSX2")) return "MSX2";
            return "MSX2 - C-BIOS";
        case STORM_PLATFORM_MSX:
        default:
            if (has_shared_rom("msx.rom") && has_dir("MSX")) return "MSX";
            return "MSX - C-BIOS";
    }
}

static void sanitize_user_options(StormWindosContext* ctx) {
    if (ctx->platform == STORM_PLATFORM_IBM_PCJR) {
        ctx->core_options.erase("dosbox_pure_sblaster_type");
        ctx->core_options.erase("dosbox_pure_gus");
    }
    if (ctx->platform == STORM_PLATFORM_MSX_TURBO_R || ctx->platform == STORM_PLATFORM_SPECTRAVIDEO_SV318) {
        ctx->core_options.erase("bluemsx_msxtype");
    }
    auto it = ctx->core_options.find("bluemsx_msxtype");
    if (it != ctx->core_options.end()) {
        std::string low = to_lower_ascii(it->second);
        if (low.find("coleco") != std::string::npos ||
            low.rfind("col ", 0) == 0 ||
            low.rfind("sega", 0) == 0 ||
            low == "auto") {
            ctx->core_options.erase(it);
        }
    }
}

static void configure_backend_options(StormWindosContext* ctx) {
    ctx->active_options.clear();
    sanitize_user_options(ctx);
    int32_t cmode = storm_compiler_get_effective_mode();

    if (ctx->backend == STORM_CORE_BLUEMSX) {
        std::string mname = select_msx_machine(ctx->system_dir, ctx->platform, ctx->loaded_path);
        ctx->machine_name = mname;
        ctx->active_options["bluemsx_msxtype"] = mname;
        ctx->active_options["bluemsx_vdp_synctype"] = "Auto";
        ctx->active_options["bluemsx_ym2413_enable"] = "enabled";
        ctx->active_options["bluemsx_nospritelimits"] = "ON";
        ctx->active_options["bluemsx_sound_mode"] = "Auto";
        ctx->active_options["bluemsx_overscan"] = "disabled";
        ctx->active_options["bluemsx_rtc_source"] = "Host Clock";
        ctx->active_options["bluemsx_auto_rewind_cas"] = "ON";
        ctx->active_options["bluemsx_cartmapper"] = "Auto";
        return;
    }

    if (ctx->backend == STORM_CORE_PC86) {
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
    ctx->active_options["dosbox_pure_conf"] = "inside";

    switch (ctx->platform) {
        case STORM_PLATFORM_WINDOWS_9X:
            ctx->machine_name = "Pentium MMX + S3 Trio64 SVGA + 3dfx Voodoo";
            ctx->active_options["dosbox_pure_machine"] = "svga";
            ctx->active_options["dosbox_pure_svga"] = "svga_s3";
            ctx->active_options["dosbox_pure_svgamem"] = "4";
            ctx->active_options["dosbox_pure_voodoo"] = "12mb";
            ctx->active_options["dosbox_pure_gus"] = "false";
            ctx->active_options["dosbox_pure_memory_size"] = "64";
            ctx->active_options["dosbox_pure_cpu_type"] = "pentium_mmx";
            ctx->active_options["dosbox_pure_cycles"] = "max";
            ctx->active_options["dosbox_pure_cycles_scale"] = "1.0";
            ctx->active_options["dosbox_pure_menu_time"] = "0";
            break;
        case STORM_PLATFORM_WINDOWS_3X:
            ctx->machine_name = "Pentium + S3 Trio64 SVGA (Win 3x)";
            ctx->active_options["dosbox_pure_machine"] = "svga";
            ctx->active_options["dosbox_pure_svga"] = "svga_s3";
            ctx->active_options["dosbox_pure_svgamem"] = "4";
            ctx->active_options["dosbox_pure_voodoo"] = "off";
            ctx->active_options["dosbox_pure_gus"] = "false";
            ctx->active_options["dosbox_pure_memory_size"] = "64";
            ctx->active_options["dosbox_pure_cpu_type"] = "pentium";
            ctx->active_options["dosbox_pure_cycles"] = "max";
            ctx->active_options["dosbox_pure_cycles_scale"] = (cmode >= STORM_COMPILER_ULTRA) ? "1.2" : "1.0";
            ctx->active_options["dosbox_pure_menu_time"] = "0";
            break;
        case STORM_PLATFORM_IBM_PCJR:
            ctx->machine_name = "IBM PCjr (8088 + Tandy 3-Voice + PCjr Video)";
            ctx->active_options["dosbox_pure_cpu_core"] = "normal";
            ctx->active_options["dosbox_pure_machine"] = "pcjr";
            ctx->active_options["dosbox_pure_tandysound"] = "on";
            ctx->active_options["dosbox_pure_sblaster_type"] = "none";
            ctx->active_options["dosbox_pure_gus"] = "false";
            ctx->active_options["dosbox_pure_voodoo"] = "off";
            ctx->active_options["dosbox_pure_memory_size"] = "1";
            ctx->active_options["dosbox_pure_cpu_type"] = "auto";
            ctx->active_options["dosbox_pure_cycles"] = "auto";
            ctx->active_options["dosbox_pure_menu_time"] = "0";
            break;
        case STORM_PLATFORM_TANDY_VIS:
            ctx->machine_name = "Tandy Memorex VIS (Modular Windows 3.1)";
            ctx->active_options["dosbox_pure_machine"] = "svga";
            ctx->active_options["dosbox_pure_svga"] = "svga_s3";
            ctx->active_options["dosbox_pure_svgamem"] = "4";
            ctx->active_options["dosbox_pure_voodoo"] = "off";
            ctx->active_options["dosbox_pure_gus"] = "false";
            ctx->active_options["dosbox_pure_memory_size"] = "32";
            ctx->active_options["dosbox_pure_cpu_type"] = "pentium";
            ctx->active_options["dosbox_pure_cycles"] = "max";
            ctx->active_options["dosbox_pure_cycles_scale"] = "1.0";
            ctx->active_options["dosbox_pure_menu_time"] = "0";
            break;
        default:
            ctx->machine_name = "MS-DOS PC (SVGA + SB16 + GUS + 3dfx)";
            ctx->active_options["dosbox_pure_machine"] = "svga";
            ctx->active_options["dosbox_pure_svga"] = "svga_s3";
            ctx->active_options["dosbox_pure_voodoo"] = "4mb";
            ctx->active_options["dosbox_pure_memory_size"] = "16";
            ctx->active_options["dosbox_pure_cpu_type"] = "auto";
            ctx->active_options["dosbox_pure_cycles"] = (cmode >= STORM_COMPILER_PERFORMANCE) ? "max" : "auto";
            ctx->active_options["dosbox_pure_cycles_scale"] = (cmode >= STORM_COMPILER_ULTRA) ? "1.2" : (cmode >= STORM_COMPILER_PERFORMANCE ? "1.05" : "1.0");
            break;
    }
}

static void apply_vr_postprocess(uint32_t* buf, int32_t w, int32_t h, int32_t vr_mode) {
    if (!buf || w <= 8 || h <= 4) return;
    if (vr_mode == 1) {
        /* Half-width Side-by-Side (SBS) Stereo with slight IPD convergence offset */
        std::vector<uint32_t> src(buf, buf + static_cast<size_t>(w) * h);
        const int32_t half_w = w / 2;
        const int32_t shift = std::max<int32_t>(2, w / 96);
        for (int32_t y = 0; y < h; ++y) {
            const uint32_t* srow = &src[static_cast<size_t>(y) * w];
            uint32_t* drow = &buf[static_cast<size_t>(y) * w];
            for (int32_t x = 0; x < half_w; ++x) {
                int32_t sx_l = std::clamp<int32_t>((x * 2) - shift, 0, w - 1);
                int32_t sx_r = std::clamp<int32_t>((x * 2) + shift, 0, w - 1);
                drow[x] = srow[sx_l];
                drow[half_w + x] = srow[sx_r];
            }
        }
    } else if (vr_mode == 2) {
        /* Red-Cyan Stereo Anaglyph */
        std::vector<uint32_t> src(buf, buf + static_cast<size_t>(w) * h);
        const int32_t shift = std::max<int32_t>(2, w / 96);
        for (int32_t y = 0; y < h; ++y) {
            const uint32_t* srow = &src[static_cast<size_t>(y) * w];
            uint32_t* drow = &buf[static_cast<size_t>(y) * w];
            for (int32_t x = 0; x < w; ++x) {
                uint32_t px_l = srow[std::clamp<int32_t>(x - shift, 0, w - 1)];
                uint32_t px_r = srow[std::clamp<int32_t>(x + shift, 0, w - 1)];
                uint32_t r = px_l & 0xFFu;
                uint32_t g = (px_r >> 8) & 0xFFu;
                uint32_t b = (px_r >> 16) & 0xFFu;
                drow[x] = 0xFF000000u | (b << 16) | (g << 8) | r;
            }
        }
    }
}

static void unload_game_locked(StormWindosContext* ctx) {
    if (!ctx || !ctx->loaded) return;
    g_active_ctx.store(ctx, std::memory_order_release);
    if (ctx->backend == STORM_CORE_BLUEMSX) {
        storm_compiler_msx_invalidate_all();
        bmsx_retro_unload_game();
        bmsx_retro_deinit();
    } else if (ctx->backend == STORM_CORE_PC86) {
        storm_compiler_x86_invalidate_all();
        storm_pc86_unload();
    } else if (ctx->backend == STORM_CORE_DOSBOX_PURE) {
        storm_compiler_x86_invalidate_all();
        dbp_retro_unload_game();
        dbp_retro_deinit();
    }
    ctx->loaded = false;
    ctx->effective_save_dir.clear();
    ctx->dbp_keyboard_cb.callback = nullptr;
    ctx->has_disk_cb_ext = false;
    ctx->has_disk_cb = false;
    std::memset(ctx->key_state, 0, sizeof(ctx->key_state));
    {
        std::lock_guard<std::mutex> kl(ctx->key_mutex);
        ctx->pending_keys.clear();
        std::memset(ctx->key_phys_down, 0, sizeof(ctx->key_phys_down));
        std::memset(ctx->key_hold_frames, 0, sizeof(ctx->key_hold_frames));
        std::memset(ctx->key_last_unicode, 0, sizeof(ctx->key_last_unicode));
        std::memset(ctx->key_last_mods, 0, sizeof(ctx->key_last_mods));
    }
    g_mouse_absolute_mode.store(0, std::memory_order_relaxed);
}

extern "C" {

STORM_WINDOS_API const char* storm_windos_version(void) {
    return STORM_WINDOS_VERSION_STRING;
}

STORM_WINDOS_API StormWindosContext* storm_windos_create(void) {
    auto* ctx = new StormWindosContext();
    const size_t px_cap = static_cast<size_t>(MAX_FRAME_W) * static_cast<size_t>(MAX_FRAME_H);
    for (int i = 0; i < 3; ++i) {
        ctx->frame_slots[i].pixels.resize(px_cap, 0xFF000000u);
    }
    ctx->audio_ring.resize(AUDIO_RING_FRAMES * 2, 0);
    return ctx;
}

STORM_WINDOS_API void storm_windos_destroy(StormWindosContext* ctx) {
    if (!ctx) return;
    ctx->netplay.stop();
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

STORM_WINDOS_API void storm_windos_set_backend_override(StormWindosContext* ctx, int32_t backend) {
    if (!ctx) return;
    ctx->backend_override = backend;
}

STORM_WINDOS_API void storm_windos_set_os_disk_image(StormWindosContext* ctx, const char* path) {
    if (!ctx) return;
    ctx->os_disk_image = path ? path : "";
}

STORM_WINDOS_API void storm_windos_set_vr_mode(StormWindosContext* ctx, int32_t vr_mode) {
    if (!ctx) return;
    ctx->vr_mode.store(std::clamp<int32_t>(vr_mode, 0, 2), std::memory_order_release);
}

STORM_WINDOS_API void storm_windos_set_vr_head_tracking(StormWindosContext* ctx, float yaw, float pitch, float) {
    if (!ctx) return;
    if (!ctx->vr_has_prev) {
        ctx->vr_prev_yaw = yaw;
        ctx->vr_prev_pitch = pitch;
        ctx->vr_has_prev = true;
        return;
    }
    int32_t dx = static_cast<int32_t>((yaw - ctx->vr_prev_yaw) * 48.0f);
    int32_t dy = static_cast<int32_t>((pitch - ctx->vr_prev_pitch) * 48.0f);
    ctx->vr_prev_yaw = yaw;
    ctx->vr_prev_pitch = pitch;
    if (dx != 0 || dy != 0) {
        std::lock_guard<std::mutex> lock(ctx->mouse_mutex);
        ctx->mouse_dx += dx;
        ctx->mouse_dy += dy;
        if (ctx->backend == STORM_CORE_PC86) storm_pc86_queue_mouse(dx, dy, ctx->mouse_buttons);
    }
}

STORM_WINDOS_API void storm_windos_send_special_key(StormWindosContext* ctx, int32_t special_key_code) {
    if (!ctx || !ctx->loaded) return;
    if (ctx->backend == STORM_CORE_PC86) {
        storm_pc86_send_special_key(special_key_code);
        return;
    }
    if (special_key_code == 1) {
        storm_windos_send_key_event(ctx, RETROK_LCTRL, 1, 0, 0);
        storm_windos_send_key_event(ctx, RETROK_LALT, 1, 0, 0);
        storm_windos_send_key_event(ctx, RETROK_DELETE, 1, 0, 0);
        storm_windos_send_key_event(ctx, RETROK_DELETE, 0, 0, 0);
        storm_windos_send_key_event(ctx, RETROK_LALT, 0, 0, 0);
        storm_windos_send_key_event(ctx, RETROK_LCTRL, 0, 0, 0);
    } else if (special_key_code == 2) {
        storm_windos_send_key_event(ctx, RETROK_LALT, 1, 0, 0);
        storm_windos_send_key_event(ctx, RETROK_TAB, 1, 0, 0);
        storm_windos_send_key_event(ctx, RETROK_TAB, 0, 0, 0);
        storm_windos_send_key_event(ctx, RETROK_LALT, 0, 0, 0);
    } else if (special_key_code == 3) {
        storm_windos_send_key_event(ctx, RETROK_LSUPER, 1, 0, 0);
        storm_windos_send_key_event(ctx, RETROK_LSUPER, 0, 0, 0);
    }
}

STORM_WINDOS_API int32_t storm_windos_get_disk_count(const StormWindosContext* ctx) {
    if (!ctx || !ctx->loaded) return 0;
    if (ctx->has_disk_cb_ext && ctx->disk_cb_ext.get_num_images) return static_cast<int32_t>(ctx->disk_cb_ext.get_num_images());
    if (ctx->has_disk_cb && ctx->disk_cb.get_num_images) return static_cast<int32_t>(ctx->disk_cb.get_num_images());
    return 0;
}

STORM_WINDOS_API int32_t storm_windos_swap_disk(StormWindosContext* ctx, int32_t index) {
    if (!ctx || !ctx->loaded || index < 0) return 0;
    std::lock_guard<std::mutex> lock(ctx->api_mutex);
    g_active_ctx.store(ctx, std::memory_order_release);
    if (ctx->has_disk_cb_ext && ctx->disk_cb_ext.set_eject_state && ctx->disk_cb_ext.set_image_index) {
        ctx->disk_cb_ext.set_eject_state(true);
        bool ok = ctx->disk_cb_ext.set_image_index(static_cast<unsigned>(index));
        ctx->disk_cb_ext.set_eject_state(false);
        return ok ? 1 : 0;
    }
    if (ctx->has_disk_cb && ctx->disk_cb.set_eject_state && ctx->disk_cb.set_image_index) {
        ctx->disk_cb.set_eject_state(true);
        bool ok = ctx->disk_cb.set_image_index(static_cast<unsigned>(index));
        ctx->disk_cb.set_eject_state(false);
        return ok ? 1 : 0;
    }
    return 0;
}

STORM_WINDOS_API void storm_windos_set_core_option(StormWindosContext* ctx, const char* key, const char* value) {
    if (!ctx || !key) return;
    if (value) ctx->core_options[key] = value;
    else ctx->core_options.erase(key);
    ctx->options_dirty.store(true, std::memory_order_release);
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

    /* Explicit exclusions: ColecoVision, Sega SG-1000/SC-3000/SF-7000, unbundled NT/2000/XP/OS-2 & Windows 7-11 */
    if (is_rejected_system_file(low)) return STORM_PLATFORM_NONE;
    if (contains_any(low, {
            "windows nt", "winnt", "nt4", "nt 4", "nt35", "nt 3.5",
            "windows 2000", "win2000", "win2k", "w2k",
            "windows xp", "winxp", "wxp",
            "os-2", "os/2", "ibm os2", "os2 warp", "warp 4", "warp4",
            "windows 7", "windows 8", "windows 10", "windows 11", "win10", "win11"
        })) {
        return STORM_PLATFORM_NONE;
    }

    /* Unwrap outer compression/archive suffix so e.g. Game.mx2.7z or Disk.vhd.xz keeps inner extension detection */
    std::string inner_low = low;
    for (const char* csuf : {".tar.gz", ".tar.bz2", ".tar.xz", ".tgz", ".tbz2", ".txz", ".7z", ".rar", ".tar", ".gz", ".bz2", ".xz"}) {
        if (ends_with(inner_low, csuf)) {
            inner_low.resize(inner_low.size() - std::strlen(csuf));
            break;
        }
    }

    /* eXo collections */
    if (contains_any(low, {"exowin9x", "exo_win9x", "!win9x"})) return STORM_PLATFORM_WINDOWS_9X;
    if (contains_any(low, {"exowin3x", "exo_win3x", "!win3x"})) return STORM_PLATFORM_WINDOWS_3X;
    if (contains_any(low, {"exodos", "!dos"})) return STORM_PLATFORM_MS_DOS;

    /* Specialized x86 systems */
    if (contains_any(low, {"pcjr", "pc-jr", "pc jr", ".jrc"})) return STORM_PLATFORM_IBM_PCJR;
    if (contains_any(low, {"memorex vis", "tandy vis", "modular windows", "[vis]"})) return STORM_PLATFORM_TANDY_VIS;

    /* MSX branch (Zemmix folded into MSX2; SV-328 merged into SV-318/328) */
    if (contains_any(low, {"zemmix", "daewoo", "cpc-50", "cpc-300", "cpc-400", "dpc-100", "dpc-200"})) return STORM_PLATFORM_MSX2;
    if (contains_any(low, {"svi-318", "svi 318", "sv-318", "sv318", "svi-328", "svi 328", "sv-328", "sv328", "spectravideo", "spectra video", "spectra-video"}) ||
        ends_with(inner_low, ".ri") || ends_with(inner_low, ".svi")) {
        return STORM_PLATFORM_SPECTRAVIDEO_SV318;
    }
    if (contains_any(low, {"turbo r", "turbor", "turbo-r", "turbo_r", "msxtr", "msx-tr", "a1gt", "a1st"})) {
        return STORM_PLATFORM_MSX_TURBO_R;
    }
    if (low.find("msx2+") != std::string::npos || low.find("msx 2+") != std::string::npos) return STORM_PLATFORM_MSX2_PLUS;
    if (low.find("msx2") != std::string::npos || low.find("msx 2") != std::string::npos || ends_with(inner_low, ".mx2")) return STORM_PLATFORM_MSX2;
    if (low.find("windows 9") != std::string::npos || low.find("win95") != std::string::npos || low.find("win98") != std::string::npos || low.find("win9x") != std::string::npos) return STORM_PLATFORM_WINDOWS_9X;
    if (low.find("windows 3") != std::string::npos || low.find("win31") != std::string::npos || low.find("win3x") != std::string::npos) return STORM_PLATFORM_WINDOWS_3X;

    if (ends_with(inner_low, ".mx1") || ends_with(inner_low, ".cas") || ends_with(inner_low, ".rom") ||
        ends_with(inner_low, ".dsk") || ends_with(inner_low, ".tsx") || ends_with(inner_low, ".m3u")) {
        return STORM_PLATFORM_MSX;
    }

    if (ends_with(low, ".zip") || ends_with(low, ".dosz")) {
        ZipInspectResult zr = inspect_zip_file(path);
        if (zr.has_rejected_rom) return STORM_PLATFORM_NONE;
        if (zr.has_win9x_sig) return STORM_PLATFORM_WINDOWS_9X;
        if (zr.has_win3x_sig) return STORM_PLATFORM_WINDOWS_3X;
        if (zr.has_msx_rom && zr.best_score < 0) return STORM_PLATFORM_MSX;
        return STORM_PLATFORM_MS_DOS;
    }

    if (ends_with(inner_low, ".exe") || ends_with(inner_low, ".com") ||
        ends_with(inner_low, ".bat") || ends_with(inner_low, ".conf") || ends_with(inner_low, ".exo")) {
        return STORM_PLATFORM_MS_DOS;
    }

    if (ends_with(inner_low, ".img") || ends_with(inner_low, ".ima") || ends_with(inner_low, ".flp") ||
        ends_with(inner_low, ".hdd") || ends_with(inner_low, ".vhd") || ends_with(inner_low, ".vhdx") ||
        ends_with(inner_low, ".vmdk") || ends_with(inner_low, ".vdi") ||
        ends_with(inner_low, ".iso") || ends_with(inner_low, ".cue") || ends_with(inner_low, ".chd")) {
        std::ifstream f(fs::u8path(path), std::ios::binary);
        if (f) {
            std::vector<char> buf(512 * 1024);
            f.read(buf.data(), static_cast<std::streamsize>(buf.size()));
            std::streamsize n = f.gcount();
            std::string view(buf.data(), static_cast<size_t>(n));
            if (view.find("WINNT") != std::string::npos || view.find("NTLDR") != std::string::npos ||
                view.find("WIN2000") != std::string::npos || view.find("W2K") != std::string::npos ||
                view.find("WINXP") != std::string::npos ||
                view.find("OS2BOOT") != std::string::npos || view.find("OS2LDR") != std::string::npos) {
                return STORM_PLATFORM_NONE;
            }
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

    std::string low = to_lower_ascii(path);
    if (is_rejected_system_file(low)) {
        return -2;
    }

    int32_t plat = platform_override;
    if (plat == STORM_PLATFORM_NONE) plat = storm_windos_detect_platform_file(path);
    if (plat == STORM_PLATFORM_NONE) plat = ctx->platform_hint;
    if (plat == STORM_PLATFORM_NONE) return -2;

    ctx->platform = plat;
    if (is_msx_family(plat)) {
        ctx->backend = STORM_CORE_BLUEMSX;
    } else if (ctx->backend_override == STORM_CORE_PC86 ||
               (ctx->backend_override == STORM_CORE_AUTO && is_pc86_default_platform(plat))) {
        ctx->backend = STORM_CORE_PC86;
    } else {
        ctx->backend = STORM_CORE_DOSBOX_PURE;
    }

    ctx->loaded_path = path;
    ctx->effective_launch_path = path;
    ctx->effective_save_dir = ctx->save_dir;
    if (ctx->backend == STORM_CORE_DOSBOX_PURE && !ctx->save_dir.empty() && std::string(path) != "__BIOS_POST__") {
        std::error_code ec;
        auto fsz = fs::file_size(fs::u8path(path), ec);
        std::string id_seed = std::string(platform_slug(plat)) + "|" + path + "|" + std::to_string(ec ? 0ull : static_cast<uint64_t>(fsz));
        uint64_t id_hash = fnv1a_64(id_seed);
        char hexbuf[20];
        std::snprintf(hexbuf, sizeof(hexbuf), "%016llx", static_cast<unsigned long long>(id_hash));
        std::string stem_slug = sanitize_slug(fs::u8path(path).stem().u8string());
        fs::path iso_dir = fs::u8path(ctx->save_dir) / "games" / (std::string(platform_slug(plat)) + "_" + stem_slug + "_" + std::string(hexbuf, 12));
        fs::create_directories(iso_dir, ec);
        if (!ec) {
            ctx->effective_save_dir = iso_dir.u8string();
        }
    }
    ctx->vr_mode.store(0, std::memory_order_release);
    ctx->vr_has_prev = false;

    configure_backend_options(ctx);

    if (ctx->backend == STORM_CORE_DOSBOX_PURE) {
        std::string effective_os_disk = ctx->os_disk_image;
        bool game_is_hdd = ends_with(low, ".vhd") || ends_with(low, ".hdd") || ends_with(low, ".vhdx");
        if (!game_is_hdd && (ends_with(low, ".img") || ends_with(low, ".ima"))) {
            std::error_code sz_ec;
            auto img_sz = fs::file_size(fs::u8path(path), sz_ec);
            if (!sz_ec && img_sz > 3ull * 1024ull * 1024ull) {
                game_is_hdd = true;
            }
        }
        if (effective_os_disk.empty() && !game_is_hdd && !ctx->system_dir.empty() &&
            (plat == STORM_PLATFORM_WINDOWS_9X || plat == STORM_PLATFORM_TANDY_VIS)) {
            std::error_code os_ec;
            fs::path sys_p = fs::u8path(ctx->system_dir);
            if (fs::is_directory(sys_p, os_ec)) {
                for (const auto& ent : fs::directory_iterator(sys_p, os_ec)) {
                    if (!ent.is_regular_file(os_ec)) continue;
                    std::string fn_low = to_lower_ascii(ent.path().filename().u8string());
                    if (!(ends_with(fn_low, ".img") || ends_with(fn_low, ".vhd") || ends_with(fn_low, ".ima"))) continue;
                    if (plat == STORM_PLATFORM_WINDOWS_9X && contains_any(fn_low, {"win98", "win95", "win9x", "w98", "w95"})) {
                        effective_os_disk = ent.path().u8string();
                        break;
                    }
                    if (plat == STORM_PLATFORM_TANDY_VIS && contains_any(fn_low, {"vis", "modwin", "modular"})) {
                        effective_os_disk = ent.path().u8string();
                        break;
                    }
                }
            }
        }
        if (!effective_os_disk.empty()) {
            ctx->active_options["storm_os_disk"] = effective_os_disk;
        }
        if (plat == STORM_PLATFORM_TANDY_VIS) {
            ctx->active_options["storm_vis_auto"] = "true";
        }
        if (ends_with(low, ".zip") && low.find('#') == std::string::npos) {
            ZipInspectResult zr = inspect_zip_file(path);
            if (zr.has_rejected_rom) return -2;
            if (!zr.solo_root_dir.empty()) {
                ctx->active_options["storm_enter_solo_root"] = "true";
            }
            if (!zr.cd_subdir.empty()) {
                ctx->active_options["storm_cd_subdir"] = zr.cd_subdir;
            }
            if (!zr.has_dosbox_bat && !zr.best_launch_entry.empty() && zr.best_score >= 300) {
                std::string chosen_target = zr.best_launch_entry;
                std::string chosen_low = to_lower_ascii(chosen_target);
                // Bypass eXoDOS wrapper run.bat (which uses unsupported CONFIG -set / choice menus) on IBM PCjr or .exo archives
                if ((plat == STORM_PLATFORM_IBM_PCJR || zr.has_exo_marker) &&
                    (chosen_low == "run.bat" || ends_with(chosen_low, "/run.bat") || ends_with(chosen_low, "\\run.bat")) &&
                    !zr.best_direct_exec.empty() && zr.best_direct_score >= 300) {
                    chosen_target = zr.best_direct_exec;
                }
                ctx->active_options["storm_autoboot_target"] = chosen_target;
            }
        } else if (ends_with(low, ".vhd") || ends_with(low, ".hdd")) {
            ctx->active_options["storm_boot_drive"] = "AUTO_HDD";
        } else if (ends_with(low, ".jrc")) {
            ctx->active_options["storm_boot_drive"] = "A";
        } else if (ends_with(low, ".img") || ends_with(low, ".ima") || ends_with(low, ".flp")) {
            std::error_code sz_ec;
            auto img_sz = fs::file_size(fs::u8path(path), sz_ec);
            if (!sz_ec && img_sz > 3ull * 1024ull * 1024ull) {
                ctx->active_options["storm_boot_drive"] = "AUTO_HDD";
            } else {
                std::ifstream bf(fs::u8path(path), std::ios::binary);
                uint8_t sec[512] = {};
                if (bf && bf.read(reinterpret_cast<char*>(sec), 512) && sec[510] == 0x55 && sec[511] == 0xAA) {
                    ctx->active_options["storm_boot_drive"] = "A";
                }
            }
        }
    }

    const char* compiler_label =
        (ctx->backend == STORM_CORE_BLUEMSX) ? "STORM COMPILER (Z80/R800 8K 2-Way)" :
        (ctx->backend == STORM_CORE_PC86)    ? "STORM COMPILER (PC86 Adaptive Trace)" :
                                               "STORM COMPILER (x86 Dynrec 16K 2-Way)";
    storm_compiler_reset_stats(compiler_label);
    ctx->audio_read_pos.store(0, std::memory_order_release);
    ctx->audio_write_pos.store(0, std::memory_order_release);
    ctx->has_new_ready.store(false, std::memory_order_release);
    ctx->frame_seq.store(0, std::memory_order_release);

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
            const unsigned port0_dev = (ctx->platform == STORM_PLATFORM_SPECTRAVIDEO_SV318)
                ? RETRO_DEVICE_SUBCLASS(RETRO_DEVICE_JOYPAD, 1) : RETRO_DEVICE_JOYPAD;
            bmsx_retro_set_controller_port_device(0, port0_dev);
            bmsx_retro_set_controller_port_device(1, RETRO_DEVICE_JOYPAD);
        } else {
            bmsx_retro_deinit();
        }
    } else if (ctx->backend == STORM_CORE_PC86) {
        StormPc86Config pcfg{};
        pcfg.platform = plat;
        pcfg.media_path = path;
        pcfg.os_disk_path = ctx->os_disk_image.c_str();
        std::string bdir = resolve_pc86_bios_dir(ctx->system_dir);
        pcfg.bios_dir = bdir.c_str();
        pcfg.save_dir = ctx->save_dir.c_str();
        pcfg.compiler_mode = storm_compiler_get_effective_mode();
        std::string mname;
        ok = storm_pc86_load(pcfg, mname);
        if (ok) {
            ctx->machine_name = mname;
            av_info.geometry.base_width = 720;
            av_info.geometry.base_height = 400;
            av_info.geometry.aspect_ratio = 4.0f / 3.0f;
            av_info.timing.fps = 60.0;
            av_info.timing.sample_rate = 44100.0;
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
    std::string stem = (std::string(path) == "__BIOS_POST__") ? "STORM CORE BIOS POST" : fs::u8path(path).stem().u8string();
    std::snprintf(ctx->rom_info.title, sizeof(ctx->rom_info.title), "%s", stem.c_str());
    std::snprintf(ctx->rom_info.launch_target, sizeof(ctx->rom_info.launch_target), "%s", ctx->effective_launch_path.c_str());
    std::snprintf(ctx->rom_info.active_core, sizeof(ctx->rom_info.active_core), "STORM CORE");
    if (ctx->machine_name.rfind("STORM CORE", 0) != 0) {
        ctx->machine_name = "STORM CORE (" + ctx->machine_name + ")";
    }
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
    } else if (ctx->backend == STORM_CORE_PC86) {
        storm_pc86_reset();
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

    auto& batch = ctx->pending_keys_scratch;
    batch.clear();
    {
        std::lock_guard<std::mutex> kl(ctx->key_mutex);
        batch.swap(ctx->pending_keys);
    }
    auto apply_key_emu = [&](uint32_t rk, bool down, uint32_t uni, uint16_t mods) {
        ctx->key_state[rk] = down ? 1 : 0;
        if (ctx->backend == STORM_CORE_PC86) {
            storm_pc86_queue_key(rk, down);
        } else if (ctx->dbp_keyboard_cb.callback) {
            ctx->dbp_keyboard_cb.callback(down, rk, uni, mods);
        }
    };
    for (const auto& ev : batch) {
        if (ev.retro_key >= RETROK_LAST) continue;
        if (ev.pressed) {
            ctx->key_phys_down[ev.retro_key] = true;
            ctx->key_hold_frames[ev.retro_key] = 3;
            ctx->key_last_unicode[ev.retro_key] = ev.unicode_char;
            ctx->key_last_mods[ev.retro_key] = ev.modifiers;
            apply_key_emu(ev.retro_key, true, ev.unicode_char, ev.modifiers);
        } else {
            ctx->key_phys_down[ev.retro_key] = false;
            if (ctx->key_hold_frames[ev.retro_key] <= 0) {
                apply_key_emu(ev.retro_key, false, ev.unicode_char, ev.modifiers);
            }
        }
    }
    if (ctx->backend == STORM_CORE_BLUEMSX) {
        bmsx_retro_run();
    } else if (ctx->backend == STORM_CORE_PC86) {
        storm_pc86_run_frame();
        int32_t pw = 0, ph = 0;
        double pfps = 60.0;
        float pasp = 4.0f / 3.0f;
        int bi = ctx->back_idx.load(std::memory_order_relaxed);
        auto& slot = ctx->frame_slots[bi];
        if (storm_pc86_copy_frame_rgba(slot.pixels.data(), static_cast<int32_t>(slot.pixels.size()), &pw, &ph, &pfps, &pasp)) {
            slot.w = pw;
            slot.h = ph;
            int prev_ready = ctx->ready_idx.exchange(bi, std::memory_order_acq_rel);
            ctx->back_idx.store(prev_ready, std::memory_order_release);
            ctx->has_new_ready.store(true, std::memory_order_release);
            ctx->frame_seq.fetch_add(1, std::memory_order_release);
            ctx->frame_w = pw;
            ctx->frame_h = ph;
            ctx->fps = pfps;
            ctx->aspect_ratio = pasp;
        }
        int16_t tmp_aud[2048 * 2];
        int32_t afr = storm_pc86_drain_audio(tmp_aud, 2048);
        if (afr > 0) storm_audio_batch_cb(tmp_aud, static_cast<size_t>(afr));
    } else {
        dbp_retro_run();
    }

    for (uint32_t rk = 0; rk < RETROK_LAST; ++rk) {
        if (ctx->key_hold_frames[rk] > 0) {
            --ctx->key_hold_frames[rk];
            if (ctx->key_hold_frames[rk] == 0 && !ctx->key_phys_down[rk]) {
                apply_key_emu(rk, false, ctx->key_last_unicode[rk], ctx->key_last_mods[rk]);
            }
        }
    }
}


// RewindRingBuffer SIMD diff/XOR delta kernel (E314)
#if defined(__ARM_NEON) || defined(__aarch64__) || defined(_M_ARM64)
#include <arm_neon.h>
#elif defined(__x86_64__) || defined(_M_X64) || defined(__SSE2__)
#include <emmintrin.h>
#endif
static inline bool windos_rewind_diff_segment_64(const uint8_t* a, const uint8_t* b, bool use_simd) {
    if (use_simd) {
#if defined(__ARM_NEON) || defined(__aarch64__) || defined(_M_ARM64)
        uint8x16_t d0 = veorq_u8(vld1q_u8(a + 0),  vld1q_u8(b + 0));
        uint8x16_t d1 = veorq_u8(vld1q_u8(a + 16), vld1q_u8(b + 16));
        uint8x16_t d2 = veorq_u8(vld1q_u8(a + 32), vld1q_u8(b + 32));
        uint8x16_t d3 = veorq_u8(vld1q_u8(a + 48), vld1q_u8(b + 48));
        uint64x2_t q = vreinterpretq_u64_u8(vorrq_u8(vorrq_u8(d0, d1), vorrq_u8(d2, d3)));
        return (vgetq_lane_u64(q, 0) | vgetq_lane_u64(q, 1)) != 0u;
#elif defined(__x86_64__) || defined(_M_X64) || defined(__SSE2__)
        __m128i d0 = _mm_xor_si128(_mm_loadu_si128(reinterpret_cast<const __m128i*>(a + 0)),  _mm_loadu_si128(reinterpret_cast<const __m128i*>(b + 0)));
        __m128i d1 = _mm_xor_si128(_mm_loadu_si128(reinterpret_cast<const __m128i*>(a + 16)), _mm_loadu_si128(reinterpret_cast<const __m128i*>(b + 16)));
        __m128i d2 = _mm_xor_si128(_mm_loadu_si128(reinterpret_cast<const __m128i*>(a + 32)), _mm_loadu_si128(reinterpret_cast<const __m128i*>(b + 32)));
        __m128i d3 = _mm_xor_si128(_mm_loadu_si128(reinterpret_cast<const __m128i*>(a + 48)), _mm_loadu_si128(reinterpret_cast<const __m128i*>(b + 48)));
        __m128i acc = _mm_or_si128(_mm_or_si128(d0, d1), _mm_or_si128(d2, d3));
        return _mm_movemask_epi8(_mm_cmpeq_epi8(acc, _mm_setzero_si128())) != 0xFFFF;
#endif
    }
    return std::memcmp(a, b, 64) != 0;
}
struct StormWindosRewindRingBuffer {
    static bool diff_segment_64(const uint8_t* a, const uint8_t* b, bool use_simd) {
        return windos_rewind_diff_segment_64(a, b, use_simd);
    }
};

STORM_WINDOS_API uint64_t storm_windos_get_frame_seq(const StormWindosContext* ctx) {
    return ctx ? ctx->frame_seq.load(std::memory_order_acquire) : 0ull;
}

STORM_WINDOS_API void storm_windos_get_video_info(const StormWindosContext* ctx, StormWindosVideoInfo* out_info) {
    if (!ctx || !out_info) return;
    out_info->width = ctx->frame_w;
    out_info->height = ctx->frame_h;
    out_info->fps = ctx->fps;
    out_info->aspect_ratio = ctx->aspect_ratio;
}

STORM_WINDOS_API int32_t storm_windos_copy_frame(const StormWindosContext* cctx, uint32_t* dst, int32_t max_pixels, int32_t pixel_format, int32_t* out_w, int32_t* out_h) {
    if (!cctx || !dst || max_pixels <= 0) return 0;
    auto* ctx = const_cast<StormWindosContext*>(cctx);
    if (ctx->has_new_ready.exchange(false, std::memory_order_acq_rel)) {
        int fi = ctx->front_idx.load(std::memory_order_relaxed);
        int new_front = ctx->ready_idx.exchange(fi, std::memory_order_acq_rel);
        ctx->front_idx.store(new_front, std::memory_order_release);
    }
    const auto& slot = ctx->frame_slots[ctx->front_idx.load(std::memory_order_acquire)];
    int32_t w = slot.w;
    int32_t h = slot.h;
    int32_t count = w * h;
    if (count <= 0 || count > max_pixels || static_cast<size_t>(count) > slot.pixels.size()) return 0;
    if (out_w) *out_w = w;
    if (out_h) *out_h = h;

    int32_t vr = ctx->vr_mode.load(std::memory_order_acquire);
    if (vr != 0) {
        std::memcpy(dst, slot.pixels.data(), static_cast<size_t>(count) * sizeof(uint32_t));
        apply_vr_postprocess(dst, w, h, vr);
        if (pixel_format == STORM_PIXEL_FORMAT_BGRA8888) {
            storm_compiler_copy_swizzle_bgra(dst, dst, count);
        }
    } else if (pixel_format == STORM_PIXEL_FORMAT_BGRA8888) {
        storm_compiler_copy_swizzle_bgra(slot.pixels.data(), dst, count);
    } else {
        std::memcpy(dst, slot.pixels.data(), static_cast<size_t>(count) * sizeof(uint32_t));
    }
    return count;
}

STORM_WINDOS_API void storm_windos_set_upscale(StormWindosContext* ctx, int32_t scale_1_to_4, int32_t upscale_mode) {
    if (!ctx) return;
    ctx->upscale_scale = std::clamp(scale_1_to_4, 1, 4);
    ctx->upscale_mode = std::clamp(upscale_mode, 0, 5);
    ctx->frame_seq.fetch_add(1, std::memory_order_release);
    storm::pp_bump_frame_seq();
}

STORM_WINDOS_API int32_t storm_windos_copy_upscaled_frame(const StormWindosContext* cctx, uint32_t* dst, int32_t max_pixels, int32_t pixel_format, int32_t* out_w, int32_t* out_h) {
    if (!cctx || !dst || max_pixels <= 0) return 0;
    int32_t req_scale = std::clamp(cctx->upscale_scale, 1, 4);
    if (req_scale <= 1) {
        return storm_windos_copy_frame(cctx, dst, max_pixels, pixel_format, out_w, out_h);
    }
    auto* ctx = const_cast<StormWindosContext*>(cctx);
    if (ctx->has_new_ready.exchange(false, std::memory_order_acq_rel)) {
        int fi = ctx->front_idx.load(std::memory_order_relaxed);
        int new_front = ctx->ready_idx.exchange(fi, std::memory_order_acq_rel);
        ctx->front_idx.store(new_front, std::memory_order_release);
    }
    const auto& slot = ctx->frame_slots[ctx->front_idx.load(std::memory_order_acquire)];
    int32_t sw = slot.w;
    int32_t sh = slot.h;
    int32_t scount = sw * sh;
    if (sw <= 0 || sh <= 0 || scount <= 0 || static_cast<size_t>(scount) > slot.pixels.size()) return 0;

    int32_t eff_scale = req_scale;
    while (eff_scale > 1 && ((sw * eff_scale) * (sh * eff_scale) > max_pixels || (sw * eff_scale) > 2560 || (sh * eff_scale) > 1600)) {
        eff_scale--;
    }
    if (eff_scale <= 1) {
        if (scount > max_pixels) return 0;
        if (out_w) *out_w = sw;
        if (out_h) *out_h = sh;
        if (pixel_format == STORM_PIXEL_FORMAT_BGRA8888) {
            storm_compiler_copy_swizzle_bgra(slot.pixels.data(), dst, scount);
        } else {
            std::memcpy(dst, slot.pixels.data(), static_cast<size_t>(scount) * sizeof(uint32_t));
        }
        return scount;
    }

    static thread_local std::vector<uint32_t> tmp_src;
    const uint32_t* src_ptr = slot.pixels.data();
    int32_t vr = ctx->vr_mode.load(std::memory_order_acquire);
    if (vr != 0) {
        tmp_src.resize(static_cast<size_t>(scount));
        std::memcpy(tmp_src.data(), src_ptr, static_cast<size_t>(scount) * sizeof(uint32_t));
        apply_vr_postprocess(tmp_src.data(), sw, sh, vr);
        src_ptr = tmp_src.data();
    }

    int32_t dw = sw * eff_scale;
    int32_t dh = sh * eff_scale;
    if (out_w) *out_w = dw;
    if (out_h) *out_h = dh;

    storm_compiler_upscale_nearest(src_ptr, sw, sh, eff_scale, dst, dw,
                                   pixel_format == STORM_PIXEL_FORMAT_BGRA8888 ? 1 : 0);
    return dw * dh;
}

STORM_WINDOS_API void storm_windos_set_fast_forward(StormWindosContext* ctx, float mult) {
    if (!ctx) return;
    const float clamped = (mult <= 0.0f || !(mult == mult)) ? 16.0f : std::clamp(mult, 0.25f, 16.0f);
    ctx->fast_forward_mult.store(clamped, std::memory_order_release);
}

STORM_WINDOS_API void storm_windos_get_audio_info(const StormWindosContext* ctx, StormWindosAudioInfo* out_info) {
    if (!ctx || !out_info) return;
    out_info->sample_rate = ctx->sample_rate;
    out_info->channels = 2;
}

STORM_WINDOS_API int32_t storm_windos_read_audio(StormWindosContext* ctx, int16_t* dst_stereo, int32_t max_frames) {
    if (!ctx || !dst_stereo || max_frames <= 0 || ctx->audio_ring.size() < AUDIO_RING_FRAMES * 2) return 0;
    size_t r = ctx->audio_read_pos.load(std::memory_order_relaxed);
    size_t w = ctx->audio_write_pos.load(std::memory_order_acquire);
    size_t count = (w - r) & AUDIO_RING_MASK;
    size_t to_read = std::min<size_t>(count, static_cast<size_t>(max_frames));
    if (to_read == 0) return 0;
    size_t first = std::min<size_t>(to_read, AUDIO_RING_FRAMES - r);
    std::memcpy(dst_stereo, &ctx->audio_ring[r * 2], first * 2 * sizeof(int16_t));
    if (to_read > first) {
        std::memcpy(dst_stereo + first * 2, &ctx->audio_ring[0], (to_read - first) * 2 * sizeof(int16_t));
    }
    ctx->audio_read_pos.store((r + to_read) & AUDIO_RING_MASK, std::memory_order_release);
    return static_cast<int32_t>(to_read);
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
    std::lock_guard<std::mutex> kl(ctx->key_mutex);
    ctx->pending_keys.push_back({retro_key, pressed != 0, unicode_char, modifiers});
}

STORM_WINDOS_API void storm_windos_send_mouse_event(StormWindosContext* ctx, int32_t dx, int32_t dy, int32_t abs_x, int32_t abs_y, int32_t is_absolute, uint32_t buttons_mask, int32_t wheel_delta) {
    if (!ctx) return;
    std::lock_guard<std::mutex> lock(ctx->mouse_mutex);
    g_mouse_absolute_mode.store(is_absolute ? 1 : 0, std::memory_order_relaxed);
    ctx->mouse_dx += dx;
    ctx->mouse_dy += dy;
    if (is_absolute) {
        ctx->mouse_abs_x = abs_x;
        ctx->mouse_abs_y = abs_y;
    }
    ctx->mouse_buttons = buttons_mask;
    ctx->mouse_wheel += wheel_delta;
    if (ctx->backend == STORM_CORE_PC86) {
        storm_pc86_queue_mouse(dx, dy, buttons_mask);
    }
}

STORM_WINDOS_API size_t storm_windos_get_state_size(StormWindosContext* ctx) {
    if (!ctx || !ctx->loaded || ctx->backend == STORM_CORE_PC86) return 0;
    std::lock_guard<std::mutex> lock(ctx->api_mutex);
    g_active_ctx.store(ctx, std::memory_order_release);
    return (ctx->backend == STORM_CORE_BLUEMSX) ? bmsx_retro_serialize_size() : dbp_retro_serialize_size();
}

STORM_WINDOS_API int32_t storm_windos_save_state(StormWindosContext* ctx, void* dst, size_t capacity) {
    if (!ctx || !ctx->loaded || !dst || capacity == 0 || ctx->backend == STORM_CORE_PC86) return 0;
    std::lock_guard<std::mutex> lock(ctx->api_mutex);
    g_active_ctx.store(ctx, std::memory_order_release);
    bool ok = (ctx->backend == STORM_CORE_BLUEMSX) ? bmsx_retro_serialize(dst, capacity) : dbp_retro_serialize(dst, capacity);
    return ok ? 1 : 0;
}

STORM_WINDOS_API int32_t storm_windos_load_state(StormWindosContext* ctx, const void* src, size_t size) {
    if (!ctx || !ctx->loaded || !src || size == 0 || ctx->backend == STORM_CORE_PC86) return 0;
    std::lock_guard<std::mutex> lock(ctx->api_mutex);
    g_active_ctx.store(ctx, std::memory_order_release);
    bool ok = (ctx->backend == STORM_CORE_BLUEMSX) ? bmsx_retro_unserialize(src, size) : dbp_retro_unserialize(src, size);
    return ok ? 1 : 0;
}

STORM_WINDOS_API size_t storm_windos_get_memory_size(StormWindosContext* ctx, int32_t region_id) {
    if (!ctx || !ctx->loaded || ctx->backend == STORM_CORE_PC86) return 0;
    return (ctx->backend == STORM_CORE_BLUEMSX) ? bmsx_retro_get_memory_size(static_cast<unsigned>(region_id)) : dbp_retro_get_memory_size(static_cast<unsigned>(region_id));
}

STORM_WINDOS_API void* storm_windos_get_memory_data(StormWindosContext* ctx, int32_t region_id) {
    if (!ctx || !ctx->loaded || ctx->backend == STORM_CORE_PC86) return nullptr;
    return (ctx->backend == STORM_CORE_BLUEMSX) ? bmsx_retro_get_memory_data(static_cast<unsigned>(region_id)) : dbp_retro_get_memory_data(static_cast<unsigned>(region_id));
}


/* ==================== Step B2 Netplay & SIMD C API ==================== */

STORM_WINDOS_API int storm_windos_netplay_start_local(StormWindosContext* ctx, const char* game_title) {
    if (!ctx) return -1;
    return ctx->netplay.start_local_loopback("STORM WINDOS", game_title ? game_title : "") ? 0 : -1;
}

STORM_WINDOS_API int storm_windos_netplay_start_lan_host(StormWindosContext* ctx, const char* game_title, const char* room_name, uint16_t tcp_port) {
    if (!ctx) return -1;
    const uint16_t port = (tcp_port == 0) ? 54325 : tcp_port;
    return ctx->netplay.start_lan_host("STORM WINDOS", game_title ? game_title : "", room_name ? room_name : "", port) ? 0 : -1;
}

STORM_WINDOS_API int storm_windos_netplay_start_lan_client(StormWindosContext* ctx, const char* host_ip, uint16_t tcp_port) {
    if (!ctx) return -1;
    const uint16_t port = (tcp_port == 0) ? 54325 : tcp_port;
    return ctx->netplay.start_lan_client(host_ip ? host_ip : "127.0.0.1", port) ? 0 : -1;
}

STORM_WINDOS_API int storm_windos_netplay_start_internet(StormWindosContext* ctx, int mode, const char* room_code, int player_slot,
                                        const char* game_title, StormNetplayRelaySendCallback relay_cb, void* user_data) {
    if (!ctx) return -1;
    storm::StormNetplayTransport::RelaySendFn fn = nullptr;
    if (relay_cb) {
        fn = [relay_cb, user_data](const std::string& code, const storm::StormMpPacket& pkt) -> bool {
            const uint8_t* ptr = pkt.payload.empty() ? nullptr : pkt.payload.data();
            const uint16_t len = static_cast<uint16_t>(std::min<size_t>(pkt.payload.size(), 60000u));
            return relay_cb(code.c_str(), pkt.frame, pkt.channel, pkt.player_slot, pkt.flags, ptr, len, user_data) != 0;
        };
    }
    return ctx->netplay.start_internet_room(mode, room_code ? room_code : "", player_slot,
                                            "STORM WINDOS", game_title ? game_title : "", std::move(fn)) ? 0 : -1;
}

STORM_WINDOS_API int storm_windos_netplay_discover_lan(StormNetplayLanRoom* out_rooms, int max_rooms, int timeout_ms) {
    if (!out_rooms || max_rooms <= 0) return 0;
    auto rooms = storm::StormNetplayTransport::discover_lan_rooms(timeout_ms);
    const int n = static_cast<int>(std::min<size_t>(rooms.size(), static_cast<size_t>(max_rooms)));
    for (int i = 0; i < n; ++i) {
        std::memset(&out_rooms[i], 0, sizeof(StormNetplayLanRoom));
        std::snprintf(out_rooms[i].host_ip, sizeof(out_rooms[i].host_ip), "%s", rooms[i].host_ip.c_str());
        out_rooms[i].port = rooms[i].port;
        std::snprintf(out_rooms[i].room_name, sizeof(out_rooms[i].room_name), "%s", rooms[i].room_name.c_str());
        std::snprintf(out_rooms[i].emulator, sizeof(out_rooms[i].emulator), "%s", rooms[i].emulator.c_str());
        std::snprintf(out_rooms[i].game_title, sizeof(out_rooms[i].game_title), "%s", rooms[i].game_title.c_str());
        out_rooms[i].player_count = rooms[i].player_count;
    }
    return n;
}

STORM_WINDOS_API int storm_windos_netplay_push_relay_packet(StormWindosContext* ctx, uint32_t frame, uint16_t channel, uint8_t player_slot,
                                           uint8_t flags, const uint8_t* payload, uint16_t payload_len) {
    if (!ctx) return -1;
    storm::StormMpPacket pkt{};
    pkt.frame = frame;
    pkt.channel = channel;
    pkt.player_slot = player_slot;
    pkt.flags = flags;
    if (payload && payload_len > 0) {
        pkt.payload.assign(payload, payload + payload_len);
    }
    ctx->netplay.push_incoming_relay_packet(pkt);
    return 0;
}

STORM_WINDOS_API int storm_windos_netplay_get_status(const StormWindosContext* ctx, StormNetplayStatus* out_status) {
    if (!ctx || !out_status) return -1;
    storm::StormMpStatus st = ctx->netplay.get_status();
    std::memset(out_status, 0, sizeof(StormNetplayStatus));
    out_status->mode = st.mode;
    out_status->active = st.active ? 1 : 0;
    out_status->connected = st.connected ? 1 : 0;
    out_status->player_slot = st.player_slot;
    out_status->player_count = st.player_count;
    out_status->ping_ms = st.ping_ms;
    out_status->tx_packets = st.tx_packets;
    out_status->rx_packets = st.rx_packets;
    std::snprintf(out_status->room_code, sizeof(out_status->room_code), "%s", st.room_code.c_str());
    std::snprintf(out_status->status_text, sizeof(out_status->status_text), "%s", st.status_text.c_str());
    return 0;
}

STORM_WINDOS_API void storm_windos_netplay_stop(StormWindosContext* ctx) {
    if (!ctx) return;
    ctx->netplay.stop();
}

STORM_WINDOS_API int storm_windos_netplay_send_input(StormWindosContext* ctx, uint32_t frame, uint8_t player_slot, uint32_t pad_mask) {
    if (!ctx) return -1;
    return ctx->netplay.send_input_state(frame, player_slot, pad_mask) ? 0 : -1;
}

STORM_WINDOS_API int storm_windos_netplay_poll_input(StormWindosContext* ctx, uint32_t* out_frame, uint8_t* out_player_slot, uint32_t* out_pad_mask) {
    if (!ctx) return 0;
    uint32_t f = 0;
    uint8_t s = 0;
    uint32_t m = 0;
    if (!ctx->netplay.poll_remote_input(f, s, m)) return 0;
    if (out_frame) *out_frame = f;
    if (out_player_slot) *out_player_slot = s;
    if (out_pad_mask) *out_pad_mask = m;
    return 1;
}

STORM_WINDOS_API int storm_windos_netplay_set_relay_info(StormWindosContext* ctx, int player_count, int ping_ms) {
    if (!ctx) return -1;
    ctx->netplay.set_relay_player_count(player_count, ping_ms);
    return 0;
}

STORM_WINDOS_API const char* storm_windos_b2_detect_simd(int* out_hw_simd) {
    int32_t hw = 0;
    const char* name = storm_compiler_detect_simd_backend(&hw);
    if (out_hw_simd) *out_hw_simd = hw;
    return name;
}

STORM_WINDOS_API void storm_windos_b2_swizzle_rgba_to_bgra(const uint32_t* src, uint32_t* dst, int count, int use_simd) {
    if (use_simd) {
        storm_compiler_copy_swizzle_bgra(src, dst, count);
    } else {
        storm_compiler_copy_swizzle_bgra_scalar(src, dst, count);
    }
}

STORM_WINDOS_API void storm_windos_b2_upscale_nearest(const uint32_t* src, int sw, int sh, int scale, uint32_t* dst, int dst_stride_px, int use_simd) {
    if (use_simd) {
        storm_compiler_upscale_nearest(src, sw, sh, scale, dst, dst_stride_px, 0);
    } else {
        storm_compiler_upscale_nearest_scalar(src, sw, sh, scale, dst, dst_stride_px, 0);
    }
}

} // extern "C"
