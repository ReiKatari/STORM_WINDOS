#ifndef STORM_WINDOS_CORE_H
#define STORM_WINDOS_CORE_H

#include <stddef.h>
#include <stdint.h>
#include "storm_compiler.h"

#ifdef __cplusplus
extern "C" {
#endif

#if defined(_WIN32)
  #if defined(STORM_WINDOS_STATIC)
    #define STORM_WINDOS_API
  #elif defined(STORM_WINDOS_EXPORTS)
    #define STORM_WINDOS_API __declspec(dllexport)
  #else
    #define STORM_WINDOS_API __declspec(dllimport)
  #endif
#else
  #define STORM_WINDOS_API __attribute__((visibility("default")))
#endif

#define STORM_WINDOS_VERSION_STRING "1.5.0"

/* Target platforms (21 supported systems) */
enum {
    STORM_PLATFORM_NONE             = 0,
    STORM_PLATFORM_MS_DOS           = 1,
    STORM_PLATFORM_MSX              = 2,
    STORM_PLATFORM_MSX2             = 3,
    STORM_PLATFORM_MSX2_PLUS        = 4,
    STORM_PLATFORM_MSX_TURBO_R      = 5,
    STORM_PLATFORM_WINDOWS_3X       = 6,
    STORM_PLATFORM_WINDOWS_9X       = 7,
    STORM_PLATFORM_IBM_PC           = 8,
    STORM_PLATFORM_IBM_PCJR         = 9,
    STORM_PLATFORM_TANDY_VIS        = 10,
    STORM_PLATFORM_FORTE_VFX1       = 11,
    STORM_PLATFORM_ISKRA_1030       = 12,
    STORM_PLATFORM_POISK            = 13,
    STORM_PLATFORM_ELEKTRONIKA_MS1502 = 14,
    STORM_PLATFORM_WINDOWS_NT       = 15,
    STORM_PLATFORM_WINDOWS_2000     = 16,
    STORM_PLATFORM_WINDOWS_XP       = 17,
    STORM_PLATFORM_IBM_OS2          = 18,
    STORM_PLATFORM_DAEWOO_ZEMMIX    = 19,
    STORM_PLATFORM_SPECTRAVIDEO_SV318 = 20,
    STORM_PLATFORM_SPECTRAVIDEO_SV328 = 21,
};

/* Core backend selection */
enum {
    STORM_CORE_AUTO         = 0,
    STORM_CORE_DOSBOX_PURE  = 1,
    STORM_CORE_BLUEMSX      = 2,
    STORM_CORE_PC86         = 3,
};

/* Pixel output formats for storm_windos_copy_frame */
enum {
    STORM_PIXEL_FORMAT_RGBA8888 = 0,
    STORM_PIXEL_FORMAT_BGRA8888 = 1,
};

/* Video post-processing filter IDs (matching NativeCore.kt) */
enum {
    STORM_VIDEO_FILTER_NEAREST        = 0,
    STORM_VIDEO_FILTER_BILINEAR       = 1,
    STORM_VIDEO_FILTER_LCD_GRID       = 2,
    STORM_VIDEO_FILTER_RGB_SUBPIXEL   = 3,
    STORM_VIDEO_FILTER_XBRZ_LITE      = 4,
    STORM_VIDEO_FILTER_CRT_SCANLINES  = 5,
    STORM_VIDEO_FILTER_SHARP_BILINEAR = 6,
    STORM_VIDEO_FILTER_FSR1           = 7,
    STORM_VIDEO_FILTER_FSR3           = 8,
};

/* Gamepad bitmask (standard retro/PC gamepad) */
enum {
    STORM_KEY_B      = 1u << 0,
    STORM_KEY_Y      = 1u << 1,
    STORM_KEY_SELECT = 1u << 2,
    STORM_KEY_START  = 1u << 3,
    STORM_KEY_UP     = 1u << 4,
    STORM_KEY_DOWN   = 1u << 5,
    STORM_KEY_LEFT   = 1u << 6,
    STORM_KEY_RIGHT  = 1u << 7,
    STORM_KEY_A      = 1u << 8,
    STORM_KEY_X      = 1u << 9,
    STORM_KEY_L      = 1u << 10,
    STORM_KEY_R      = 1u << 11,
    STORM_KEY_L2     = 1u << 12,
    STORM_KEY_R2     = 1u << 13,
    STORM_KEY_L3     = 1u << 14,
    STORM_KEY_R3     = 1u << 15,
};

/* Mouse button bits */
enum {
    STORM_MOUSE_LEFT   = 1u << 0,
    STORM_MOUSE_RIGHT  = 1u << 1,
    STORM_MOUSE_MIDDLE = 1u << 2,
};

typedef struct StormWindosContext StormWindosContext;

typedef struct StormWindosRomInfo {
    int32_t  platform;
    int32_t  backend;
    char     title[128];
    char     launch_target[256];
    uint32_t crc32;
    char     md5[33];
    uint64_t rom_size;
    char     active_core[32];
    char     machine_name[64];
} StormWindosRomInfo;

typedef struct StormWindosVideoInfo {
    int32_t width;
    int32_t height;
    double  fps;
    float   aspect_ratio;
} StormWindosVideoInfo;

typedef struct StormWindosAudioInfo {
    int32_t sample_rate;
    int32_t channels;
} StormWindosAudioInfo;

/* Lifecycle */
STORM_WINDOS_API const char* storm_windos_version(void);
STORM_WINDOS_API StormWindosContext* storm_windos_create(void);
STORM_WINDOS_API void storm_windos_destroy(StormWindosContext* ctx);

/* Directories & Configuration (call before load_game) */
STORM_WINDOS_API void storm_windos_set_system_dir(StormWindosContext* ctx, const char* path);
STORM_WINDOS_API void storm_windos_set_save_dir(StormWindosContext* ctx, const char* path);
STORM_WINDOS_API void storm_windos_set_platform_hint(StormWindosContext* ctx, int32_t platform);
STORM_WINDOS_API void storm_windos_set_backend_override(StormWindosContext* ctx, int32_t backend);
STORM_WINDOS_API void storm_windos_set_os_disk_image(StormWindosContext* ctx, const char* path);
STORM_WINDOS_API void storm_windos_set_vr_mode(StormWindosContext* ctx, int32_t vr_mode);
STORM_WINDOS_API void storm_windos_set_vr_head_tracking(StormWindosContext* ctx, float yaw, float pitch, float roll);
STORM_WINDOS_API void storm_windos_send_special_key(StormWindosContext* ctx, int32_t special_key_code);
STORM_WINDOS_API int32_t storm_windos_get_disk_count(const StormWindosContext* ctx);
STORM_WINDOS_API int32_t storm_windos_swap_disk(StormWindosContext* ctx, int32_t index);
STORM_WINDOS_API void storm_windos_set_core_option(StormWindosContext* ctx, const char* key, const char* value);
STORM_WINDOS_API void storm_windos_set_compiler_mode(StormWindosContext* ctx, int32_t mode);
STORM_WINDOS_API int32_t storm_windos_get_compiler_mode(const StormWindosContext* ctx);
STORM_WINDOS_API void storm_windos_get_compiler_stats(const StormWindosContext* ctx, StormWindosCompilerStats* out_stats);

/* Detection & Loading */
STORM_WINDOS_API int32_t storm_windos_detect_platform_file(const char* path);
STORM_WINDOS_API int32_t storm_windos_load_game(StormWindosContext* ctx, const char* path, int32_t platform_override);
STORM_WINDOS_API void    storm_windos_unload_game(StormWindosContext* ctx);
STORM_WINDOS_API void    storm_windos_reset(StormWindosContext* ctx);
STORM_WINDOS_API int32_t storm_windos_is_loaded(const StormWindosContext* ctx);
STORM_WINDOS_API void    storm_windos_get_rom_info(const StormWindosContext* ctx, StormWindosRomInfo* out_info);

/* Frame Execution, Video & Audio */
STORM_WINDOS_API void     storm_windos_run_frame(StormWindosContext* ctx);
STORM_WINDOS_API uint64_t storm_windos_get_frame_seq(const StormWindosContext* ctx);
STORM_WINDOS_API void     storm_windos_get_video_info(const StormWindosContext* ctx, StormWindosVideoInfo* out_info);
STORM_WINDOS_API int32_t storm_windos_copy_frame(const StormWindosContext* ctx, uint32_t* dst, int32_t max_pixels, int32_t pixel_format, int32_t* out_w, int32_t* out_h);
STORM_WINDOS_API void    storm_windos_get_audio_info(const StormWindosContext* ctx, StormWindosAudioInfo* out_info);
STORM_WINDOS_API int32_t storm_windos_read_audio(StormWindosContext* ctx, int16_t* dst_stereo, int32_t max_frames);

/* Input: Gamepad, Full Keyboard, Mouse */
STORM_WINDOS_API void storm_windos_set_gamepad_state(StormWindosContext* ctx, int32_t port, uint32_t buttons_mask, int16_t lx, int16_t ly, int16_t rx, int16_t ry);
STORM_WINDOS_API void storm_windos_send_key_event(StormWindosContext* ctx, uint32_t retro_key, int32_t pressed, uint32_t unicode_char, uint16_t modifiers);
STORM_WINDOS_API void storm_windos_send_mouse_event(StormWindosContext* ctx, int32_t dx, int32_t dy, int32_t abs_x, int32_t abs_y, int32_t is_absolute, uint32_t buttons_mask, int32_t wheel_delta);

/* Save States & Memory */
STORM_WINDOS_API size_t  storm_windos_get_state_size(StormWindosContext* ctx);
STORM_WINDOS_API int32_t storm_windos_save_state(StormWindosContext* ctx, void* dst, size_t capacity);
STORM_WINDOS_API int32_t storm_windos_load_state(StormWindosContext* ctx, const void* src, size_t size);
STORM_WINDOS_API size_t  storm_windos_get_memory_size(StormWindosContext* ctx, int32_t region_id);
STORM_WINDOS_API void*   storm_windos_get_memory_data(StormWindosContext* ctx, int32_t region_id);

#ifdef __cplusplus
}
#endif

#endif
