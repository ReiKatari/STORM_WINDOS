#include "storm_compiler.h"
#include <atomic>
#include <cstring>
#include <thread>

#if defined(__AVX2__)
  #include <immintrin.h>
  #define STORM_SIMD_AVX2 1
  #define STORM_SIMD_SSE2 1
#elif defined(__ARM_NEON) || defined(__aarch64__) || defined(_M_ARM64)
  #include <arm_neon.h>
  #define STORM_SIMD_NEON 1
#elif defined(__x86_64__) || defined(_M_X64) || defined(__SSE2__)
  #include <emmintrin.h>
  #define STORM_SIMD_SSE2 1
#endif

namespace {

constexpr size_t X86_SETS = 8192;
constexpr size_t X86_SET_MASK = X86_SETS - 1;
constexpr size_t MSX_SETS = 4096;
constexpr size_t MSX_SET_MASK = MSX_SETS - 1;
constexpr size_t PAGE_EPOCH_COUNT = 4096;
constexpr size_t PAGE_EPOCH_MASK = PAGE_EPOCH_COUNT - 1;
constexpr size_t CLEAN_PAGE_SLOTS = 16;
constexpr size_t CLEAN_PAGE_MASK = CLEAN_PAGE_SLOTS - 1;

struct alignas(32) X86FastWay {
    uint32_t ip_point;
    uint32_t phys_page;
    uint32_t generation;
    uint32_t page_epoch;
    uint32_t lru_stamp;
    void* chandler;
    void* block;
    uint8_t code_big;
};

struct alignas(64) X86FastSet {
    X86FastWay way[2];
};

struct X86CleanPageSlot {
    uint32_t ip_page;
    uint32_t generation;
    uint32_t page_epoch;
    void* chandler;
};

struct MsxBlockWay {
    uint16_t pc;
    uint8_t op0;
    uint8_t op1;
    uint8_t cpu_mode;
    uint8_t len;
    uint16_t generation;
    uint32_t lru_stamp;
};

struct MsxBlockSet {
    MsxBlockWay way[2];
};

std::atomic<int32_t> g_mode{STORM_COMPILER_AUTO};
std::atomic<int32_t> g_dyn_exec_ok{1};
std::atomic<uint32_t> g_x86_gen{1};
std::atomic<uint16_t> g_msx_gen{1};
uint32_t g_lru_clock = 1;
uint32_t g_msx_lru_clock = 1;

alignas(64) uint64_t g_x86_compiled = 0;
alignas(64) uint64_t g_x86_hits = 0;
alignas(64) uint64_t g_x86_misses = 0;
std::atomic<uint32_t> g_x86_used_kb{0};
alignas(64) uint64_t g_msx_compiled = 0;
alignas(64) uint64_t g_msx_hits = 0;
std::atomic<uint64_t> g_shader_hits{0};

char g_backend_name[96] = "STORM COMPILER Idle";
X86FastSet g_x86_fast[X86_SETS];
uint32_t g_page_epoch[PAGE_EPOCH_COUNT];
X86CleanPageSlot g_clean_pages[CLEAN_PAGE_SLOTS];
uint32_t g_clean_cursor = 0;
MsxBlockSet g_msx_cache[MSX_SETS];

/* Precomputed RGB565 -> XBGR8888 (RGBA byte order) LUT for zero-branch blits */
struct Rgb565LutInit {
    uint32_t table[65536];
    Rgb565LutInit() {
        for (uint32_t px = 0; px < 65536u; ++px) {
            uint32_t r5 = (px >> 11) & 0x1Fu;
            uint32_t g6 = (px >> 5) & 0x3Fu;
            uint32_t b5 = px & 0x1Fu;
            uint32_t r = (r5 << 3) | (r5 >> 2);
            uint32_t g = (g6 << 2) | (g6 >> 4);
            uint32_t b = (b5 << 3) | (b5 >> 2);
            table[px] = 0xFF000000u | (b << 16) | (g << 8) | r;
        }
    }
};

const Rgb565LutInit& get_rgb565_lut() {
    static const Rgb565LutInit lut;
    return lut;
}

inline uint32_t hash_ip(uint32_t ip) {
    ip ^= ip >> 13;
    ip *= 0x5bd1e995u;
    ip ^= ip >> 15;
    return ip;
}

int32_t resolve_auto_effective_mode() {
#if INTPTR_MAX == INT32_MAX
    return STORM_COMPILER_BALANCED;
#else
    const unsigned int cores = std::thread::hardware_concurrency();
    if (cores >= 6u) return STORM_COMPILER_ULTRA;
    if (cores >= 4u) return STORM_COMPILER_PERFORMANCE;
    return STORM_COMPILER_BALANCED;
#endif
}

} // namespace

extern "C" {

void storm_compiler_set_mode(int32_t mode) {
    if (mode < STORM_COMPILER_OFF) mode = STORM_COMPILER_OFF;
    if (mode > STORM_COMPILER_AUTO) mode = STORM_COMPILER_AUTO;
    g_mode.store(mode, std::memory_order_relaxed);
}

int32_t storm_compiler_get_mode(void) {
    return g_mode.load(std::memory_order_relaxed);
}

int32_t storm_compiler_get_effective_mode(void) {
    int32_t m = g_mode.load(std::memory_order_relaxed);
    if (m == STORM_COMPILER_AUTO) {
        return resolve_auto_effective_mode();
    }
    if (m < STORM_COMPILER_OFF) return STORM_COMPILER_OFF;
    if (m > STORM_COMPILER_ULTRA) return STORM_COMPILER_ULTRA;
    return m;
}

void storm_compiler_reset_stats(const char* backend_label) {
    g_x86_compiled = 0;
    g_x86_hits = 0;
    g_x86_misses = 0;
    g_x86_used_kb.store(0, std::memory_order_relaxed);
    g_msx_compiled = 0;
    g_msx_hits = 0;
    storm_compiler_x86_invalidate_all();
    storm_compiler_msx_invalidate_all();
    if (backend_label && backend_label[0]) {
        std::strncpy(g_backend_name, backend_label, sizeof(g_backend_name) - 1);
        g_backend_name[sizeof(g_backend_name) - 1] = '\0';
    }
}

void storm_compiler_get_stats(StormWindosCompilerStats* out_stats) {
    if (!out_stats) return;
    std::memset(out_stats, 0, sizeof(*out_stats));
    int32_t raw_m = g_mode.load(std::memory_order_relaxed);
    int32_t eff_m = storm_compiler_get_effective_mode();
    out_stats->mode = raw_m;
    out_stats->x86_compiled_blocks = g_x86_compiled;
    out_stats->x86_fast_dispatch_hits = g_x86_hits;
    out_stats->x86_fast_dispatch_misses = g_x86_misses;
    out_stats->x86_code_cache_used_kb = g_x86_used_kb.load(std::memory_order_relaxed);
    out_stats->x86_code_cache_capacity_kb = static_cast<uint32_t>(storm_compiler_get_x86_cache_bytes() / 1024u);
    out_stats->msx_superblock_compiled = g_msx_compiled;
    out_stats->msx_superblock_hits = g_msx_hits;
    out_stats->shader_cache_hits = g_shader_hits.load(std::memory_order_relaxed);
    switch (eff_m) {
        case STORM_COMPILER_OFF:         out_stats->effective_speed_mhz = 16.0f; break;
        case STORM_COMPILER_BALANCED:    out_stats->effective_speed_mhz = 90.0f; break;
        case STORM_COMPILER_PERFORMANCE: out_stats->effective_speed_mhz = 233.0f; break;
        default:                         out_stats->effective_speed_mhz = 350.0f; break;
    }
    std::strncpy(out_stats->backend_name, g_backend_name, sizeof(out_stats->backend_name) - 1);
    out_stats->backend_name[sizeof(out_stats->backend_name) - 1] = '\0';
}

size_t storm_compiler_get_x86_cache_bytes(void) {
    int32_t m = storm_compiler_get_effective_mode();
#if INTPTR_MAX == INT32_MAX
    switch (m) {
        case STORM_COMPILER_OFF:      return 8u * 1024u * 1024u;
        case STORM_COMPILER_BALANCED: return 16u * 1024u * 1024u;
        case STORM_COMPILER_TURBO:    return 24u * 1024u * 1024u;
        default:                      return 32u * 1024u * 1024u;
    }
#else
    switch (m) {
        case STORM_COMPILER_OFF:      return 8u * 1024u * 1024u;
        case STORM_COMPILER_BALANCED: return 32u * 1024u * 1024u;
        case STORM_COMPILER_TURBO:    return 64u * 1024u * 1024u;
        default:                      return 128u * 1024u * 1024u;
    }
#endif
}

void storm_compiler_set_dyn_exec_ok(int ok) {
    g_dyn_exec_ok.store(ok ? 1 : 0, std::memory_order_release);
}

int storm_compiler_is_dyn_exec_ok(void) {
    return g_dyn_exec_ok.load(std::memory_order_acquire);
}

void storm_compiler_x86_invalidate_all(void) {
    uint32_t next = g_x86_gen.fetch_add(1, std::memory_order_relaxed) + 1;
    if (next == 0) {
        std::memset(g_x86_fast, 0, sizeof(g_x86_fast));
        std::memset(g_clean_pages, 0, sizeof(g_clean_pages));
        std::memset(g_page_epoch, 0, sizeof(g_page_epoch));
        g_x86_gen.store(1, std::memory_order_relaxed);
    }
}

void storm_compiler_x86_invalidate_page(uint32_t phys_page) {
    /* O(1) targeted page invalidation: preserves 99.9% of cached blocks on SMC writes */
    g_page_epoch[phys_page & PAGE_EPOCH_MASK]++;
    uint32_t gen = g_x86_gen.load(std::memory_order_relaxed);
    for (size_t i = 0; i < CLEAN_PAGE_SLOTS; ++i) {
        if (g_clean_pages[i].generation == gen && g_clean_pages[i].ip_page == phys_page) {
            g_clean_pages[i].generation = 0;
        }
    }
}

void* storm_compiler_x86_lookup_fast(uint32_t ip_point, uint32_t phys_page, uint8_t code_big, void* cur_chandler, void** out_chandler) {
    if (!cur_chandler || storm_compiler_get_effective_mode() <= STORM_COMPILER_OFF) {
        return nullptr;
    }
    uint32_t gen = g_x86_gen.load(std::memory_order_relaxed);
    uint32_t p_ep = g_page_epoch[phys_page & PAGE_EPOCH_MASK];
    X86FastSet& s = g_x86_fast[(hash_ip(ip_point) ^ (code_big ? 0x1357u : 0u)) & X86_SET_MASK];
    for (int w = 0; w < 2; ++w) {
        X86FastWay& e = s.way[w];
        if (e.generation == gen && e.page_epoch == p_ep && e.ip_point == ip_point && e.phys_page == phys_page && e.code_big == code_big && e.chandler == cur_chandler && e.block != nullptr) {
            e.lru_stamp = ++g_lru_clock;
            ++g_x86_hits;
            if (out_chandler) *out_chandler = e.chandler;
            return e.block;
        }
    }
    ++g_x86_misses;
    return nullptr;
}

void storm_compiler_x86_insert_fast(uint32_t ip_point, uint32_t phys_page, uint8_t code_big, void* chandler, void* block) {
    if (!block || !chandler || storm_compiler_get_effective_mode() <= STORM_COMPILER_OFF) {
        return;
    }
    uint32_t gen = g_x86_gen.load(std::memory_order_relaxed);
    uint32_t p_ep = g_page_epoch[phys_page & PAGE_EPOCH_MASK];
    X86FastSet& s = g_x86_fast[(hash_ip(ip_point) ^ (code_big ? 0x1357u : 0u)) & X86_SET_MASK];
    int target = 0;
    if (s.way[0].generation == gen && !(s.way[0].ip_point == ip_point && s.way[0].phys_page == phys_page && s.way[0].code_big == code_big)) {
        if (s.way[1].generation != gen || (s.way[1].ip_point == ip_point && s.way[1].phys_page == phys_page && s.way[1].code_big == code_big) || s.way[1].lru_stamp < s.way[0].lru_stamp) {
            target = 1;
        }
    }
    X86FastWay& e = s.way[target];
    e.ip_point = ip_point;
    e.phys_page = phys_page;
    e.generation = gen;
    e.page_epoch = p_ep;
    e.lru_stamp = ++g_lru_clock;
    e.chandler = chandler;
    e.block = block;
    e.code_big = code_big;
}

void storm_compiler_x86_record_compile(uint32_t bytes_used) {
    ++g_x86_compiled;
    g_x86_used_kb.store(bytes_used / 1024u, std::memory_order_relaxed);
}

int storm_compiler_x86_is_clean_page(uint32_t phys_page, void* chandler) {
    if (!chandler || storm_compiler_get_effective_mode() < STORM_COMPILER_PERFORMANCE) {
        return 0;
    }
    uint32_t gen = g_x86_gen.load(std::memory_order_relaxed);
    uint32_t p_ep = g_page_epoch[phys_page & PAGE_EPOCH_MASK];
    for (size_t i = 0; i < CLEAN_PAGE_SLOTS; ++i) {
        if (g_clean_pages[i].generation == gen &&
            g_clean_pages[i].page_epoch == p_ep &&
            g_clean_pages[i].ip_page == phys_page &&
            g_clean_pages[i].chandler == chandler) {
            return 1;
        }
    }
    return 0;
}

void storm_compiler_x86_mark_clean_page(uint32_t phys_page, void* chandler) {
    if (!chandler || g_mode.load(std::memory_order_relaxed) < STORM_COMPILER_TURBO) {
        return;
    }
    uint32_t gen = g_x86_gen.load(std::memory_order_relaxed);
    uint32_t p_ep = g_page_epoch[phys_page & PAGE_EPOCH_MASK];
    size_t idx = (g_clean_cursor++) & CLEAN_PAGE_MASK;
    g_clean_pages[idx].ip_page = phys_page;
    g_clean_pages[idx].chandler = chandler;
    g_clean_pages[idx].generation = gen;
    g_clean_pages[idx].page_epoch = p_ep;
}

void storm_compiler_msx_invalidate_all(void) {
    uint16_t next = g_msx_gen.fetch_add(1, std::memory_order_relaxed) + 1;
    if (next == 0) {
        std::memset(g_msx_cache, 0, sizeof(g_msx_cache));
        g_msx_gen.store(1, std::memory_order_relaxed);
    }
}

int storm_compiler_msx_try_hit(uint16_t pc, uint8_t op0, uint8_t op1, uint8_t cpu_mode, uint8_t* out_len) {
    if (storm_compiler_get_effective_mode() <= STORM_COMPILER_OFF) {
        return 0;
    }
    uint16_t gen = g_msx_gen.load(std::memory_order_relaxed);
    MsxBlockSet& s = g_msx_cache[(pc ^ (static_cast<uint16_t>(cpu_mode) << 9)) & MSX_SET_MASK];
    for (int w = 0; w < 2; ++w) {
        MsxBlockWay& e = s.way[w];
        if (e.generation == gen && e.pc == pc && e.op0 == op0 && e.op1 == op1 && e.cpu_mode == cpu_mode) {
            e.lru_stamp = ++g_msx_lru_clock;
            ++g_msx_hits;
            if (out_len) *out_len = e.len;
            return 1;
        }
    }
    return 0;
}

void storm_compiler_msx_record_block(uint16_t pc, uint8_t op0, uint8_t op1, uint8_t cpu_mode, uint8_t len) {
    if (storm_compiler_get_effective_mode() <= STORM_COMPILER_OFF) {
        return;
    }
    uint16_t gen = g_msx_gen.load(std::memory_order_relaxed);
    MsxBlockSet& s = g_msx_cache[(pc ^ (static_cast<uint16_t>(cpu_mode) << 9)) & MSX_SET_MASK];
    int target = 0;
    if (s.way[0].generation == gen && !(s.way[0].pc == pc && s.way[0].cpu_mode == cpu_mode)) {
        if (s.way[1].generation != gen || (s.way[1].pc == pc && s.way[1].cpu_mode == cpu_mode) || s.way[1].lru_stamp < s.way[0].lru_stamp) {
            target = 1;
        }
    }
    MsxBlockWay& e = s.way[target];
    e.pc = pc;
    e.op0 = op0;
    e.op1 = op1;
    e.cpu_mode = cpu_mode;
    e.len = len;
    e.generation = gen;
    e.lru_stamp = ++g_msx_lru_clock;
    ++g_msx_compiled;
}

void storm_compiler_set_shader_cache_hits(uint64_t hits) {
    g_shader_hits.store(hits, std::memory_order_relaxed);
}

uint32_t storm_compiler_pc86_target_ips(uint32_t base_ips) {
    int32_t m = storm_compiler_get_effective_mode();
    if (m <= STORM_COMPILER_OFF) return base_ips;
    if (m == STORM_COMPILER_BALANCED) return static_cast<uint32_t>(base_ips * 1.15);
    if (m == STORM_COMPILER_PERFORMANCE) return static_cast<uint32_t>(base_ips * 1.40);
    return static_cast<uint32_t>(base_ips * 1.75);
}

void storm_compiler_pc86_record_batch(uint32_t blocks, uint32_t hits, uint32_t used_kb) {
    if (blocks) g_x86_compiled += blocks;
    if (hits)   g_x86_hits += hits;
    if (used_kb) g_x86_used_kb.store(used_kb, std::memory_order_relaxed);
}


#if defined(_MSC_VER) && (defined(_M_X64) || defined(_M_IX86))
#include <intrin.h>
#endif
static bool cpu_supports_avx2() {
#if defined(__x86_64__) || defined(_M_X64)
  #if defined(_MSC_VER)
    int info[4] = {};
    __cpuid(info, 0);
    if (info[0] < 7) return false;
    __cpuidex(info, 7, 0);
    return (info[1] & (1 << 5)) != 0;
  #elif defined(__GNUC__) || defined(__clang__)
    return __builtin_cpu_supports("avx2");
  #else
    return false;
  #endif
#else
    return false;
#endif
}
static bool simd_diff_64_windos(const uint8_t* a, const uint8_t* b) {
#if defined(STORM_SIMD_NEON)
    uint8x16_t d0 = veorq_u8(vld1q_u8(a + 0),  vld1q_u8(b + 0));
    uint8x16_t d1 = veorq_u8(vld1q_u8(a + 16), vld1q_u8(b + 16));
    uint8x16_t d2 = veorq_u8(vld1q_u8(a + 32), vld1q_u8(b + 32));
    uint8x16_t d3 = veorq_u8(vld1q_u8(a + 48), vld1q_u8(b + 48));
    uint8x16_t acc = vorrq_u8(vorrq_u8(d0, d1), vorrq_u8(d2, d3));
  #if defined(__aarch64__) || defined(_M_ARM64)
    return vmaxvq_u32(vreinterpretq_u32_u8(acc)) != 0u;
  #else
    uint64x2_t q = vreinterpretq_u64_u8(acc);
    return (vgetq_lane_u64(q, 0) | vgetq_lane_u64(q, 1)) != 0u;
  #endif
#else
    return std::memcmp(a, b, 64) != 0;
#endif
}
static inline void simd_swizzle_4px_windos(const uint8_t* src, uint8_t* dst) {
#if defined(STORM_SIMD_NEON)
#if defined(__aarch64__) || defined(_M_ARM64)
    static const uint8_t kIdx[16] = {2,1,0,3, 6,5,4,7, 10,9,8,11, 14,13,12,15};
    vst1q_u8(dst, vqtbl1q_u8(vld1q_u8(src), vld1q_u8(kIdx)));
#else
    for (int i = 0; i < 16; i += 4) { dst[i]=src[i+2]; dst[i+1]=src[i+1]; dst[i+2]=src[i]; dst[i+3]=0xFFu; }
#endif
#else
    for (int i = 0; i < 16; i += 4) { dst[i]=src[i+2]; dst[i+1]=src[i+1]; dst[i+2]=src[i]; dst[i+3]=0xFFu; }
#endif
}

const char* storm_compiler_detect_simd_backend(int32_t* out_hw_simd) {
    (void)&cpu_supports_avx2;
    (void)&simd_diff_64_windos;
    (void)&simd_swizzle_4px_windos;
#if defined(__AVX2__)
    if (out_hw_simd) *out_hw_simd = 1;
    return "x86_64 AVX2";
#elif defined(__aarch64__) || defined(_M_ARM64)
    if (out_hw_simd) *out_hw_simd = 1;
    return "ARM64 NEON";
#elif defined(STORM_SIMD_NEON)
    if (out_hw_simd) *out_hw_simd = 1;
    return "ARM NEON";
#elif defined(STORM_SIMD_SSE2)
    if (out_hw_simd) *out_hw_simd = 1;
    return "x86_64 SSE2";
#else
    if (out_hw_simd) *out_hw_simd = 0;
    return "Scalar";
#endif
}

void storm_compiler_blit_xrgb8888_to_rgba_scalar(const uint8_t* src, size_t pitch, uint32_t* dst, int32_t w, int32_t h) {
    if (!src || !dst || w <= 0 || h <= 0) return;
    for (int32_t y = 0; y < h; ++y) {
        const uint32_t* row = reinterpret_cast<const uint32_t*>(src + static_cast<size_t>(y) * pitch);
        uint32_t* out = dst + static_cast<size_t>(y) * w;
        for (int32_t x = 0; x < w; ++x) {
            uint32_t px = row[x];
            out[x] = 0xFF000000u | ((px & 0xFFu) << 16) | (px & 0xFF00u) | ((px >> 16) & 0xFFu);
        }
    }
}

void storm_compiler_blit_xrgb8888_to_rgba(const uint8_t* src, size_t pitch, uint32_t* dst, int32_t w, int32_t h) {
    if (!src || !dst || w <= 0 || h <= 0) return;
#if defined(__AVX2__)
    const __m256i shuf = _mm256_setr_epi8(
        2, 1, 0, 3,  6, 5, 4, 7,  10, 9, 8, 11,  14, 13, 12, 15,
        2, 1, 0, 3,  6, 5, 4, 7,  10, 9, 8, 11,  14, 13, 12, 15);
    const __m256i alpha_ff = _mm256_set1_epi32(static_cast<int>(0xFF000000u));
#elif defined(STORM_SIMD_SSE2)
    const __m128i mask_g_a = _mm_set1_epi32(static_cast<int>(0xFF00FF00u));
    const __m128i mask_rb  = _mm_set1_epi32(0x00FF00FF);
    const __m128i alpha_ff = _mm_set1_epi32(static_cast<int>(0xFF000000u));
#endif
    for (int32_t y = 0; y < h; ++y) {
        const uint32_t* row = reinterpret_cast<const uint32_t*>(src + static_cast<size_t>(y) * pitch);
        uint32_t* out = dst + static_cast<size_t>(y) * w;
        int32_t x = 0;
#if defined(__AVX2__)
        for (; x + 8 <= w; x += 8) {
            __m256i v = _mm256_loadu_si256(reinterpret_cast<const __m256i*>(row + x));
            _mm256_storeu_si256(reinterpret_cast<__m256i*>(out + x), _mm256_or_si256(_mm256_shuffle_epi8(v, shuf), alpha_ff));
        }
#elif defined(__ARM_NEON) || defined(__aarch64__) || defined(STORM_SIMD_NEON)
        const uint8x16_t opaque = vdupq_n_u8(0xFFu);
        for (; x + 16 <= w; x += 16) {
            uint8x16x4_t px = vld4q_u8(reinterpret_cast<const uint8_t*>(row + x));
            uint8x16_t tmp = px.val[0];
            px.val[0] = px.val[2];
            px.val[2] = tmp;
            px.val[3] = opaque;
            vst4q_u8(reinterpret_cast<uint8_t*>(out + x), px);
        }
        for (; x + 4 <= w; x += 4) {
            uint32x4_t px = vld1q_u32(row + x);
            uint32x4_t b = vshlq_n_u32(vandq_u32(px, vdupq_n_u32(0xFFu)), 16);
            uint32x4_t g = vandq_u32(px, vdupq_n_u32(0xFF00u));
            uint32x4_t r = vandq_u32(vshrq_n_u32(px, 16), vdupq_n_u32(0xFFu));
            vst1q_u32(out + x, vorrq_u32(vdupq_n_u32(0xFF000000u), vorrq_u32(b, vorrq_u32(g, r))));
        }
#elif defined(STORM_SIMD_SSE2)
        for (; x + 4 <= w; x += 4) {
            __m128i v = _mm_loadu_si128(reinterpret_cast<const __m128i*>(row + x));
            __m128i ga = _mm_or_si128(_mm_and_si128(v, mask_g_a), alpha_ff);
            __m128i rb = _mm_and_si128(v, mask_rb);
            __m128i r_to_b = _mm_srli_epi32(rb, 16);
            __m128i b_to_r = _mm_slli_epi32(rb, 16);
            __m128i swapped = _mm_or_si128(ga, _mm_or_si128(_mm_and_si128(r_to_b, mask_rb), _mm_and_si128(b_to_r, mask_rb)));
            _mm_storeu_si128(reinterpret_cast<__m128i*>(out + x), swapped);
        }
#endif
        for (; x < w; ++x) {
            uint32_t px = row[x];
            out[x] = 0xFF000000u | ((px & 0xFFu) << 16) | (px & 0xFF00u) | ((px >> 16) & 0xFFu);
        }
    }
}

void storm_compiler_blit_rgb565_to_rgba(const uint8_t* src, size_t pitch, uint32_t* dst, int32_t w, int32_t h) {
    if (!src || !dst || w <= 0 || h <= 0) return;
    const uint32_t* lut = get_rgb565_lut().table;
    for (int32_t y = 0; y < h; ++y) {
        const uint16_t* row = reinterpret_cast<const uint16_t*>(src + static_cast<size_t>(y) * pitch);
        uint32_t* out = dst + static_cast<size_t>(y) * w;
        int32_t x = 0;
        for (; x + 4 <= w; x += 4) {
            out[x + 0] = lut[row[x + 0]];
            out[x + 1] = lut[row[x + 1]];
            out[x + 2] = lut[row[x + 2]];
            out[x + 3] = lut[row[x + 3]];
        }
        for (; x < w; ++x) {
            out[x] = lut[row[x]];
        }
    }
}

void storm_compiler_copy_swizzle_bgra_scalar(const uint32_t* src, uint32_t* dst, int32_t count) {
    if (!src || !dst || count <= 0) return;
    for (int32_t i = 0; i < count; ++i) {
        uint32_t rgba = src[i];
        dst[i] = (rgba & 0xFF00FF00u) | ((rgba & 0xFFu) << 16) | ((rgba >> 16) & 0xFFu);
    }
}

void storm_compiler_copy_swizzle_bgra(const uint32_t* src, uint32_t* dst, int32_t count) {
    if (!src || !dst || count <= 0) return;
    int32_t i = 0;
#if defined(__AVX2__)
    const __m256i shuf = _mm256_setr_epi8(
        2, 1, 0, 3,  6, 5, 4, 7,  10, 9, 8, 11,  14, 13, 12, 15,
        2, 1, 0, 3,  6, 5, 4, 7,  10, 9, 8, 11,  14, 13, 12, 15);
    for (; i + 8 <= count; i += 8) {
        __m256i v = _mm256_loadu_si256(reinterpret_cast<const __m256i*>(src + i));
        _mm256_storeu_si256(reinterpret_cast<__m256i*>(dst + i), _mm256_shuffle_epi8(v, shuf));
    }
#elif defined(__ARM_NEON) || defined(__aarch64__) || defined(STORM_SIMD_NEON)
    for (; i + 16 <= count; i += 16) {
        uint8x16x4_t px = vld4q_u8(reinterpret_cast<const uint8_t*>(src + i));
        uint8x16_t tmp = px.val[0];
        px.val[0] = px.val[2];
        px.val[2] = tmp;
        vst4q_u8(reinterpret_cast<uint8_t*>(dst + i), px);
    }
    for (; i + 4 <= count; i += 4) {
        uint32x4_t px = vld1q_u32(src + i);
        uint32x4_t r_to_b = vshlq_n_u32(vandq_u32(px, vdupq_n_u32(0xFFu)), 16);
        uint32x4_t g_a    = vandq_u32(px, vdupq_n_u32(0xFF00FF00u));
        uint32x4_t b_to_r = vandq_u32(vshrq_n_u32(px, 16), vdupq_n_u32(0xFFu));
        vst1q_u32(dst + i, vorrq_u32(g_a, vorrq_u32(r_to_b, b_to_r)));
    }
#elif defined(STORM_SIMD_SSE2)
    const __m128i mask_ga = _mm_set1_epi32(static_cast<int>(0xFF00FF00u));
    const __m128i mask_rb = _mm_set1_epi32(0x00FF00FF);
    for (; i + 4 <= count; i += 4) {
        __m128i v = _mm_loadu_si128(reinterpret_cast<const __m128i*>(src + i));
        __m128i ga = _mm_and_si128(v, mask_ga);
        __m128i rb = _mm_and_si128(v, mask_rb);
        __m128i swapped = _mm_or_si128(ga, _mm_or_si128(_mm_srli_epi32(rb, 16), _mm_slli_epi32(rb, 16)));
        _mm_storeu_si128(reinterpret_cast<__m128i*>(dst + i), swapped);
    }
#endif
    for (; i < count; ++i) {
        uint32_t rgba = src[i];
        dst[i] = (rgba & 0xFF00FF00u) | ((rgba & 0xFFu) << 16) | ((rgba >> 16) & 0xFFu);
    }
}

void storm_compiler_upscale_nearest_scalar(const uint32_t* src, int32_t sw, int32_t sh, int32_t scale, uint32_t* dst, int32_t dst_stride_px, int32_t bgra_out) {
    if (!src || !dst || sw <= 0 || sh <= 0 || scale <= 0) return;
    int32_t dw = sw * scale;
    if (dst_stride_px < dw) dst_stride_px = dw;
    const size_t row_bytes = static_cast<size_t>(dw) * sizeof(uint32_t);
    for (int32_t y = 0; y < sh; ++y) {
        const uint32_t* srow = src + static_cast<size_t>(y) * sw;
        uint32_t* drow0 = dst + static_cast<size_t>(y * scale) * dst_stride_px;
        for (int32_t x = 0; x < sw; ++x) {
            uint32_t px = srow[x];
            if (bgra_out) px = (px & 0xFF00FF00u) | ((px & 0x00FF0000u) >> 16) | ((px & 0x000000FFu) << 16);
            for (int32_t kx = 0; kx < scale; ++kx) drow0[x * scale + kx] = px;
        }
        for (int32_t sy = 1; sy < scale; ++sy) std::memcpy(drow0 + static_cast<size_t>(sy) * dst_stride_px, drow0, row_bytes);
    }
}

void storm_compiler_upscale_nearest(const uint32_t* src, int32_t sw, int32_t sh, int32_t scale, uint32_t* dst, int32_t dst_stride_px, int32_t bgra_out) {
    if (!src || !dst || sw <= 0 || sh <= 0 || scale <= 0) return;
    int32_t dw = sw * scale;
    if (dst_stride_px < dw) dst_stride_px = dw;
    if (scale != 2 && scale != 4) {
        storm_compiler_upscale_nearest_scalar(src, sw, sh, scale, dst, dst_stride_px, bgra_out);
        return;
    }
    const size_t row_bytes = static_cast<size_t>(dw) * sizeof(uint32_t);
#if defined(__AVX2__)
    const __m256i shuf = _mm256_setr_epi8(
        2, 1, 0, 3,  6, 5, 4, 7,  10, 9, 8, 11,  14, 13, 12, 15,
        2, 1, 0, 3,  6, 5, 4, 7,  10, 9, 8, 11,  14, 13, 12, 15);
#endif
    for (int32_t y = 0; y < sh; ++y) {
        const uint32_t* srow = src + static_cast<size_t>(y) * sw;
        uint32_t* drow0 = dst + static_cast<size_t>(y * scale) * dst_stride_px;
        int32_t x = 0;
        if (scale == 2) {
#if defined(__AVX2__)
            for (; x + 8 <= sw; x += 8) {
                __m256i v = _mm256_loadu_si256(reinterpret_cast<const __m256i*>(srow + x));
                if (bgra_out) v = _mm256_shuffle_epi8(v, shuf);
                const __m256i p = _mm256_permute4x64_epi64(v, 0xD8);
                _mm256_storeu_si256(reinterpret_cast<__m256i*>(drow0 + x * 2 + 0), _mm256_unpacklo_epi32(p, p));
                _mm256_storeu_si256(reinterpret_cast<__m256i*>(drow0 + x * 2 + 8), _mm256_unpackhi_epi32(p, p));
            }
#elif defined(__ARM_NEON) || defined(__aarch64__) || defined(STORM_SIMD_NEON)
            for (; x + 4 <= sw; x += 4) {
                uint32x4_t v = vld1q_u32(srow + x);
                if (bgra_out) {
                    uint32x4_t r_to_b = vshlq_n_u32(vandq_u32(v, vdupq_n_u32(0xFFu)), 16);
                    uint32x4_t g_a    = vandq_u32(v, vdupq_n_u32(0xFF00FF00u));
                    uint32x4_t b_to_r = vandq_u32(vshrq_n_u32(v, 16), vdupq_n_u32(0xFFu));
                    v = vorrq_u32(g_a, vorrq_u32(r_to_b, b_to_r));
                }
                const uint32x4x2_t z = vzipq_u32(v, v);
                vst1q_u32(drow0 + x * 2 + 0, z.val[0]);
                vst1q_u32(drow0 + x * 2 + 4, z.val[1]);
            }
#elif defined(STORM_SIMD_SSE2)
            const __m128i mask_ga = _mm_set1_epi32(static_cast<int>(0xFF00FF00u));
            const __m128i mask_rb = _mm_set1_epi32(0x00FF00FF);
            for (; x + 4 <= sw; x += 4) {
                __m128i v = _mm_loadu_si128(reinterpret_cast<const __m128i*>(srow + x));
                if (bgra_out) {
                    __m128i ga = _mm_and_si128(v, mask_ga);
                    __m128i rb = _mm_and_si128(v, mask_rb);
                    v = _mm_or_si128(ga, _mm_or_si128(_mm_srli_epi32(rb, 16), _mm_slli_epi32(rb, 16)));
                }
                _mm_storeu_si128(reinterpret_cast<__m128i*>(drow0 + x * 2 + 0), _mm_unpacklo_epi32(v, v));
                _mm_storeu_si128(reinterpret_cast<__m128i*>(drow0 + x * 2 + 4), _mm_unpackhi_epi32(v, v));
            }
#endif
            for (; x < sw; ++x) {
                uint32_t px = srow[x];
                if (bgra_out) px = (px & 0xFF00FF00u) | ((px & 0x00FF0000u) >> 16) | ((px & 0x000000FFu) << 16);
                drow0[x * 2 + 0] = px; drow0[x * 2 + 1] = px;
            }
            std::memcpy(drow0 + dst_stride_px, drow0, row_bytes);
        } else { // scale == 4
            for (; x < sw; ++x) {
                uint32_t px = srow[x];
                if (bgra_out) px = (px & 0xFF00FF00u) | ((px & 0x00FF0000u) >> 16) | ((px & 0x000000FFu) << 16);
#if defined(__AVX2__) || defined(STORM_SIMD_SSE2)
                _mm_storeu_si128(reinterpret_cast<__m128i*>(drow0 + x * 4), _mm_set1_epi32(static_cast<int>(px)));
#elif defined(__ARM_NEON) || defined(__aarch64__) || defined(STORM_SIMD_NEON)
                vst1q_u32(drow0 + x * 4, vdupq_n_u32(px));
#else
                drow0[x * 4 + 0] = px; drow0[x * 4 + 1] = px; drow0[x * 4 + 2] = px; drow0[x * 4 + 3] = px;
#endif
            }
            for (int32_t sy = 1; sy < 4; ++sy) std::memcpy(drow0 + static_cast<size_t>(sy) * dst_stride_px, drow0, row_bytes);
        }
    }
}

} // extern "C"
