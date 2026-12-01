#ifdef ANDROID

#include <oboe/Oboe.h>
#include "storm_windos_core.h"
#include <algorithm>
#include <atomic>
#include <cstdint>
#include <cstring>
#include <mutex>
#include <vector>

namespace storm {

class OboeAudioEngine : public oboe::AudioStreamDataCallback, public oboe::AudioStreamErrorCallback {
public:
    static constexpr size_t kRingCapacityFrames = 16384;

    bool start(int sample_rate = 44100) {
        std::lock_guard<std::mutex> lock(mu_);
        stop_locked();
        sample_rate_ = std::clamp(sample_rate, 8000, 96000);
        ring_.assign(kRingCapacityFrames * 2, 0);
        ring_read_ = 0;
        ring_write_ = 0;
        ring_count_ = 0;
        return open_and_start_locked();
    }

    void push(const int16_t* stereo_frames, int frame_count) {
        if (!stereo_frames || frame_count <= 0) return;
        std::lock_guard<std::mutex> lock(ring_mu_);
        if (ring_.empty()) return;
        size_t n = static_cast<size_t>(frame_count);
        if (n >= kRingCapacityFrames) {
            stereo_frames += (n - kRingCapacityFrames) * 2;
            n = kRingCapacityFrames;
        }
        while (ring_count_ + n > kRingCapacityFrames) {
            size_t drop = (ring_count_ + n) - kRingCapacityFrames;
            ring_read_ = (ring_read_ + drop) % kRingCapacityFrames;
            ring_count_ -= drop;
        }
        for (size_t i = 0; i < n; ++i) {
            ring_[ring_write_ * 2] = stereo_frames[i * 2];
            ring_[ring_write_ * 2 + 1] = stereo_frames[i * 2 + 1];
            ring_write_ = (ring_write_ + 1) % kRingCapacityFrames;
        }
        ring_count_ += n;
    }

    void stop() {
        std::lock_guard<std::mutex> lock(mu_);
        stop_locked();
    }

    void set_paused(bool paused) {
        paused_.store(paused, std::memory_order_release);
    }

    oboe::DataCallbackResult onAudioReady(oboe::AudioStream* stream, void* audioData, int32_t numFrames) override {
        (void)stream;
        auto* dst = static_cast<int16_t*>(audioData);
        if (!running_.load(std::memory_order_acquire) || paused_.load(std::memory_order_acquire) || numFrames <= 0) {
            if (numFrames > 0) std::fill_n(dst, numFrames * 2, int16_t(0));
            return oboe::DataCallbackResult::Continue;
        }
        size_t got = 0;
        {
            std::lock_guard<std::mutex> lock(ring_mu_);
            size_t want = static_cast<size_t>(numFrames);
            got = std::min(want, ring_count_);
            for (size_t i = 0; i < got; ++i) {
                dst[i * 2] = ring_[ring_read_ * 2];
                dst[i * 2 + 1] = ring_[ring_read_ * 2 + 1];
                ring_read_ = (ring_read_ + 1) % kRingCapacityFrames;
            }
            ring_count_ -= got;
        }
        if (static_cast<int32_t>(got) < numFrames) {
            std::fill(dst + got * 2, dst + numFrames * 2, int16_t(0));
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
    bool open_and_start_locked() {
        oboe::AudioStreamBuilder builder;
        builder.setDirection(oboe::Direction::Output)
               ->setPerformanceMode(oboe::PerformanceMode::LowLatency)
               ->setSharingMode(oboe::SharingMode::Shared)
               ->setFormat(oboe::AudioFormat::I16)
               ->setChannelCount(oboe::ChannelCount::Stereo)
               ->setSampleRate(sample_rate_)
               ->setDataCallback(this)
               ->setErrorCallback(this);

        oboe::Result res = builder.openStream(stream_);
        if (res != oboe::Result::OK || !stream_) {
            builder.setPerformanceMode(oboe::PerformanceMode::None);
            res = builder.openStream(stream_);
            if (res != oboe::Result::OK || !stream_) return false;
        }
        res = stream_->requestStart();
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
        ring_read_ = 0;
        ring_write_ = 0;
        ring_count_ = 0;
    }

    std::mutex mu_;
    std::mutex ring_mu_;
    std::shared_ptr<oboe::AudioStream> stream_;
    std::vector<int16_t> ring_;
    size_t ring_read_ = 0;
    size_t ring_write_ = 0;
    size_t ring_count_ = 0;
    int sample_rate_ = 44100;
    std::atomic<bool> running_{false};
    std::atomic<bool> paused_{false};
};

static OboeAudioEngine g_oboe;

bool android_audio_start(int sample_rate) { return g_oboe.start(sample_rate); }
void android_audio_push(const int16_t* stereo_frames, int frame_count) { g_oboe.push(stereo_frames, frame_count); }
void android_audio_pause(bool paused) { g_oboe.set_paused(paused); }
void android_audio_stop() { g_oboe.stop(); }

} // namespace storm

#endif // ANDROID
