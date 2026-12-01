#ifndef STORM_PC86_CORE_H
#define STORM_PC86_CORE_H

#include <cstdint>
#include <cstddef>
#include <string>

struct StormPc86Config {
    int32_t platform = 0;
    const char* media_path = nullptr;
    const char* os_disk_path = nullptr;
    const char* bios_dir = nullptr;
    const char* save_dir = nullptr;
    int32_t compiler_mode = 1;
    int32_t memory_mb_override = 0;
};

bool storm_pc86_load(const StormPc86Config& cfg, std::string& out_machine_name);
void storm_pc86_unload();
void storm_pc86_reset();
bool storm_pc86_is_running();
void storm_pc86_run_frame();
bool storm_pc86_copy_frame_rgba(uint32_t* dst, int32_t max_pixels, int32_t* out_w, int32_t* out_h, double* out_fps, float* out_aspect);
int32_t storm_pc86_drain_audio(int16_t* dst_stereo, int32_t max_frames);
void storm_pc86_queue_key(uint32_t retro_key, bool pressed);
void storm_pc86_queue_mouse(int32_t dx, int32_t dy, uint32_t buttons_mask);
void storm_pc86_send_special_key(int32_t code);

#endif
