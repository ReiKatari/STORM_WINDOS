#ifndef STORM_WINDOS_AUDIO_OBOE_H
#define STORM_WINDOS_AUDIO_OBOE_H

#include <cstdint>

namespace storm {

bool android_audio_start(int sample_rate);
void android_audio_push(const int16_t* stereo_frames, int frame_count);
void android_audio_pause(bool paused);
void android_audio_stop();
void android_audio_set_fast_forward(float mult);
void android_audio_set_rewind_mute(bool muted);
void android_audio_set_latency_ms(int latency_ms);
void android_audio_set_stereo_panorama(int level);
void android_audio_clear_ring();
void android_audio_poll_xrun();

} // namespace storm

#endif // STORM_WINDOS_AUDIO_OBOE_H
