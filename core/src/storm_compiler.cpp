#include "storm_compiler.h"
#include <atomic>
#include <cstring>

namespace {

constexpr size_t X86_FAST_SIZE = 8192;
constexpr size_t X86_FAST_MASK = X86_FAST_SIZE - 1;
constexpr size_t MSX_CACHE_SIZE = 4096;
constexpr size_t MSX_CACHE_MASK = MSX_CACHE_SIZE - 1;

struct X86FastEntry {
    uint32_t ip_point;
    uint32_t generation;
    void* chandler;
    void* block;
};

struct X86CleanPageSlot {
    uint32_t ip_page;
    uint32_t generation;
    void* chandler;
};

struct MsxBlockEntry {
    uint16_t pc;
    uint8_t op0;
    uint8_t op1;
    uint8_t cpu_mode;
    uint8_t len;
    uint16_t generation;
};

std::atomic<int32_t> g_mode{STORM_COMPILER_TURBO};
std::atomic<uint32_t> g_x86_gen{1};
std::atomic<uint16_t> g_msx_gen{1};

std::atomic<uint64_t> g_x86_compiled{0};
std::atomic<uint64_t> g_x86_hits{0};
std::atomic<uint64_t> g_x86_misses{0};
std::atomic<uint32_t> g_x86_used_kb{0};
std::atomic<uint64_t> g_msx_compiled{0};
std::atomic<uint64_t> g_msx_hits{0};
std::atomic<uint64_t> g_shader_hits{0};

char g_backend_name[96] = "STORM-Compiler Idle";
X86FastEntry g_x86_fast[X86_FAST_SIZE];
X86CleanPageSlot g_clean_pages[4];
uint32_t g_clean_cursor = 0;
MsxBlockEntry g_msx_cache[MSX_CACHE_SIZE];

inline uint32_t hash_ip(uint32_t ip) {
    ip ^= ip >> 13;
    ip *= 0x5bd1e995u;
    ip ^= ip >> 15;
    return ip;
}

} // namespace

extern "C" {

void storm_compiler_set_mode(int32_t mode) {
    if (mode < STORM_COMPILER_OFF) mode = STORM_COMPILER_OFF;
    if (mode > STORM_COMPILER_MAX) mode = STORM_COMPILER_MAX;
    g_mode.store(mode, std::memory_order_relaxed);
}

int32_t storm_compiler_get_mode(void) {
    return g_mode.load(std::memory_order_relaxed);
}

void storm_compiler_reset_stats(const char* backend_label) {
    g_x86_compiled.store(0, std::memory_order_relaxed);
    g_x86_hits.store(0, std::memory_order_relaxed);
    g_x86_misses.store(0, std::memory_order_relaxed);
    g_x86_used_kb.store(0, std::memory_order_relaxed);
    g_msx_compiled.store(0, std::memory_order_relaxed);
    g_msx_hits.store(0, std::memory_order_relaxed);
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
    int32_t m = g_mode.load(std::memory_order_relaxed);
    out_stats->mode = m;
    out_stats->x86_compiled_blocks = g_x86_compiled.load(std::memory_order_relaxed);
    out_stats->x86_fast_dispatch_hits = g_x86_hits.load(std::memory_order_relaxed);
    out_stats->x86_fast_dispatch_misses = g_x86_misses.load(std::memory_order_relaxed);
    out_stats->x86_code_cache_used_kb = g_x86_used_kb.load(std::memory_order_relaxed);
    out_stats->x86_code_cache_capacity_kb = static_cast<uint32_t>(storm_compiler_get_x86_cache_bytes() / 1024u);
    out_stats->msx_superblock_compiled = g_msx_compiled.load(std::memory_order_relaxed);
    out_stats->msx_superblock_hits = g_msx_hits.load(std::memory_order_relaxed);
    out_stats->shader_cache_hits = g_shader_hits.load(std::memory_order_relaxed);
    switch (m) {
        case STORM_COMPILER_OFF: out_stats->effective_speed_mhz = 12.0f; break;
        case STORM_COMPILER_BALANCED: out_stats->effective_speed_mhz = 66.0f; break;
        case STORM_COMPILER_TURBO: out_stats->effective_speed_mhz = 166.0f; break;
        default: out_stats->effective_speed_mhz = 266.0f; break;
    }
    std::strncpy(out_stats->backend_name, g_backend_name, sizeof(out_stats->backend_name) - 1);
    out_stats->backend_name[sizeof(out_stats->backend_name) - 1] = '\0';
}

size_t storm_compiler_get_x86_cache_bytes(void) {
    int32_t m = g_mode.load(std::memory_order_relaxed);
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

void storm_compiler_x86_invalidate_all(void) {
    uint32_t next = g_x86_gen.fetch_add(1, std::memory_order_relaxed) + 1;
    if (next == 0) {
        std::memset(g_x86_fast, 0, sizeof(g_x86_fast));
        std::memset(g_clean_pages, 0, sizeof(g_clean_pages));
        g_x86_gen.store(1, std::memory_order_relaxed);
    }
}

void storm_compiler_x86_invalidate_page(uint32_t phys_page) {
    uint32_t gen = g_x86_gen.load(std::memory_order_relaxed);
    for (int i = 0; i < 4; ++i) {
        if (g_clean_pages[i].generation == gen && g_clean_pages[i].ip_page == phys_page) {
            g_clean_pages[i].generation = 0;
        }
    }
    /* Invalidate fast entries sharing the page by bumping generation if collision density is high;
       for safety, full page invalidation bumps generation to guarantee zero stale SMC blocks. */
    storm_compiler_x86_invalidate_all();
}

void* storm_compiler_x86_lookup_fast(uint32_t ip_point, void** out_chandler) {
    if (g_mode.load(std::memory_order_relaxed) <= STORM_COMPILER_OFF) {
        return nullptr;
    }
    uint32_t gen = g_x86_gen.load(std::memory_order_relaxed);
    const X86FastEntry& e = g_x86_fast[hash_ip(ip_point) & X86_FAST_MASK];
    if (e.generation == gen && e.ip_point == ip_point && e.block != nullptr) {
        g_x86_hits.fetch_add(1, std::memory_order_relaxed);
        if (out_chandler) *out_chandler = e.chandler;
        return e.block;
    }
    g_x86_misses.fetch_add(1, std::memory_order_relaxed);
    return nullptr;
}

void storm_compiler_x86_insert_fast(uint32_t ip_point, void* chandler, void* block) {
    if (!block || g_mode.load(std::memory_order_relaxed) <= STORM_COMPILER_OFF) {
        return;
    }
    uint32_t gen = g_x86_gen.load(std::memory_order_relaxed);
    X86FastEntry& e = g_x86_fast[hash_ip(ip_point) & X86_FAST_MASK];
    e.ip_point = ip_point;
    e.chandler = chandler;
    e.block = block;
    e.generation = gen;
}

void storm_compiler_x86_record_compile(uint32_t bytes_used) {
    g_x86_compiled.fetch_add(1, std::memory_order_relaxed);
    g_x86_used_kb.store(bytes_used / 1024u, std::memory_order_relaxed);
}

int storm_compiler_x86_is_clean_page(uint32_t ip_page, void* chandler) {
    if (g_mode.load(std::memory_order_relaxed) < STORM_COMPILER_TURBO) {
        return 0;
    }
    uint32_t gen = g_x86_gen.load(std::memory_order_relaxed);
    for (int i = 0; i < 4; ++i) {
        if (g_clean_pages[i].generation == gen &&
            g_clean_pages[i].ip_page == ip_page &&
            g_clean_pages[i].chandler == chandler) {
            return 1;
        }
    }
    return 0;
}

void storm_compiler_x86_mark_clean_page(uint32_t ip_page, void* chandler) {
    if (!chandler || g_mode.load(std::memory_order_relaxed) < STORM_COMPILER_TURBO) {
        return;
    }
    uint32_t gen = g_x86_gen.load(std::memory_order_relaxed);
    uint32_t idx = (g_clean_cursor++) & 3u;
    g_clean_pages[idx].ip_page = ip_page;
    g_clean_pages[idx].chandler = chandler;
    g_clean_pages[idx].generation = gen;
}

void storm_compiler_msx_invalidate_all(void) {
    uint16_t next = g_msx_gen.fetch_add(1, std::memory_order_relaxed) + 1;
    if (next == 0) {
        std::memset(g_msx_cache, 0, sizeof(g_msx_cache));
        g_msx_gen.store(1, std::memory_order_relaxed);
    }
}

int storm_compiler_msx_try_hit(uint16_t pc, uint8_t op0, uint8_t op1, uint8_t cpu_mode, uint8_t* out_len) {
    if (g_mode.load(std::memory_order_relaxed) <= STORM_COMPILER_OFF) {
        return 0;
    }
    uint16_t gen = g_msx_gen.load(std::memory_order_relaxed);
    const MsxBlockEntry& e = g_msx_cache[pc & MSX_CACHE_MASK];
    if (e.generation == gen && e.pc == pc && e.op0 == op0 && e.op1 == op1 && e.cpu_mode == cpu_mode) {
        g_msx_hits.fetch_add(1, std::memory_order_relaxed);
        if (out_len) *out_len = e.len;
        return 1;
    }
    return 0;
}

void storm_compiler_msx_record_block(uint16_t pc, uint8_t op0, uint8_t op1, uint8_t cpu_mode, uint8_t len) {
    if (g_mode.load(std::memory_order_relaxed) <= STORM_COMPILER_OFF) {
        return;
    }
    uint16_t gen = g_msx_gen.load(std::memory_order_relaxed);
    MsxBlockEntry& e = g_msx_cache[pc & MSX_CACHE_MASK];
    e.pc = pc;
    e.op0 = op0;
    e.op1 = op1;
    e.cpu_mode = cpu_mode;
    e.len = len;
    e.generation = gen;
    g_msx_compiled.fetch_add(1, std::memory_order_relaxed);
}

void storm_compiler_set_shader_cache_hits(uint64_t hits) {
    g_shader_hits.store(hits, std::memory_order_relaxed);
}

} // extern "C"
