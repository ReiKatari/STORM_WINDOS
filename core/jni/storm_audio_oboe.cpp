#ifdef ANDROID

#include <oboe/Oboe.h>
#include <sys/system_properties.h>
#include "storm_audio_oboe.h"
#include "storm_windos_core.h"
#include "StormAudioStereoPanorama.hpp"
#include <algorithm>
#include <atomic>
#include <cctype>
#include <cmath>
#include <cstddef>
#include <cstdint>
#include <cstring>
#include <mutex>
#include <string>
#include <vector>

namespace storm {

namespace {

constexpr float kPiF = 3.14159265358979323846f;

std::string read_sys_prop_lower(const char* name) {
    char buf[PROP_VALUE_MAX] = {};
    const int len = __system_property_get(name, buf);
    if (len <= 0) return {};
    std::string out(buf, static_cast<size_t>(len));
    for (char& ch : out) {
        ch = static_cast<char>(std::tolower(static_cast<unsigned char>(ch)));
    }
    return out;
}

bool contains_any(const std::string& haystack, const char* const* needles, size_t count) {
    for (size_t i = 0; i < count; ++i) {
        if (haystack.find(needles[i]) != std::string::npos) return true;
    }
    return false;
}

bool detect_mtk_device() {
    static const char* kMtkTokens[] = {"mt6", "mt8", "helio", "dimensity", "mediatek", "mtk"};
    return contains_any(read_sys_prop_lower("ro.hardware"), kMtkTokens, 6) ||
           contains_any(read_sys_prop_lower("ro.board.platform"), kMtkTokens, 6) ||
           contains_any(read_sys_prop_lower("ro.soc.manufacturer"), kMtkTokens, 6);
}

bool detect_low_end_or_mali_device() {
    if (detect_mtk_device()) return true;
    static const char* kMaliTokens[] = {"mali", "exynos", "kirin", "unisoc", "sprd", "sc98", "ums"};
    return contains_any(read_sys_prop_lower("ro.hardware"), kMaliTokens, 7) ||
           contains_any(read_sys_prop_lower("ro.board.platform"), kMaliTokens, 7) ||
           contains_any(read_sys_prop_lower("ro.hardware.egl"), kMaliTokens, 7);
}

inline int16_t clamp_s16(float v) {
    const float clamped = (v > -32768.0f)
        ? ((v < 32767.0f) ? v : 32767.0f)
        : ((v <= -32768.0f) ? -32768.0f : 0.0f);
    const float rounded = clamped + (clamped >= 0.0f ? 0.5f : -0.5f);
    return static_cast<int16_t>(rounded);
}

inline float step_gain(float cur, float target, float step) {
    if (cur < target) {
        cur += step;
        return (cur > target) ? target : cur;
    }
    if (cur > target) {
        cur -= step;
        return (cur < target) ? target : cur;
    }
    return cur;
}

} // namespace

class OboeAudioEngine : public oboe::AudioStreamDataCallback, public oboe::AudioStreamErrorCallback {
public:
    static constexpr size_t kRingCapacityFrames = 16384;
    static constexpr size_t kRingMask = kRingCapacityFrames - 1u;
    static constexpr size_t kMaxBufferedFrames = 4608;
    static constexpr size_t kWsolaWindow = 1024;
    static constexpr size_t kWsolaHopSyn = kWsolaWindow / 2;
    static constexpr size_t kWsolaSearch = 192;
    static constexpr size_t kWsolaCorrLen = 256;
    static constexpr int kFadeFrames = 128;

    bool start(int sample_rate = 44100) {
        std::lock_guard<std::mutex> lock(mu_);
        stop_locked();
        sample_rate_ = std::clamp(sample_rate, 8000, 96000);
        is_mtk_ = detect_mtk_device();
        is_low_end_or_mali_ = detect_low_end_or_mali_device();
        underrun_guard_ = storm::audio::StormOboeUnderrunGuard{};
        callback_ticks_ = 0;
        panorama_state_ = storm::audio::StormStereoPanoramaState{};
        {
            std::lock_guard<std::mutex> rlock(ring_mu_);
            ring_.assign(kRingCapacityFrames * 2, 0);
            scratch_.assign(4096 * 2, 0);
            reset_ring_and_wsola_locked(1.0f);
        }
        rewind_mute_.store(false, std::memory_order_release);
        output_gain_ = 1.0f;
        return open_and_start_locked();
    }

    void set_fast_forward_mult(float mult) {
        if (!std::isfinite(mult)) mult = 1.0f;
        const float clamped = (mult <= 0.01f) ? 16.0f : std::clamp(mult, 0.25f, 16.0f);
        const float prev = ff_mult_.exchange(clamped, std::memory_order_acq_rel);
        const bool flush_on_ff_exit = (prev > 1.03f && clamped >= 0.97f && clamped <= 1.03f) || (prev < 0.97f && clamped >= 0.97f);
        if (flush_on_ff_exit) {
            clear_ring();
        }
    }

    void set_latency_ms(int latency_ms) {
        const int clamped = std::clamp(latency_ms, 6, 192);
        audio_latency_ms_.store(clamped, std::memory_order_relaxed);
        std::lock_guard<std::mutex> lock(mu_);
        if (stream_) {
            const int32_t burst = stream_->getFramesPerBurst();
            const int32_t cap = stream_->getBufferCapacityInFrames();
            if (burst > 0 && cap > 0) {
                const int safe_frames = storm::audio::storm_compute_safe_oboe_buffer_frames(
                    clamped, sample_rate_, burst, is_low_end_or_mali_, 0);
                const int32_t target = std::clamp(safe_frames, std::min(burst * 2, cap), cap);
                stream_->setBufferSizeInFrames(target);
            }
        }
    }

    void set_stereo_panorama(int level) {
        const int clamped = std::clamp(level, 0, 12);
        const int prev = stereo_panorama_level_.exchange(clamped, std::memory_order_relaxed);
        if (clamped == 0 && prev != 0) {
            panorama_state_ = storm::audio::StormStereoPanoramaState{};
        }
    }

    void setRewindMute(bool muted) {
        const bool prev = rewind_mute_.exchange(muted, std::memory_order_acq_rel);
        if (muted && !prev) {
            clear_ring();
        }
    }

    void clear_ring() {
        std::lock_guard<std::mutex> rlock(ring_mu_);
        if (!ring_.empty()) {
            std::fill(ring_.begin(), ring_.end(), int16_t(0));
        }
        reset_ring_and_wsola_locked(0.0f);
        clear_seq_.fetch_add(1u, std::memory_order_release);
    }

    void wsola(const int16_t* stereo_frames, int frame_count, float speed, float target_gain) {
        if (!stereo_frames || frame_count <= 0) return;

        if (wsola_hann_in_.size() != kWsolaHopSyn) {
            wsola_hann_in_.resize(kWsolaHopSyn);
            for (size_t i = 0; i < kWsolaHopSyn; ++i) {
                wsola_hann_in_[i] = 0.5f * (1.0f - std::cos(kPiF * static_cast<float>(i) / static_cast<float>(kWsolaHopSyn)));
            }
        }
        if (wsola_prev_tail_.size() != kWsolaHopSyn * 2u) {
            wsola_prev_tail_.assign(kWsolaHopSyn * 2u, 0.0f);
        }

        wsola_active_ = true;
        exit_fade_pos_ = 0;
        exit_fade_len_ = 0;

        const size_t old_sz = wsola_in_.size();
        wsola_in_.resize(old_sz + static_cast<size_t>(frame_count) * 2u);
        for (int i = 0; i < frame_count; ++i) {
            wsola_in_[old_sz + static_cast<size_t>(i) * 2u + 0] = static_cast<float>(stereo_frames[i * 2 + 0]);
            wsola_in_[old_sz + static_cast<size_t>(i) * 2u + 1] = static_cast<float>(stereo_frames[i * 2 + 1]);
        }

        constexpr float kFadeStep = 1.0f / static_cast<float>(kFadeFrames);
        auto emit_frame = [&](float l, float r_ch) {
            push_gain_ = step_gain(push_gain_, target_gain, kFadeStep);
            write_ring_frame_locked(clamp_s16(l * push_gain_), clamp_s16(r_ch * push_gain_));
        };

        if (!wsola_primed_) {
            if (wsola_in_.size() / 2u < kWsolaWindow) {
                return;
            }
            for (size_t i = 0; i < kWsolaHopSyn; ++i) {
                emit_frame(wsola_in_[i * 2u + 0], wsola_in_[i * 2u + 1]);
            }
            std::memcpy(wsola_prev_tail_.data(),
                        wsola_in_.data() + kWsolaHopSyn * 2u,
                        kWsolaHopSyn * 2u * sizeof(float));
            wsola_ana_pos_ = static_cast<double>(kWsolaHopSyn) * static_cast<double>(speed);
            wsola_primed_ = true;
        }

        for (;;) {
            const size_t avail_in = wsola_in_.size() / 2u;
            ptrdiff_t nominal = static_cast<ptrdiff_t>(std::llround(wsola_ana_pos_));
            if (nominal < 0) nominal = 0;
            const size_t need = static_cast<size_t>(nominal) + kWsolaSearch + kWsolaWindow;
            if (avail_in < need) {
                break;
            }

            // Phase correlation search (normalized stereo cross-correlation)
            float ref_energy = 0.0f;
            for (size_t j = 0; j < kWsolaCorrLen; ++j) {
                const float rl = wsola_prev_tail_[j * 2u + 0];
                const float rr = wsola_prev_tail_[j * 2u + 1];
                ref_energy += rl * rl + rr * rr;
            }

            ptrdiff_t best_delta = 0;
            if (ref_energy > 1e-3f) {
                const ptrdiff_t min_delta = -std::min<ptrdiff_t>(static_cast<ptrdiff_t>(kWsolaSearch), nominal);
                const ptrdiff_t max_delta = static_cast<ptrdiff_t>(kWsolaSearch);

                auto eval_corr = [&](ptrdiff_t delta, size_t stride) -> float {
                    const float* cand = wsola_in_.data() + static_cast<size_t>(nominal + delta) * 2u;
                    float dot = 0.0f;
                    float cand_e = 0.0f;
                    for (size_t j = 0; j < kWsolaCorrLen; j += stride) {
                        const float rl = wsola_prev_tail_[j * 2u + 0];
                        const float rr = wsola_prev_tail_[j * 2u + 1];
                        const float cl = cand[j * 2u + 0];
                        const float cr = cand[j * 2u + 1];
                        dot += rl * cl + rr * cr;
                        cand_e += cl * cl + cr * cr;
                    }
                    return dot / std::sqrt(cand_e + 1e-6f);
                };

                ptrdiff_t coarse_best = 0;
                float best_score = -1e30f;
                for (ptrdiff_t d = min_delta; d <= max_delta; d += 4) {
                    const float s = eval_corr(d, 2);
                    if (s > best_score) {
                        best_score = s;
                        coarse_best = d;
                    }
                }

                best_delta = coarse_best;
                best_score = -1e30f;
                const ptrdiff_t f_lo = std::max(min_delta, coarse_best - 3);
                const ptrdiff_t f_hi = std::min(max_delta, coarse_best + 3);
                for (ptrdiff_t d = f_lo; d <= f_hi; ++d) {
                    const float s = eval_corr(d, 1);
                    if (s > best_score) {
                        best_score = s;
                        best_delta = d;
                    }
                }
            }

            const size_t best_idx = static_cast<size_t>(nominal + best_delta);
            const float* grain = wsola_in_.data() + best_idx * 2u;

            // Hann 50% overlap-add synthesis
            for (size_t j = 0; j < kWsolaHopSyn; ++j) {
                const float win_in = wsola_hann_in_[j];
                const float win_out = 1.0f - win_in;
                const float out_l = wsola_prev_tail_[j * 2u + 0] * win_out + grain[j * 2u + 0] * win_in;
                const float out_r = wsola_prev_tail_[j * 2u + 1] * win_out + grain[j * 2u + 1] * win_in;
                emit_frame(out_l, out_r);
            }

            std::memcpy(wsola_prev_tail_.data(),
                        grain + kWsolaHopSyn * 2u,
                        kWsolaHopSyn * 2u * sizeof(float));

            float eff_speed = std::clamp(speed, 0.25f, 6.25f);
            const size_t cur_used = ring_used_approx();
            if (eff_speed >= 1.0f && cur_used > 6144u) {
                const float excess = std::clamp(static_cast<float>(cur_used - 4096u) / 4096.0f, 0.0f, 1.0f);
                eff_speed = std::min(6.5f, eff_speed * (1.0f + 0.15f * excess));
            }
            wsola_ana_pos_ += static_cast<double>(kWsolaHopSyn) * static_cast<double>(eff_speed);

            if (wsola_ana_pos_ > static_cast<double>(kWsolaSearch + 1024u)) {
                const size_t drop = static_cast<size_t>(std::floor(wsola_ana_pos_)) - kWsolaSearch;
                if (drop > 0 && drop * 2u <= wsola_in_.size()) {
                    wsola_in_.erase(wsola_in_.begin(), wsola_in_.begin() + static_cast<ptrdiff_t>(drop * 2u));
                    wsola_ana_pos_ -= static_cast<double>(drop);
                }
            }
        }

        constexpr size_t kMaxWsolaInFrames = 32768;
        if (wsola_in_.size() / 2u > kMaxWsolaInFrames) {
            const size_t trim = (wsola_in_.size() / 2u) - (kWsolaWindow + kWsolaSearch * 2u);
            wsola_in_.erase(wsola_in_.begin(), wsola_in_.begin() + static_cast<ptrdiff_t>(trim * 2u));
            wsola_ana_pos_ = std::max(0.0, wsola_ana_pos_ - static_cast<double>(trim));
        }
    }

    void push(const int16_t* stereo_frames, int frame_count) {
        if (!stereo_frames || frame_count <= 0) return;
        std::lock_guard<std::mutex> lock(ring_mu_);
        if (ring_.empty()) return;

        const float ff_mult = ff_mult_.load(std::memory_order_relaxed);
        const bool muted = rewind_mute_.load(std::memory_order_acquire) ||
                           paused_.load(std::memory_order_acquire);
        const bool should_mute = muted;
        constexpr float kFadeStep = 1.0f / static_cast<float>(kFadeFrames);

        if (should_mute) {
            if (push_gain_ <= 0.0001f) {
                push_gain_ = 0.0f;
                reset_wsola_only_locked();
                if (ring_used_approx() > 4096u) {
                    clear_seq_.fetch_add(1u, std::memory_order_release);
                }
                return;
            }
            const int n = std::min(frame_count, kFadeFrames);
            for (int i = 0; i < n && push_gain_ > 0.0001f; ++i) {
                push_gain_ = step_gain(push_gain_, 0.0f, kFadeStep);
                const int16_t l = clamp_s16(static_cast<float>(stereo_frames[i * 2 + 0]) * push_gain_);
                const int16_t r = clamp_s16(static_cast<float>(stereo_frames[i * 2 + 1]) * push_gain_);
                write_ring_frame_locked(l, r);
            }
            if (push_gain_ <= 0.0001f) {
                push_gain_ = 0.0f;
                reset_wsola_only_locked();
            }
            return;
        }

        if (ff_mult > 6.25f) {
            // Smooth attenuated non-blocking decimated audio for MAX speed
            if (ring_used_approx() >= kMaxBufferedFrames) {
                return;
            }
            const int stride = std::clamp(static_cast<int>(std::lround(ff_mult)), 6, 12);
            for (int i = 0; i < frame_count; i += stride) {
                if (ring_used_approx() >= kMaxBufferedFrames) break;
                push_gain_ = step_gain(push_gain_, 0.35f, kFadeStep);
                const int16_t l = clamp_s16(static_cast<float>(stereo_frames[i * 2 + 0]) * push_gain_);
                const int16_t r = clamp_s16(static_cast<float>(stereo_frames[i * 2 + 1]) * push_gain_);
                write_ring_frame_locked(l, r);
            }
            return;
        }

        if (ff_mult <= 0.97f || (ff_mult >= 1.03f && ff_mult <= 6.25f)) {
            wsola(stereo_frames, frame_count, ff_mult, 1.0f);
            return;
        }

        if (wsola_active_) {
            if (wsola_primed_ && wsola_prev_tail_.size() == kWsolaHopSyn * 2u) {
                exit_fade_pos_ = 0;
                exit_fade_len_ = std::min<int>(kFadeFrames, static_cast<int>(kWsolaHopSyn));
            }
            reset_wsola_only_locked();
        }

        for (int i = 0; i < frame_count; ++i) {
            float l = static_cast<float>(stereo_frames[i * 2 + 0]);
            float r = static_cast<float>(stereo_frames[i * 2 + 1]);
            if (exit_fade_pos_ < exit_fade_len_) {
                const float alpha = static_cast<float>(exit_fade_pos_ + 1) / static_cast<float>(exit_fade_len_);
                const float tl = wsola_prev_tail_[static_cast<size_t>(exit_fade_pos_) * 2u + 0];
                const float tr = wsola_prev_tail_[static_cast<size_t>(exit_fade_pos_) * 2u + 1];
                l = tl * (1.0f - alpha) + l * alpha;
                r = tr * (1.0f - alpha) + r * alpha;
                ++exit_fade_pos_;
            }
            push_gain_ = step_gain(push_gain_, 1.0f, kFadeStep);
            write_ring_frame_locked(clamp_s16(l * push_gain_), clamp_s16(r * push_gain_));
        }
        trim_ring_buffer_locked();
    }

    void trim_ring_buffer_locked() {
        const int lat_ms = audio_latency_ms_.load(std::memory_order_relaxed);
        const int clamped_target_ms = std::clamp(lat_ms, 24, 64);
        const size_t target_frames = std::clamp(
            static_cast<size_t>((static_cast<int64_t>(sample_rate_) * clamped_target_ms) / 1000LL),
            size_t(1024), size_t(3072));
        const size_t max_watermark = std::min(kMaxBufferedFrames, std::max(target_frames * 2u, size_t(2048)));
        const size_t used = ring_used_approx();
        if (used <= max_watermark) return;

        // Advance consumer read pointer cleanly to keep target_frames buffered without incrementing clear_seq_
        // (which drops the entire buffer and zeroes output_gain_).
        const size_t w = ring_write_.load(std::memory_order_relaxed);
        const size_t keep = std::min(target_frames, max_watermark);
        const size_t new_read = (w - keep) & kRingMask;
        trim_target_.store(new_read, std::memory_order_relaxed);
        trim_pending_.store(true, std::memory_order_release);
    }

    void stop() {
        std::lock_guard<std::mutex> lock(mu_);
        stop_locked();
    }

    void set_paused(bool paused) {
        paused_.store(paused, std::memory_order_release);
    }

    std::atomic<int32_t> pending_buf_frames_{0};

    void apply_pending_buffer_size_non_rt() {
        const int32_t req = pending_buf_frames_.exchange(0, std::memory_order_acq_rel);
        if (req <= 0) return;
        std::unique_lock<std::mutex> lock(mu_, std::try_to_lock);
        if (lock.owns_lock() && stream_) {
            stream_->setBufferSizeInFrames(req);
        }
    }

    oboe::DataCallbackResult onAudioReady(oboe::AudioStream* stream, void* audioData, int32_t numFrames) override {
        if (!audioData || numFrames <= 0) {
            return oboe::DataCallbackResult::Continue;
        }
        const bool is_float = stream && (stream->getFormat() == oboe::AudioFormat::Float);
        const bool stopped = !running_.load(std::memory_order_acquire);
        const bool muted = paused_.load(std::memory_order_acquire) ||
                           rewind_mute_.load(std::memory_order_acquire);

        const uint32_t cseq = clear_seq_.load(std::memory_order_acquire);
        if (cseq != consumer_clear_seq_) {
            consumer_clear_seq_ = cseq;
            output_gain_ = 0.0f;
        }

        const float target_gain = muted ? 0.0f : 1.0f;
        constexpr float kFadeStep = 1.0f / static_cast<float>(kFadeFrames);

        auto write_silence = [&]() {
            if (is_float) {
                std::fill_n(static_cast<float*>(audioData), numFrames * 2, 0.0f);
            } else {
                std::fill_n(static_cast<int16_t*>(audioData), numFrames * 2, int16_t(0));
            }
        };

        if (stopped || (muted && output_gain_ <= 0.0001f)) {
            if (muted) output_gain_ = 0.0f;
            write_silence();
            return oboe::DataCallbackResult::Continue;
        }

        const size_t max_scratch = scratch_.size() / 2u;
        const size_t want = std::min(static_cast<size_t>(numFrames), max_scratch);
        size_t got = 0;
        if (!ring_.empty() && want > 0) {
            size_t r = ring_read_.load(std::memory_order_relaxed);
            const size_t w = ring_write_.load(std::memory_order_acquire);
            if (cseq != prev_cseq_sync_) {
                prev_cseq_sync_ = cseq;
                r = w;
                trim_pending_.store(false, std::memory_order_relaxed);
            } else if (trim_pending_.exchange(false, std::memory_order_acq_rel)) {
                const size_t target_r = trim_target_.load(std::memory_order_relaxed);
                const size_t avail_cur = (w - r) & kRingMask;
                const size_t avail_new = (w - target_r) & kRingMask;
                if (avail_new < avail_cur && avail_new > 0u) {
                    r = target_r;
                }
            }
            const size_t avail = (w - r) & kRingMask;
            got = std::min(want, avail);
            for (size_t i = 0; i < got; ++i) {
                scratch_[i * 2 + 0] = ring_[r * 2 + 0];
                scratch_[i * 2 + 1] = ring_[r * 2 + 1];
                r = (r + 1u) & kRingMask;
            }
            ring_read_.store(r, std::memory_order_release);
        }

        const int pano_lvl = stereo_panorama_level_.load(std::memory_order_relaxed);
        if (pano_lvl > 0 && got > 0 && !muted) {
            storm::audio::storm_apply_stereo_panorama_s16(
                scratch_.data(),
                got,
                pano_lvl,
                panorama_state_,
                static_cast<float>(sample_rate_),
                true);
        }

        if (is_float) {
            auto* fdst = static_cast<float*>(audioData);
            constexpr float kScale = 1.0f / 32768.0f;
            for (size_t i = 0; i < got; ++i) {
                output_gain_ = step_gain(output_gain_, target_gain, kFadeStep);
                const float g = kScale * output_gain_;
                fdst[i * 2 + 0] = static_cast<float>(scratch_[i * 2 + 0]) * g;
                fdst[i * 2 + 1] = static_cast<float>(scratch_[i * 2 + 1]) * g;
            }
            if (static_cast<int32_t>(got) < numFrames) {
                if (muted) output_gain_ = 0.0f;
                std::fill(fdst + got * 2, fdst + numFrames * 2, 0.0f);
            }
        } else {
            auto* dst = static_cast<int16_t*>(audioData);
            for (size_t i = 0; i < got; ++i) {
                output_gain_ = step_gain(output_gain_, target_gain, kFadeStep);
                dst[i * 2 + 0] = clamp_s16(static_cast<float>(scratch_[i * 2 + 0]) * output_gain_);
                dst[i * 2 + 1] = clamp_s16(static_cast<float>(scratch_[i * 2 + 1]) * output_gain_);
            }
            if (static_cast<int32_t>(got) < numFrames) {
                if (muted) output_gain_ = 0.0f;
                std::fill(dst + got * 2, dst + numFrames * 2, int16_t(0));
            }
        }

        if (stream && ((++callback_ticks_ & 15u) == 0u)) {
            const auto xr = stream->getXRunCount();
            if (xr) {
                const int32_t burst = stream->getFramesPerBurst();
                const int32_t cap = stream->getBufferCapacityInFrames();
                if (burst > 0 && cap > 0) {
                    const int safe = underrun_guard_.update_and_compute_frames(
                        audio_latency_ms_.load(std::memory_order_relaxed),
                        sample_rate_,
                        burst,
                        is_low_end_or_mali_,
                        xr.value());
                    const int32_t target = std::clamp(safe, std::min(burst * 2, cap), cap);
                    if (target > stream->getBufferSizeInFrames()) {
                        pending_buf_frames_.store(target, std::memory_order_release);
                    }
                }
            }
        }

        return oboe::DataCallbackResult::Continue;
    }

    void onErrorAfterClose(oboe::AudioStream* stream, oboe::Result error) override {
        (void)stream;
        (void)error;
        std::lock_guard<std::mutex> lock(mu_);
        if (!running_.load(std::memory_order_acquire)) return;
        stream_.reset();
        open_and_start_locked();
    }

private:
    size_t ring_used_approx() const {
        const size_t w = ring_write_.load(std::memory_order_relaxed);
        const size_t r = ring_read_.load(std::memory_order_acquire);
        return (w - r) & kRingMask;
    }

    void write_ring_frame_locked(int16_t l, int16_t r) {
        const size_t w = ring_write_.load(std::memory_order_relaxed);
        const size_t next_w = (w + 1u) & kRingMask;
        if (next_w == ring_read_.load(std::memory_order_acquire)) {
            return;
        }
        ring_[w * 2 + 0] = l;
        ring_[w * 2 + 1] = r;
        ring_write_.store(next_w, std::memory_order_release);
    }

    void reset_wsola_only_locked() {
        wsola_in_.clear();
        wsola_ana_pos_ = 0.0;
        wsola_primed_ = false;
        wsola_active_ = false;
    }

    void reset_ring_and_wsola_locked(float gain) {
        ring_read_.store(0, std::memory_order_release);
        ring_write_.store(0, std::memory_order_release);
        reset_wsola_only_locked();
        if (wsola_prev_tail_.size() != kWsolaHopSyn * 2u) {
            wsola_prev_tail_.assign(kWsolaHopSyn * 2u, 0.0f);
        } else {
            std::fill(wsola_prev_tail_.begin(), wsola_prev_tail_.end(), 0.0f);
        }
        exit_fade_pos_ = 0;
        exit_fade_len_ = 0;
        push_gain_ = gain;
    }

    bool open_and_start_locked() {
        if (is_mtk_) {
            oboe::OboeExtensions::setMMapEnabled(false);
        }
        auto configure_builder = [&](oboe::AudioStreamBuilder& b, oboe::AudioApi api, oboe::PerformanceMode perf) {
            b.setDirection(oboe::Direction::Output)
             ->setAudioApi(api)
             ->setPerformanceMode(perf)
             ->setSharingMode(oboe::SharingMode::Shared)
             ->setFormat(oboe::AudioFormat::I16)
             ->setChannelCount(oboe::ChannelCount::Stereo)
             ->setSampleRate(sample_rate_)
             ->setDataCallback(this)
             ->setErrorCallback(this);
        };

        oboe::AudioStreamBuilder builder;
        configure_builder(builder, oboe::AudioApi::Unspecified, oboe::PerformanceMode::LowLatency);
        oboe::Result res = builder.openStream(stream_);
        if (res != oboe::Result::OK || !stream_) {
            oboe::AudioStreamBuilder perf_none_builder;
            configure_builder(perf_none_builder, oboe::AudioApi::Unspecified, oboe::PerformanceMode::None);
            res = perf_none_builder.openStream(stream_);
        }
        // AAudio -> OpenSLES fallback
        if (res != oboe::Result::OK || !stream_) {
            oboe::AudioStreamBuilder opensl_builder;
            configure_builder(opensl_builder, oboe::AudioApi::OpenSLES, oboe::PerformanceMode::LowLatency);
            res = opensl_builder.openStream(stream_);
            if (res != oboe::Result::OK || !stream_) {
                oboe::AudioStreamBuilder opensl_safe_builder;
                configure_builder(opensl_safe_builder, oboe::AudioApi::OpenSLES, oboe::PerformanceMode::None);
                res = opensl_safe_builder.openStream(stream_);
                if (res != oboe::Result::OK || !stream_) return false;
            }
        }
        {
            const int32_t burst = stream_->getFramesPerBurst();
            const int32_t cap = stream_->getBufferCapacityInFrames();
            if (burst > 0 && cap > 0) {
                const int safe_frames = storm::audio::storm_compute_safe_oboe_buffer_frames(
                    audio_latency_ms_.load(std::memory_order_relaxed),
                    sample_rate_,
                    burst,
                    is_low_end_or_mali_,
                    0);
                const int32_t target = std::clamp(safe_frames, std::min(burst * 2, cap), cap);
                stream_->setBufferSizeInFrames(target);
            }
        }
        res = stream_->requestStart();
        if (res != oboe::Result::OK && stream_->getAudioApi() == oboe::AudioApi::AAudio) {
            stream_->close();
            stream_.reset();
            oboe::AudioStreamBuilder opensl_builder;
            configure_builder(opensl_builder, oboe::AudioApi::OpenSLES, oboe::PerformanceMode::None);
            res = opensl_builder.openStream(stream_);
            if (res != oboe::Result::OK || !stream_) return false;
            res = stream_->requestStart();
        }
        if (res != oboe::Result::OK) {
            stream_->close();
            stream_.reset();
            return false;
        }
        paused_.store(false, std::memory_order_release);
        running_.store(true, std::memory_order_release);
        return true;
    }

    void stop_locked() {
        running_.store(false, std::memory_order_release);
        if (stream_) {
            stream_->stop();
            stream_->close();
            stream_.reset();
        }
        std::lock_guard<std::mutex> rlock(ring_mu_);
        reset_ring_and_wsola_locked(1.0f);
    }

    std::mutex mu_;
    std::mutex ring_mu_;
    std::shared_ptr<oboe::AudioStream> stream_;
    std::vector<int16_t> ring_;
    std::vector<int16_t> scratch_;
    alignas(64) std::atomic<size_t> ring_read_{0};
    alignas(64) std::atomic<size_t> ring_write_{0};
    uint32_t prev_cseq_sync_ = 0;
    int sample_rate_ = 44100;

    std::vector<float> wsola_in_;
    std::vector<float> wsola_prev_tail_ = std::vector<float>(kWsolaHopSyn * 2u, 0.0f);
    std::vector<float> wsola_hann_in_;
    double wsola_ana_pos_ = 0.0;
    bool wsola_primed_ = false;
    bool wsola_active_ = false;
    int exit_fade_pos_ = 0;
    int exit_fade_len_ = 0;
    float push_gain_ = 1.0f;
    float output_gain_ = 1.0f;

    std::atomic<float> ff_mult_{1.0f};
    std::atomic<bool> running_{false};
    std::atomic<bool> paused_{false};
    std::atomic<bool> rewind_mute_{false};
    std::atomic<int> audio_latency_ms_{48};
    std::atomic<int> stereo_panorama_level_{0};
    bool is_mtk_ = false;
    bool is_low_end_or_mali_ = false;
    storm::audio::StormOboeUnderrunGuard underrun_guard_{};
    storm::audio::StormStereoPanoramaState panorama_state_{};
    uint32_t callback_ticks_ = 0;
    std::atomic<uint32_t> clear_seq_{0};
    uint32_t consumer_clear_seq_ = 0;
    std::atomic<bool> trim_pending_{false};
    std::atomic<size_t> trim_target_{0};
};

static OboeAudioEngine g_oboe;

bool android_audio_start(int sample_rate) { return g_oboe.start(sample_rate); }
void android_audio_push(const int16_t* stereo_frames, int frame_count) { g_oboe.push(stereo_frames, frame_count); }
void android_audio_pause(bool paused) { g_oboe.set_paused(paused); }
void android_audio_stop() { g_oboe.stop(); }
void android_audio_set_fast_forward(float mult) { g_oboe.set_fast_forward_mult(mult); }
void android_audio_set_rewind_mute(bool muted) { g_oboe.setRewindMute(muted); }
void android_audio_set_latency_ms(int latency_ms) { g_oboe.set_latency_ms(latency_ms); }
void android_audio_set_stereo_panorama(int level) { g_oboe.set_stereo_panorama(level); }
void android_audio_clear_ring() { g_oboe.clear_ring(); }
void android_audio_poll_xrun() { g_oboe.apply_pending_buffer_size_non_rt(); }

} // namespace storm

#endif // ANDROID
