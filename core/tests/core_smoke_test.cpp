#include "storm_windos_core.h"
#include "StormAudioStereoPanorama.hpp"
#include <cmath>
#include <cassert>
#include <cstdio>
#include <cstring>
#include <vector>

// ==================== Step B2 SIMD + TripleBuffer + Netplay Suite ====================
#include "storm_netplay_transport.hpp"
#include <atomic>
#include <chrono>
#include <thread>

namespace {

struct B2RelayCapture {
    std::string room_code;
    uint32_t frame = 0;
    uint16_t channel = 0;
    uint8_t player_slot = 0;
    uint8_t flags = 0;
    std::vector<uint8_t> payload;
    int calls = 0;
};

static int b2_relay_cb(const char* room_code, uint32_t frame, uint16_t channel,
                       uint8_t player_slot, uint8_t flags,
                       const uint8_t* payload, uint16_t payload_len, void* user_data) {
    auto* cap = static_cast<B2RelayCapture*>(user_data);
    if (!cap) return 0;
    cap->room_code = room_code ? room_code : "";
    cap->frame = frame;
    cap->channel = channel;
    cap->player_slot = player_slot;
    cap->flags = flags;
    cap->payload.assign(payload ? payload : nullptr, payload ? (payload + payload_len) : nullptr);
    ++cap->calls;
    return 1;
}

static bool test_b2_optimizations_and_netplay() {
    // 1. SIMD (AVX2 / ARM64 NEON / SSE2) vs Scalar bit-exact parity + throughput
    int hw_simd = 0;
    const char* simd_name = storm_windos_b2_detect_simd(&hw_simd);
    const int sw = 643;
    const int sh = 479;
    const int px_count = sw * sh;
    std::vector<uint32_t> src(static_cast<size_t>(px_count));
    for (int i = 0; i < px_count; ++i) {
        const uint32_t v = static_cast<uint32_t>(i) * 2654435761u;
        src[static_cast<size_t>(i)] = (v & 0x00FFFFFFu) | ((static_cast<uint32_t>((i * 17) & 0xFF)) << 24);
    }

    std::vector<uint32_t> dst_simd(static_cast<size_t>(px_count), 0);
    std::vector<uint32_t> dst_scalar(static_cast<size_t>(px_count), 0);
    storm_windos_b2_swizzle_rgba_to_bgra(src.data(), dst_simd.data(), px_count, 1);
    storm_windos_b2_swizzle_rgba_to_bgra(src.data(), dst_scalar.data(), px_count, 0);
    if (std::memcmp(dst_simd.data(), dst_scalar.data(), static_cast<size_t>(px_count) * sizeof(uint32_t)) != 0) {
        std::printf("[FAIL] B2 SIMD swizzle bit-exact parity mismatch\n");
        return false;
    }

    // 2x & 4x Nearest scale bit-exact parity
    std::vector<uint32_t> up2_simd(static_cast<size_t>(sw * 2) * (sh * 2), 0);
    std::vector<uint32_t> up2_scalar(static_cast<size_t>(sw * 2) * (sh * 2), 0);
    storm_windos_b2_upscale_nearest(src.data(), sw, sh, 2, up2_simd.data(), sw * 2, 1);
    storm_windos_b2_upscale_nearest(src.data(), sw, sh, 2, up2_scalar.data(), sw * 2, 0);
    if (std::memcmp(up2_simd.data(), up2_scalar.data(), up2_simd.size() * sizeof(uint32_t)) != 0) {
        std::printf("[FAIL] B2 SIMD 2x upscale bit-exact parity mismatch\n");
        return false;
    }

    std::vector<uint32_t> up4_simd(static_cast<size_t>(sw * 4) * (sh * 4), 0);
    std::vector<uint32_t> up4_scalar(static_cast<size_t>(sw * 4) * (sh * 4), 0);
    storm_windos_b2_upscale_nearest(src.data(), sw, sh, 4, up4_simd.data(), sw * 4, 1);
    storm_windos_b2_upscale_nearest(src.data(), sw, sh, 4, up4_scalar.data(), sw * 4, 0);
    if (std::memcmp(up4_simd.data(), up4_scalar.data(), up4_simd.size() * sizeof(uint32_t)) != 0) {
        std::printf("[FAIL] B2 SIMD 4x upscale bit-exact parity mismatch\n");
        return false;
    }

    auto t0 = std::chrono::steady_clock::now();
    for (int it = 0; it < 40; ++it) {
        storm_windos_b2_swizzle_rgba_to_bgra(src.data(), dst_simd.data(), px_count, 1);
    }
    auto t1 = std::chrono::steady_clock::now();
    for (int it = 0; it < 40; ++it) {
        storm_windos_b2_swizzle_rgba_to_bgra(src.data(), dst_scalar.data(), px_count, 0);
    }
    auto t2 = std::chrono::steady_clock::now();
    const double simd_ms = std::chrono::duration<double, std::milli>(t1 - t0).count();
    const double scal_ms = std::chrono::duration<double, std::milli>(t2 - t1).count();
    std::printf("[PASS] B2 SIMD (%s, hw=%d): 40x %dx%d swizzle simd=%.2fms scalar=%.2fms, 2x/4x bit-exact\n",
                simd_name ? simd_name : "?", hw_simd, sw, sh, simd_ms, scal_ms);

    // 2. StormTripleBuffer lock-free producer/consumer integrity
    struct TestFrame {
        uint32_t seq = 0;
        uint32_t data[64]{};
    };
    storm::StormTripleBuffer<TestFrame> tb;
    tb.reset();
    TestFrame* out_ptr = nullptr;
    if (tb.try_acquire_read(&out_ptr)) {
        std::printf("[FAIL] B2 StormTripleBuffer: expected empty after reset\n");
        return false;
    }
    std::atomic<bool> prod_done{false};
    std::atomic<bool> tb_ok{true};
    std::thread producer([&]() {
        for (uint32_t s = 1; s <= 4000; ++s) {
            TestFrame& wslot = tb.begin_write();
            wslot.seq = s;
            for (int k = 0; k < 64; ++k) wslot.data[k] = s ^ static_cast<uint32_t>(k * 131);
            tb.publish_write();
        }
        prod_done.store(true, std::memory_order_release);
    });
    uint32_t last_seq = 0;
    uint32_t reads = 0;
    while (!prod_done.load(std::memory_order_acquire) || tb.try_acquire_read(&out_ptr)) {
        TestFrame* f = nullptr;
        if (tb.try_acquire_read(&f)) {
            if (!f || f->seq <= last_seq) {
                tb_ok.store(false, std::memory_order_release);
                break;
            }
            for (int k = 0; k < 64; ++k) {
                if (f->data[k] != (f->seq ^ static_cast<uint32_t>(k * 131))) {
                    tb_ok.store(false, std::memory_order_release);
                    break;
                }
            }
            last_seq = f->seq;
            ++reads;
        } else {
            std::this_thread::yield();
        }
    }
    producer.join();
    if (!tb_ok.load() || last_seq == 0 || reads == 0) {
        std::printf("[FAIL] B2 StormTripleBuffer integrity failed (last_seq=%u, reads=%u)\n", last_seq, reads);
        return false;
    }
    std::printf("[PASS] B2 StormTripleBuffer: 4000 frames published, %u torn-free reads (last_seq=%u)\n", reads, last_seq);

    // 3. StormNetplayTransport 3-mode + Local-over-Internet C API tests
    StormWindosContext* host = storm_windos_create();
    StormWindosContext* cli = storm_windos_create();
    if (!host || !cli) {
        if (host) storm_windos_destroy(host);
        if (cli) storm_windos_destroy(cli);
        std::printf("[FAIL] B2 Netplay context creation failed\n");
        return false;
    }

    // 3a. Local loopback
    if (storm_windos_netplay_start_local(host, "B2 Loopback") != 0) {
        std::printf("[FAIL] B2 Netplay local start failed\n");
        storm_windos_destroy(host); storm_windos_destroy(cli);
        return false;
    }
    StormNetplayStatus st{};
    if (storm_windos_netplay_get_status(host, &st) != 0 || st.mode != STORM_NETPLAY_MODE_LOCAL || !st.connected) {
        std::printf("[FAIL] B2 Netplay local status invalid\n");
        storm_windos_destroy(host); storm_windos_destroy(cli);
        return false;
    }
    storm_windos_netplay_send_input(host, 42u, 0u, 0x00A5u);
    uint32_t rf = 0, rm = 0;
    uint8_t rs = 0;
    if (storm_windos_netplay_poll_input(host, &rf, &rs, &rm) != 1 || rf != 42u || rs != 0u || rm != 0x00A5u) {
        std::printf("[FAIL] B2 Netplay local loopback input mismatch\n");
        storm_windos_destroy(host); storm_windos_destroy(cli);
        return false;
    }
    storm_windos_netplay_stop(host);

    // 3b. Real TCP LAN host <-> client on 127.0.0.1 (probe fallback ports if ephemeral range busy)
    uint16_t tcp_port = 54388;
    bool lan_hosted = false;
    for (uint16_t cand_port : { uint16_t(54388), uint16_t(54398), uint16_t(54408), uint16_t(54418), uint16_t(47388) }) {
        if (storm_windos_netplay_start_lan_host(host, "B2 LAN Game", "TestRoom", cand_port) == 0) {
            tcp_port = cand_port;
            lan_hosted = true;
            break;
        }
    }
    if (!lan_hosted) {
        std::printf("[FAIL] B2 Netplay LAN host start failed on port %u\n", tcp_port);
        storm_windos_destroy(host); storm_windos_destroy(cli);
        return false;
    }
    if (storm_windos_netplay_start_lan_client(cli, "127.0.0.1", tcp_port) != 0) {
        std::printf("[FAIL] B2 Netplay LAN client connect failed on port %u\n", tcp_port);
        storm_windos_destroy(host); storm_windos_destroy(cli);
        return false;
    }
    bool lan_connected = false;
    for (int w = 0; w < 100; ++w) {
        storm_windos_netplay_get_status(host, &st);
        if (st.connected && st.player_count >= 2) { lan_connected = true; break; }
        std::this_thread::sleep_for(std::chrono::milliseconds(10));
    }
    if (!lan_connected) {
        std::printf("[FAIL] B2 Netplay LAN host did not observe client connection\n");
        storm_windos_destroy(host); storm_windos_destroy(cli);
        return false;
    }
    storm_windos_netplay_send_input(host, 100u, 0u, 0x1234u);
    storm_windos_netplay_send_input(cli, 101u, 1u, 0x5678u);
    bool got_cli_rx = false, got_host_rx = false;
    for (int w = 0; w < 100 && (!got_cli_rx || !got_host_rx); ++w) {
        if (!got_cli_rx && storm_windos_netplay_poll_input(cli, &rf, &rs, &rm) == 1) {
            if (rf == 100u && rs == 0u && rm == 0x1234u) got_cli_rx = true;
        }
        if (!got_host_rx && storm_windos_netplay_poll_input(host, &rf, &rs, &rm) == 1) {
            if (rf == 101u && rs == 1u && rm == 0x5678u) got_host_rx = true;
        }
        std::this_thread::sleep_for(std::chrono::milliseconds(5));
    }
    storm_windos_netplay_stop(cli);
    storm_windos_netplay_stop(host);
    if (!got_cli_rx || !got_host_rx) {
        std::printf("[FAIL] B2 Netplay LAN TCP exchange failed (cli_rx=%d host_rx=%d)\n", got_cli_rx ? 1 : 0, got_host_rx ? 1 : 0);
        storm_windos_destroy(host); storm_windos_destroy(cli);
        return false;
    }

    // 3c. Local-over-Internet relay callback + push_relay_packet roundtrip
    B2RelayCapture cap{};
    if (storm_windos_netplay_start_internet(host, STORM_NETPLAY_MODE_LOCAL_NET_HOST, "STORM99", 0, "B2 Tunnel", b2_relay_cb, &cap) != 0 ||
        storm_windos_netplay_start_internet(cli, STORM_NETPLAY_MODE_LOCAL_NET_CLIENT, "STORM99", 1, "B2 Tunnel", nullptr, nullptr) != 0) {
        std::printf("[FAIL] B2 Netplay Internet/Local-over-Internet start failed\n");
        storm_windos_destroy(host); storm_windos_destroy(cli);
        return false;
    }
    storm_windos_netplay_set_relay_info(host, 2, 18);
    storm_windos_netplay_send_input(host, 777u, 0u, 0xCAFEu);
    if (cap.calls != 1 || cap.room_code != "STORM99" || cap.frame != 777u || cap.payload.size() != 4) {
        std::printf("[FAIL] B2 Netplay relay callback capture invalid\n");
        storm_windos_destroy(host); storm_windos_destroy(cli);
        return false;
    }
    storm_windos_netplay_push_relay_packet(cli, cap.frame, cap.channel, cap.player_slot, cap.flags,
                                     cap.payload.data(), static_cast<uint16_t>(cap.payload.size()));
    if (storm_windos_netplay_poll_input(cli, &rf, &rs, &rm) != 1 || rf != 777u || rs != 0u || rm != 0xCAFEu) {
        std::printf("[FAIL] B2 Netplay relay push/poll roundtrip failed\n");
        storm_windos_destroy(host); storm_windos_destroy(cli);
        return false;
    }
    storm_windos_netplay_stop(cli);
    storm_windos_netplay_stop(host);
    storm_windos_destroy(cli);
    storm_windos_destroy(host);
    std::printf("[PASS] B2 Netplay (Local loopback + TCP LAN 127.0.0.1:%u + Local-over-Internet relay)\n", tcp_port);
    return true;
}

} // namespace


static bool test_e319_stereo_panorama() {
    auto measure_sep = [](int level) -> double {
        std::vector<int16_t> buf(2048 * 2);
        for (size_t i = 0; i < 2048; ++i) {
            const float s = 0.4f * std::sin(6.2831853f * 440.0f * static_cast<float>(i) / 48000.0f);
            const int16_t v = static_cast<int16_t>(s * 32767.0f);
            buf[i * 2] = v;
            buf[i * 2 + 1] = v;
        }
        const auto orig = buf;
        storm::audio::storm_apply_stereo_panorama_s16(buf.data(), 2048, level);
        if (level == 0) return (buf == orig) ? 0.0 : 999.0;
        double acc = 0.0;
        for (size_t i = 512; i < 2048; ++i) {
            acc += std::fabs(static_cast<double>(buf[i * 2]) - static_cast<double>(buf[i * 2 + 1]));
        }
        return acc / 1536.0;
    };
    const double l0 = measure_sep(0), l1 = measure_sep(1), l3 = measure_sep(3), l6 = measure_sep(6), l12 = measure_sep(12);
    if (l0 != 0.0 || !(l1 > 0.0 && l1 < l3 && l3 < l6 && l6 < l12)) {
        std::printf("[FAIL] E319 StereoPanorama check failed: L0=%.2f L1=%.2f L3=%.2f L6=%.2f L12=%.2f\n", l0, l1, l3, l6, l12);
        return false;
    }
    std::printf("[PASS] E319 StereoPanorama monotonic (L0=0, L1=%.1f < L3=%.1f < L6=%.1f < L12=%.1f)\n", l1, l3, l6, l12);
    return true;
}

int main() {
    const char* ver = storm_windos_version();
    if (!ver || ver[0] == 'v' || ver[0] == 'V') {
        std::printf("[FAIL] Version invalid\n");
        return 1;
    }
    std::printf("[PASS] STORM WINDOS version: %s\n", ver);

    StormWindosContext* ctx = storm_windos_create();
    if (!ctx) {
        std::printf("[FAIL] storm_windos_create failed\n");
        return 1;
    }
    storm_windos_set_compiler_mode(ctx, STORM_COMPILER_PERFORMANCE);
    if (storm_windos_get_compiler_mode(ctx) != STORM_COMPILER_PERFORMANCE) {
        std::printf("[FAIL] compiler mode mismatch\n");
        storm_windos_destroy(ctx);
        return 1;
    }
    StormWindosCompilerStats stats{};
    storm_windos_get_compiler_stats(ctx, &stats);
    storm_windos_set_upscale(ctx, 2, 0);
    storm_windos_destroy(ctx);
    std::printf("[PASS] STORM WINDOS context + compiler stats\n");

    if (!test_b2_optimizations_and_netplay()) {
        return 1;
    }
    if (!test_e319_stereo_panorama()) return 1;
    std::printf("ALL SMOKE TESTS PASSED\n");
    return 0;
}
