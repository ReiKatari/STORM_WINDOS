#ifndef STORM_COMPILER_H
#define STORM_COMPILER_H

#include <stdint.h>
#include <stddef.h>

#ifdef __cplusplus
extern "C" {
#endif

typedef enum StormCompilerMode {
    STORM_COMPILER_OFF           = 0, /* Compatibility: Safe Interpreter / Normal x86 Core */
    STORM_COMPILER_COMPATIBILITY = 0, /* Alias for Compatibility profile */
    STORM_COMPILER_BALANCED      = 1, /* Balanced: Dynrec + 32MB cache + fast dispatch + SIMD */
    STORM_COMPILER_TURBO         = 2, /* Legacy alias for Performance */
    STORM_COMPILER_PERFORMANCE   = 2, /* Performance: Dynrec + 64MB cache + superblock + max cycles */
    STORM_COMPILER_MAX           = 3, /* Legacy alias for Ultra */
    STORM_COMPILER_ULTRA         = 3, /* Ultra: Dynrec + 128MB cache + aggressive chaining + MRU + 1.2x boost */
    STORM_COMPILER_AUTO          = 4  /* Auto: Dynamic hardware-adaptive profile */
} StormCompilerMode;

typedef struct StormWindosCompilerStats {
    int32_t  mode;
    uint64_t x86_compiled_blocks;
    uint64_t x86_fast_dispatch_hits;
    uint64_t x86_fast_dispatch_misses;
    uint32_t x86_code_cache_used_kb;
    uint32_t x86_code_cache_capacity_kb;
    uint64_t msx_superblock_compiled;
    uint64_t msx_superblock_hits;
    uint64_t shader_cache_hits;
    float    effective_speed_mhz;
    char     backend_name[96];
} StormWindosCompilerStats;

void storm_compiler_set_mode(int32_t mode);
int32_t storm_compiler_get_mode(void);
int32_t storm_compiler_get_effective_mode(void);
void storm_compiler_reset_stats(const char* backend_label);
void storm_compiler_get_stats(StormWindosCompilerStats* out_stats);

/* x86 Dynrec STORM COMPILER 2-way 16K fast dispatch & O(1) page-epoch cache */
size_t storm_compiler_get_x86_cache_bytes(void);
void storm_compiler_set_dyn_exec_ok(int ok);
int storm_compiler_is_dyn_exec_ok(void);
void storm_compiler_x86_invalidate_all(void);
void storm_compiler_x86_invalidate_page(uint32_t phys_page);
void* storm_compiler_x86_lookup_fast(uint32_t ip_point, uint32_t phys_page, uint8_t code_big, void* cur_chandler, void** out_chandler);
void storm_compiler_x86_insert_fast(uint32_t ip_point, uint32_t phys_page, uint8_t code_big, void* chandler, void* block);
void storm_compiler_x86_record_compile(uint32_t bytes_used);
int storm_compiler_x86_is_clean_page(uint32_t phys_page, void* chandler);
void storm_compiler_x86_mark_clean_page(uint32_t phys_page, void* chandler);

/* MSX Z80/R800 STORM COMPILER 2-way 8K superblock pre-decoder cache */
void storm_compiler_msx_invalidate_all(void);
int storm_compiler_msx_try_hit(uint16_t pc, uint8_t op0, uint8_t op1, uint8_t cpu_mode, uint8_t* out_len);
void storm_compiler_msx_record_block(uint16_t pc, uint8_t op0, uint8_t op1, uint8_t cpu_mode, uint8_t len);
void storm_compiler_set_shader_cache_hits(uint64_t hits);

/* PC86 adaptive STORM COMPILER pacing */
uint32_t storm_compiler_pc86_target_ips(uint32_t base_ips);
void storm_compiler_pc86_record_batch(uint32_t blocks, uint32_t hits, uint32_t used_kb);

/* SIMD-accelerated frame conversion kernels (SSE2 / NEON / scalar fallback) */
void storm_compiler_blit_xrgb8888_to_rgba(const uint8_t* src, size_t pitch, uint32_t* dst, int32_t w, int32_t h);
void storm_compiler_blit_rgb565_to_rgba(const uint8_t* src, size_t pitch, uint32_t* dst, int32_t w, int32_t h);
const char* storm_compiler_detect_simd_backend(int32_t* out_hw_simd);
void storm_compiler_blit_xrgb8888_to_rgba_scalar(const uint8_t* src, size_t pitch, uint32_t* dst, int32_t w, int32_t h);
void storm_compiler_copy_swizzle_bgra_scalar(const uint32_t* src, uint32_t* dst, int32_t count);
void storm_compiler_copy_swizzle_bgra(const uint32_t* src, uint32_t* dst, int32_t count);
void storm_compiler_upscale_nearest_scalar(const uint32_t* src, int32_t sw, int32_t sh, int32_t scale, uint32_t* dst, int32_t dst_stride_px, int32_t bgra_out);
void storm_compiler_upscale_nearest(const uint32_t* src, int32_t sw, int32_t sh, int32_t scale, uint32_t* dst, int32_t dst_stride_px, int32_t bgra_out);

#ifdef __cplusplus
}
#endif

#endif
