#ifdef ANDROID

#include <jni.h>
#include <android/log.h>
#include <android/native_window_jni.h>

#include <algorithm>
#include <atomic>
#include <chrono>
#include <cstdint>
#include <cstring>
#include <mutex>
#include <string>
#include <sys/syscall.h>
#include <unistd.h>
#include <vector>

#include "storm_windos_core.h"
#include "storm_audio_oboe.h"
#include "storm_postprocess.hpp"
#include "storm_adpf.hpp"
#include "storm_cpu_policy.hpp"
#include "storm_slang_previewer.hpp"

#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, "StormWindosJNI", __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, "StormWindosJNI", __VA_ARGS__)

namespace storm {
    bool gles_init(const std::string& custom_shader_source);
    void gles_resize(int width, int height);
    void gles_render(const uint32_t* rgba, int w, int h, int vp_x, int vp_y, int vp_w, int vp_h,
                     int display_mode, float ghosting, float cc_strength, bool grayscale, bool integer_scaling);
    void gles_set_cache_dir(const std::string& cache_dir);
    void gles_set_rotation(int rot_deg);
    void gles_destroy();
    std::string gles_get_version_string();

    bool librashader_is_available();
    std::string librashader_status();
    void librashader_set_preset(const std::string& path);

    bool vk_probe_info(std::string& out_device_name, std::string& out_device_api_ver, std::string& out_instance_api_ver);
    bool vk_probe_info(std::string& out_device_name, std::string& out_device_api_ver, std::string& out_instance_api_ver,
                       const std::string& custom_driver_path, const std::string& native_lib_dir, const std::string& tmp_dir);
    void vk_set_cache_dir(const std::string& cache_dir);
    bool vk_probe_support(std::string& device_name);
    bool vk_init(ANativeWindow* window, const std::string& custom_driver_path,
                 const std::string& hook_lib_dir = "", const std::string& tmp_lib_dir = "");
    void vk_resize(int w, int h);
    bool vk_render(const uint32_t* rgba, int w, int h, int vp_x, int vp_y, int vp_w, int vp_h,
                   int display_mode, int rotation_deg);
    void vk_destroy();
}

namespace {

std::string jstring_to_std(JNIEnv* env, jstring s) {
    if (!s) return "";
    const char* c = env->GetStringUTFChars(s, nullptr);
    if (!c) return "";
    std::string out(c);
    env->ReleaseStringUTFChars(s, c);
    return out;
}

jstring safe_new_string_utf(JNIEnv* env, const char* str) {
    return env->NewStringUTF(str ? str : "");
}

std::vector<uint32_t> g_render_scratch(2560 * 1600, 0xFF000000u);
std::mutex g_render_mu;
std::atomic<bool> g_adpf_enabled{true};
std::atomic<bool> g_pin_big_cores{true};

storm::AdpfHintSession& adpf_session() {
    static storm::AdpfHintSession inst;
    return inst;
}
thread_local pid_t t_adpf_tid = 0;
thread_local bool t_last_pinned = false;

} // namespace

namespace storm { std::string vk_last_driver_info(); }

extern "C" {

JNIEXPORT jstring JNICALL
Java_ru_stormgames_windos_NativeCore_nativeVersion(JNIEnv* env, jclass) {
    return safe_new_string_utf(env, storm_windos_version());
}

JNIEXPORT jlong JNICALL
Java_ru_stormgames_windos_NativeCore_nativeCreate(JNIEnv*, jclass) {
    return reinterpret_cast<jlong>(storm_windos_create());
}

JNIEXPORT void JNICALL
Java_ru_stormgames_windos_NativeCore_nativeDestroy(JNIEnv*, jclass, jlong handle) {
    auto* ctx = reinterpret_cast<StormWindosContext*>(handle);
    if (ctx) storm_windos_destroy(ctx);
}

JNIEXPORT void JNICALL
Java_ru_stormgames_windos_NativeCore_nativeSetDirectories(JNIEnv* env, jclass, jlong handle, jstring systemDir, jstring saveDir) {
    auto* ctx = reinterpret_cast<StormWindosContext*>(handle);
    if (!ctx) return;
    std::string sys = jstring_to_std(env, systemDir);
    std::string sav = jstring_to_std(env, saveDir);
    storm_windos_set_system_dir(ctx, sys.c_str());
    storm_windos_set_save_dir(ctx, sav.c_str());
}

JNIEXPORT void JNICALL
Java_ru_stormgames_windos_NativeCore_nativeSetOsDiskImage(JNIEnv* env, jclass, jlong handle, jstring path) {
    auto* ctx = reinterpret_cast<StormWindosContext*>(handle);
    if (!ctx) return;
    std::string p = jstring_to_std(env, path);
    storm_windos_set_os_disk_image(ctx, p.c_str());
}

JNIEXPORT void JNICALL
Java_ru_stormgames_windos_NativeCore_nativeSetBackendOverride(JNIEnv*, jclass, jlong handle, jint backend) {
    auto* ctx = reinterpret_cast<StormWindosContext*>(handle);
    if (ctx) storm_windos_set_backend_override(ctx, static_cast<int32_t>(backend));
}

JNIEXPORT void JNICALL
Java_ru_stormgames_windos_NativeCore_nativeSetVrMode(JNIEnv*, jclass, jlong handle, jint vrMode) {
    auto* ctx = reinterpret_cast<StormWindosContext*>(handle);
    if (ctx) storm_windos_set_vr_mode(ctx, static_cast<int32_t>(vrMode));
}

JNIEXPORT void JNICALL
Java_ru_stormgames_windos_NativeCore_nativeSetVrHeadTracking(JNIEnv*, jclass, jlong handle, jfloat yaw, jfloat pitch, jfloat roll) {
    auto* ctx = reinterpret_cast<StormWindosContext*>(handle);
    if (ctx) storm_windos_set_vr_head_tracking(ctx, yaw, pitch, roll);
}

JNIEXPORT void JNICALL
Java_ru_stormgames_windos_NativeCore_nativeSendSpecialKey(JNIEnv*, jclass, jlong handle, jint code) {
    auto* ctx = reinterpret_cast<StormWindosContext*>(handle);
    if (ctx) storm_windos_send_special_key(ctx, static_cast<int32_t>(code));
}

JNIEXPORT jint JNICALL
Java_ru_stormgames_windos_NativeCore_nativeGetDiskCount(JNIEnv*, jclass, jlong handle) {
    auto* ctx = reinterpret_cast<StormWindosContext*>(handle);
    return static_cast<jint>(storm_windos_get_disk_count(ctx));
}

JNIEXPORT jboolean JNICALL
Java_ru_stormgames_windos_NativeCore_nativeSwapDisk(JNIEnv*, jclass, jlong handle, jint index) {
    auto* ctx = reinterpret_cast<StormWindosContext*>(handle);
    return storm_windos_swap_disk(ctx, static_cast<int32_t>(index)) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_ru_stormgames_windos_NativeCore_nativeSetCoreOption(JNIEnv* env, jclass, jlong handle, jstring key, jstring value) {
    auto* ctx = reinterpret_cast<StormWindosContext*>(handle);
    if (!ctx) return;
    std::string k = jstring_to_std(env, key);
    std::string v = jstring_to_std(env, value);
    storm_windos_set_core_option(ctx, k.c_str(), value ? v.c_str() : nullptr);
}

JNIEXPORT void JNICALL
Java_ru_stormgames_windos_NativeCore_nativeSetCompilerMode(JNIEnv*, jclass, jlong handle, jint mode) {
    auto* ctx = reinterpret_cast<StormWindosContext*>(handle);
    storm_windos_set_compiler_mode(ctx, static_cast<int32_t>(mode));
}

JNIEXPORT jstring JNICALL
Java_ru_stormgames_windos_NativeCore_nativeGetCompilerStatsJson(JNIEnv* env, jclass, jlong handle) {
    auto* ctx = reinterpret_cast<StormWindosContext*>(handle);
    StormWindosCompilerStats st{};
    storm_windos_get_compiler_stats(ctx, &st);
    char buf[512];
    std::snprintf(buf, sizeof(buf),
        "{\"mode\":%d,\"x86Blocks\":%llu,\"x86Hits\":%llu,\"x86Misses\":%llu,"
        "\"x86CacheUsedKb\":%u,\"x86CacheCapKb\":%u,\"msxBlocks\":%llu,\"msxHits\":%llu,"
        "\"speedMhz\":%.1f,\"backend\":\"%s\"}",
        st.mode,
        static_cast<unsigned long long>(st.x86_compiled_blocks),
        static_cast<unsigned long long>(st.x86_fast_dispatch_hits),
        static_cast<unsigned long long>(st.x86_fast_dispatch_misses),
        st.x86_code_cache_used_kb,
        st.x86_code_cache_capacity_kb,
        static_cast<unsigned long long>(st.msx_superblock_compiled),
        static_cast<unsigned long long>(st.msx_superblock_hits),
        static_cast<double>(st.effective_speed_mhz),
        st.backend_name
    );
    return safe_new_string_utf(env, buf);
}

JNIEXPORT jint JNICALL
Java_ru_stormgames_windos_NativeCore_nativeDetectPlatform(JNIEnv* env, jclass, jstring path) {
    std::string p = jstring_to_std(env, path);
    return static_cast<jint>(storm_windos_detect_platform_file(p.c_str()));
}

JNIEXPORT jint JNICALL
Java_ru_stormgames_windos_NativeCore_nativeLoadGame(JNIEnv* env, jclass, jlong handle, jstring path, jint platformOverride) {
    auto* ctx = reinterpret_cast<StormWindosContext*>(handle);
    if (!ctx) return -1;
    std::string p = jstring_to_std(env, path);
    return static_cast<jint>(storm_windos_load_game(ctx, p.c_str(), static_cast<int32_t>(platformOverride)));
}

JNIEXPORT void JNICALL
Java_ru_stormgames_windos_NativeCore_nativeUnloadGame(JNIEnv*, jclass, jlong handle) {
    auto* ctx = reinterpret_cast<StormWindosContext*>(handle);
    if (ctx) storm_windos_unload_game(ctx);
}

JNIEXPORT void JNICALL
Java_ru_stormgames_windos_NativeCore_nativeReset(JNIEnv*, jclass, jlong handle) {
    auto* ctx = reinterpret_cast<StormWindosContext*>(handle);
    if (ctx) {
        storm_windos_reset(ctx);
        storm::pp_bump_frame_seq();
    }
}

JNIEXPORT jstring JNICALL
Java_ru_stormgames_windos_NativeCore_nativeGetRomInfoJson(JNIEnv* env, jclass, jlong handle) {
    auto* ctx = reinterpret_cast<StormWindosContext*>(handle);
    if (!ctx) return safe_new_string_utf(env, "{}");
    StormWindosRomInfo info{};
    storm_windos_get_rom_info(ctx, &info);
    char buf[768];
    std::snprintf(buf, sizeof(buf),
        "{\"platform\":%d,\"backend\":%d,\"title\":\"%s\",\"crc32\":%u,\"romSize\":%llu,\"core\":\"%s\",\"machine\":\"%s\"}",
        info.platform, info.backend, info.title, info.crc32,
        static_cast<unsigned long long>(info.rom_size), info.active_core, info.machine_name);
    return safe_new_string_utf(env, buf);
}

JNIEXPORT void JNICALL
Java_ru_stormgames_windos_NativeCore_nativeRunFrame(JNIEnv*, jclass, jlong handle) {
    storm::android_audio_poll_xrun();
    auto* ctx = reinterpret_cast<StormWindosContext*>(handle);
    if (!ctx) return;

    const bool want_adpf = g_adpf_enabled.load(std::memory_order_relaxed);
    const bool want_pin = g_pin_big_cores.load(std::memory_order_relaxed);
    if (want_pin != t_last_pinned) {
        storm::pin_current_thread_to_big_cores(want_pin);
        t_last_pinned = want_pin;
    }
    const pid_t cur_tid = static_cast<pid_t>(syscall(SYS_gettid));
    if (want_adpf) {
        if (t_adpf_tid != cur_tid) {
            adpf_session().begin_session(cur_tid, 16666667LL);
            t_adpf_tid = cur_tid;
        }
    } else if (t_adpf_tid != 0) {
        adpf_session().close_session();
        t_adpf_tid = 0;
    }

    const auto t0 = std::chrono::steady_clock::now();
    storm_windos_run_frame(ctx);
    const auto t1 = std::chrono::steady_clock::now();
    if (want_adpf && t_adpf_tid == cur_tid) {
        const int64_t actual_ns = std::chrono::duration_cast<std::chrono::nanoseconds>(t1 - t0).count();
        adpf_session().report_actual_duration(std::max<int64_t>(actual_ns, 500000LL));
    }

    storm::pp_bump_frame_seq();
    int16_t audio_tmp[4096 * 2];
    int32_t frames = 0;
    do {
        frames = storm_windos_read_audio(ctx, audio_tmp, 4096);
        if (frames > 0) {
            storm::android_audio_push(audio_tmp, frames);
        }
    } while (frames == 4096);
}

JNIEXPORT jfloat JNICALL
Java_ru_stormgames_windos_NativeCore_nativeGetVideoInfo(JNIEnv* env, jclass, jlong handle, jintArray outWH) {
    auto* ctx = reinterpret_cast<StormWindosContext*>(handle);
    if (!ctx) return 60.0f;
    StormWindosVideoInfo vi{};
    storm_windos_get_video_info(ctx, &vi);
    if (outWH && env->GetArrayLength(outWH) >= 2) {
        jint wh[2] = { vi.width, vi.height };
        env->SetIntArrayRegion(outWH, 0, 2, wh);
    }
    return static_cast<jfloat>(vi.fps);
}

JNIEXPORT jint JNICALL
Java_ru_stormgames_windos_NativeCore_nativeGetAudioSampleRate(JNIEnv*, jclass, jlong handle) {
    auto* ctx = reinterpret_cast<StormWindosContext*>(handle);
    if (!ctx) return 44100;
    StormWindosAudioInfo ai{};
    storm_windos_get_audio_info(ctx, &ai);
    return ai.sample_rate > 0 ? ai.sample_rate : 44100;
}

JNIEXPORT jint JNICALL
Java_ru_stormgames_windos_NativeCore_nativeCopyFrame(JNIEnv* env, jclass, jlong handle, jintArray dstPixels, jint maxPixels, jint pixelFormat) {
    auto* ctx = reinterpret_cast<StormWindosContext*>(handle);
    if (!ctx || !dstPixels || maxPixels <= 0) return 0;
    jint* ptr = env->GetIntArrayElements(dstPixels, nullptr);
    if (!ptr) return 0;
    int32_t w = 0, h = 0;
    int32_t copied = storm_windos_copy_frame(ctx, reinterpret_cast<uint32_t*>(ptr), maxPixels, pixelFormat, &w, &h);
    env->ReleaseIntArrayElements(dstPixels, ptr, 0);
    return copied;
}

JNIEXPORT jlong JNICALL
Java_ru_stormgames_windos_NativeCore_nativeGetFrameSeq(JNIEnv*, jclass, jlong handle) {
    auto* ctx = reinterpret_cast<StormWindosContext*>(handle);
    return static_cast<jlong>(storm_windos_get_frame_seq(ctx));
}

JNIEXPORT void JNICALL
Java_ru_stormgames_windos_NativeCore_nativeSetGamepadState(JNIEnv*, jclass, jlong handle, jint port, jint buttonsMask, jshort lx, jshort ly, jshort rx, jshort ry) {
    auto* ctx = reinterpret_cast<StormWindosContext*>(handle);
    if (ctx) storm_windos_set_gamepad_state(ctx, port, static_cast<uint32_t>(buttonsMask), lx, ly, rx, ry);
}

JNIEXPORT void JNICALL
Java_ru_stormgames_windos_NativeCore_nativeSendKeyEvent(JNIEnv*, jclass, jlong handle, jint retroKey, jboolean pressed, jint unicodeChar, jint modifiers) {
    auto* ctx = reinterpret_cast<StormWindosContext*>(handle);
    if (ctx) storm_windos_send_key_event(ctx, static_cast<uint32_t>(retroKey), pressed == JNI_TRUE ? 1 : 0, static_cast<uint32_t>(unicodeChar), static_cast<uint16_t>(modifiers));
}

JNIEXPORT void JNICALL
Java_ru_stormgames_windos_NativeCore_nativeSendMouseEvent(JNIEnv*, jclass, jlong handle, jint dx, jint dy, jint absX, jint absY, jboolean isAbsolute, jint buttonsMask, jint wheelDelta) {
    auto* ctx = reinterpret_cast<StormWindosContext*>(handle);
    if (ctx) storm_windos_send_mouse_event(ctx, dx, dy, absX, absY, isAbsolute == JNI_TRUE ? 1 : 0, static_cast<uint32_t>(buttonsMask), wheelDelta);
}

JNIEXPORT jbyteArray JNICALL
Java_ru_stormgames_windos_NativeCore_nativeSaveState(JNIEnv* env, jclass, jlong handle) {
    auto* ctx = reinterpret_cast<StormWindosContext*>(handle);
    if (!ctx) return nullptr;
    size_t sz = storm_windos_get_state_size(ctx);
    if (sz == 0) return nullptr;
    std::vector<uint8_t> buf(sz);
    if (!storm_windos_save_state(ctx, buf.data(), sz)) return nullptr;
    jbyteArray arr = env->NewByteArray(static_cast<jsize>(sz));
    if (arr) env->SetByteArrayRegion(arr, 0, static_cast<jsize>(sz), reinterpret_cast<const jbyte*>(buf.data()));
    return arr;
}

JNIEXPORT jboolean JNICALL
Java_ru_stormgames_windos_NativeCore_nativeLoadState(JNIEnv* env, jclass, jlong handle, jbyteArray stateData) {
    auto* ctx = reinterpret_cast<StormWindosContext*>(handle);
    if (!ctx || !stateData) return JNI_FALSE;
    jsize len = env->GetArrayLength(stateData);
    if (len <= 0) return JNI_FALSE;
    jbyte* ptr = env->GetByteArrayElements(stateData, nullptr);
    if (!ptr) return JNI_FALSE;
    int32_t ok = storm_windos_load_state(ctx, ptr, static_cast<size_t>(len));
    env->ReleaseByteArrayElements(stateData, ptr, JNI_ABORT);
    return ok ? JNI_TRUE : JNI_FALSE;
}

/* Audio */
JNIEXPORT jboolean JNICALL
Java_ru_stormgames_windos_NativeCore_nativeAudioStart(JNIEnv*, jclass, jint sampleRate) {
    return storm::android_audio_start(sampleRate) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_ru_stormgames_windos_NativeCore_nativeAudioPause(JNIEnv*, jclass, jboolean paused) {
    storm::android_audio_pause(paused == JNI_TRUE);
}

JNIEXPORT void JNICALL
Java_ru_stormgames_windos_NativeCore_nativeAudioStop(JNIEnv*, jclass) {
    storm::android_audio_stop();
}

JNIEXPORT void JNICALL
Java_ru_stormgames_windos_NativeCore_nativeAudioSetFastForward(JNIEnv*, jclass, jfloat mult) {
    storm::android_audio_set_fast_forward(static_cast<float>(mult));
}

JNIEXPORT void JNICALL
Java_ru_stormgames_windos_NativeCore_nativeSetFastForward(JNIEnv*, jclass, jlong handle, jfloat mult) {
    auto* ctx = reinterpret_cast<StormWindosContext*>(handle);
    if (ctx) storm_windos_set_fast_forward(ctx, static_cast<float>(mult));
}

JNIEXPORT void JNICALL
Java_ru_stormgames_windos_NativeCore_nativeAudioSetRewindMute(JNIEnv*, jclass, jboolean muted) {
    storm::android_audio_set_rewind_mute(muted == JNI_TRUE);
}

JNIEXPORT void JNICALL
Java_ru_stormgames_windos_NativeCore_nativeAudioClearRing(JNIEnv*, jclass) {
    storm::android_audio_clear_ring();
}

JNIEXPORT void JNICALL
Java_ru_stormgames_windos_NativeCore_nativeAudioSetLatencyMs(JNIEnv*, jclass, jint latencyMs) {
    storm::android_audio_set_latency_ms(static_cast<int>(latencyMs));
}

JNIEXPORT void JNICALL
Java_ru_stormgames_windos_NativeCore_nativeAudioSetStereoPanorama(JNIEnv*, jclass, jint level) {
    storm::android_audio_set_stereo_panorama(static_cast<int>(level));
}

/* GLES3 */
JNIEXPORT void JNICALL
Java_ru_stormgames_windos_NativeCore_nativeGlesSetCacheDir(JNIEnv* env, jclass, jstring cacheDir) {
    storm::gles_set_cache_dir(jstring_to_std(env, cacheDir));
}

JNIEXPORT jboolean JNICALL
Java_ru_stormgames_windos_NativeCore_nativeGlesInit(JNIEnv* env, jclass, jstring shaderSource) {
    return storm::gles_init(jstring_to_std(env, shaderSource)) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_ru_stormgames_windos_NativeCore_nativeGlesResize(JNIEnv*, jclass, jint width, jint height) {
    storm::gles_resize(width, height);
}

JNIEXPORT void JNICALL
Java_ru_stormgames_windos_NativeCore_nativeSetUpscale(JNIEnv*, jclass, jlong handle, jint scale, jint mode) {
    auto* ctx = reinterpret_cast<StormWindosContext*>(handle);
    if (ctx) storm_windos_set_upscale(ctx, scale, mode);
}

JNIEXPORT void JNICALL
Java_ru_stormgames_windos_NativeCore_nativeGlesRender(JNIEnv*, jclass, jlong handle, jint vpX, jint vpY, jint vpW, jint vpH, jint displayMode) {
    auto* ctx = reinterpret_cast<StormWindosContext*>(handle);
    if (!ctx) return;
    std::lock_guard<std::mutex> lock(g_render_mu);
    const bool bypass_cpu = (storm::pp_get_fsr_mode() != 0) || storm::pp_get_frame_gen();
    int32_t w = 0, h = 0;
    int32_t n = bypass_cpu
        ? storm_windos_copy_frame(ctx, g_render_scratch.data(), static_cast<int32_t>(g_render_scratch.size()), STORM_PIXEL_FORMAT_RGBA8888, &w, &h)
        : storm_windos_copy_upscaled_frame(ctx, g_render_scratch.data(), static_cast<int32_t>(g_render_scratch.size()), STORM_PIXEL_FORMAT_RGBA8888, &w, &h);
    if (n > 0 && w > 0 && h > 0) {
        storm::gles_render(g_render_scratch.data(), w, h, vpX, vpY, vpW, vpH, displayMode, 0.0f, 1.0f, false, false);
    }
}

JNIEXPORT void JNICALL
Java_ru_stormgames_windos_NativeCore_nativeGlesDestroy(JNIEnv*, jclass) {
    storm::gles_destroy();
}

JNIEXPORT jstring JNICALL
Java_ru_stormgames_windos_NativeCore_nativeGetGlesVersion(JNIEnv* env, jclass) {
    return safe_new_string_utf(env, storm::gles_get_version_string().c_str());
}

/* Librashader & PostProcess */
JNIEXPORT jboolean JNICALL
Java_ru_stormgames_windos_NativeCore_nativeIsLibrashaderAvailable(JNIEnv*, jclass) {
    return storm::librashader_is_available() ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jstring JNICALL
Java_ru_stormgames_windos_NativeCore_nativeGetLibrashaderStatus(JNIEnv* env, jclass) {
    return safe_new_string_utf(env, storm::librashader_status().c_str());
}

JNIEXPORT void JNICALL
Java_ru_stormgames_windos_NativeCore_nativeSetRetroArchShader(JNIEnv* env, jclass, jstring presetPath) {
    storm::librashader_set_preset(jstring_to_std(env, presetPath));
}

JNIEXPORT void JNICALL
Java_ru_stormgames_windos_NativeCore_nativeSetEmulationThreadTuning(JNIEnv*, jclass, jboolean adpfEnabled, jboolean pinBigCores) {
    g_adpf_enabled.store(adpfEnabled == JNI_TRUE, std::memory_order_relaxed);
    g_pin_big_cores.store(pinBigCores == JNI_TRUE, std::memory_order_relaxed);
}

JNIEXPORT jboolean JNICALL
Java_ru_stormgames_windos_NativeCore_nativeRenderSlangPresetPreview(
    JNIEnv* env, jclass,
    jintArray srcPixels, jint srcW, jint srcH,
    jstring presetPath,
    jintArray dstPixels, jint dstW, jint dstH,
    jint colorCorrectionMode) {
    if (!srcPixels || !dstPixels || srcW <= 0 || srcH <= 0 || dstW <= 0 || dstH <= 0) {
        return JNI_FALSE;
    }
    const jsize srcLen = env->GetArrayLength(srcPixels);
    const jsize dstLen = env->GetArrayLength(dstPixels);
    if (srcLen < srcW * srcH || dstLen < dstW * dstH) {
        return JNI_FALSE;
    }
    const std::string path = jstring_to_std(env, presetPath);
    if (path.empty()) return JNI_FALSE;
    jint* srcPtr = env->GetIntArrayElements(srcPixels, nullptr);
    jint* dstPtr = env->GetIntArrayElements(dstPixels, nullptr);
    bool ok = false;
    if (srcPtr && dstPtr) {
        ok = storm::StormOffscreenSlangPreviewer::instance().render(
            srcPtr, srcW, srcH, path, dstPtr, dstW, dstH, colorCorrectionMode);
    }
    if (srcPtr) env->ReleaseIntArrayElements(srcPixels, srcPtr, JNI_ABORT);
    if (dstPtr) env->ReleaseIntArrayElements(dstPixels, dstPtr, ok ? 0 : JNI_ABORT);
    return ok ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_ru_stormgames_windos_NativeCore_nativeReleaseSlangPreviewer(JNIEnv*, jclass) {
    storm::StormOffscreenSlangPreviewer::instance().release();
}

JNIEXPORT void JNICALL
Java_ru_stormgames_windos_NativeCore_nativeSetPostProcess(JNIEnv*, jclass, jint fsrMode, jfloat rcasSharpness, jint fsrQuality, jboolean frameGenEnabled) {
    auto& st = storm::post_process_state();
    st.fsr_mode.store(std::clamp(static_cast<int>(fsrMode), 0, 2), std::memory_order_relaxed);
    st.rcas_sharpness.store(std::clamp(static_cast<float>(rcasSharpness), 0.0f, 1.0f), std::memory_order_relaxed);
    st.fsr_quality.store(std::clamp(static_cast<int>(fsrQuality), 0, 3), std::memory_order_relaxed);
    st.frame_gen_enabled.store(frameGenEnabled == JNI_TRUE, std::memory_order_relaxed);
}

JNIEXPORT void JNICALL
Java_ru_stormgames_windos_NativeCore_nativeSetDepth3d(JNIEnv*, jclass, jint mode, jfloat strength) {
    auto& st = storm::post_process_state();
    st.depth_3d_mode.store(std::clamp(static_cast<int>(mode), 0, 3), std::memory_order_relaxed);
    st.depth_3d_strength.store(std::clamp(static_cast<float>(strength), 0.0f, 1.0f), std::memory_order_relaxed);
}

JNIEXPORT void JNICALL
Java_ru_stormgames_windos_NativeCore_nativeSetDepth3dTilt(JNIEnv*, jclass, jfloat tiltX, jfloat tiltY) {
    auto& st = storm::post_process_state();
    st.depth_tilt_x.store(std::clamp(static_cast<float>(tiltX), -1.0f, 1.0f), std::memory_order_relaxed);
    st.depth_tilt_y.store(std::clamp(static_cast<float>(tiltY), -1.0f, 1.0f), std::memory_order_relaxed);
}

/* Vulkan + Mali PanVK / Adreno Driver Support */
JNIEXPORT jboolean JNICALL
Java_ru_stormgames_windos_NativeCore_nativeIsVulkanSupported(JNIEnv*, jclass) {
    std::string dev;
    return storm::vk_probe_support(dev) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jstring JNICALL
Java_ru_stormgames_windos_NativeCore_nativeGetVulkanInfo(JNIEnv* env, jclass) {
    std::string dev, dev_ver, inst_ver;
    if (!storm::vk_probe_info(dev, dev_ver, inst_ver)) {
        return safe_new_string_utf(env, "|||");
    }
    return safe_new_string_utf(env, (dev + "|" + dev_ver + "|" + inst_ver + "|" + storm::vk_last_driver_info()).c_str());
}

JNIEXPORT jstring JNICALL
Java_ru_stormgames_windos_NativeCore_nativeGetVulkanInfoWithDriver(
    JNIEnv* env, jclass, jstring customDriverPath, jstring nativeLibDir, jstring tmpDir
) {
    std::string dev, dev_ver, inst_ver;
    if (!storm::vk_probe_info(
            dev, dev_ver, inst_ver,
            jstring_to_std(env, customDriverPath),
            jstring_to_std(env, nativeLibDir),
            jstring_to_std(env, tmpDir))) {
        return safe_new_string_utf(env, "|||");
    }
    return safe_new_string_utf(env, (dev + "|" + dev_ver + "|" + inst_ver + "|" + storm::vk_last_driver_info()).c_str());
}

JNIEXPORT void JNICALL
Java_ru_stormgames_windos_NativeCore_nativeVkSetCacheDir(JNIEnv* env, jclass, jstring cacheDir) {
    storm::vk_set_cache_dir(jstring_to_std(env, cacheDir));
}

JNIEXPORT jboolean JNICALL
Java_ru_stormgames_windos_NativeCore_nativeVkInit(JNIEnv* env, jclass, jobject surface, jstring customDriverPath, jstring hookLibDir, jstring tmpLibDir) {
    if (!surface) return JNI_FALSE;
    ANativeWindow* win = ANativeWindow_fromSurface(env, surface);
    if (!win) return JNI_FALSE;
    bool ok = storm::vk_init(
        win,
        jstring_to_std(env, customDriverPath),
        jstring_to_std(env, hookLibDir),
        jstring_to_std(env, tmpLibDir)
    );
    ANativeWindow_release(win);
    return ok ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_ru_stormgames_windos_NativeCore_nativeVkResize(JNIEnv*, jclass, jint width, jint height) {
    storm::vk_resize(width, height);
}

JNIEXPORT jboolean JNICALL
Java_ru_stormgames_windos_NativeCore_nativeVkRender(JNIEnv*, jclass, jlong handle, jint vpX, jint vpY, jint vpW, jint vpH, jint displayMode, jint rotDeg) {
    auto* ctx = reinterpret_cast<StormWindosContext*>(handle);
    if (!ctx) return JNI_FALSE;
    std::lock_guard<std::mutex> lock(g_render_mu);
    const bool bypass_cpu = (storm::pp_get_fsr_mode() != 0) || storm::pp_get_frame_gen();
    int32_t w = 0, h = 0;
    int32_t n = bypass_cpu
        ? storm_windos_copy_frame(ctx, g_render_scratch.data(), static_cast<int32_t>(g_render_scratch.size()), STORM_PIXEL_FORMAT_RGBA8888, &w, &h)
        : storm_windos_copy_upscaled_frame(ctx, g_render_scratch.data(), static_cast<int32_t>(g_render_scratch.size()), STORM_PIXEL_FORMAT_RGBA8888, &w, &h);
    if (n > 0 && w > 0 && h > 0) {
        return storm::vk_render(g_render_scratch.data(), w, h, vpX, vpY, vpW, vpH, displayMode, rotDeg) ? JNI_TRUE : JNI_FALSE;
    }
    return JNI_TRUE;
}

JNIEXPORT void JNICALL
Java_ru_stormgames_windos_NativeCore_nativeVkDestroy(JNIEnv*, jclass) {
    storm::vk_destroy();
}


static std::string b2_netplay_jstr(JNIEnv* env, jstring s) {
    if (!s) return "";
    const char* c = env->GetStringUTFChars(s, nullptr);
    if (!c) return "";
    std::string out(c);
    env->ReleaseStringUTFChars(s, c);
    return out;
}

JNIEXPORT jint JNICALL
Java_ru_stormgames_windos_NativeCore_nativeNetplayStartLocal(JNIEnv* env, jclass, jlong handle, jstring gameTitle) {
    auto* ctx = reinterpret_cast<StormWindosContext*>(handle);
    std::string gt = b2_netplay_jstr(env, gameTitle);
    return static_cast<jint>(storm_windos_netplay_start_local(ctx, gt.c_str()));
}

JNIEXPORT jint JNICALL
Java_ru_stormgames_windos_NativeCore_nativeNetplayStartLanHost(JNIEnv* env, jclass, jlong handle, jstring gameTitle, jstring roomName, jint tcpPort) {
    auto* ctx = reinterpret_cast<StormWindosContext*>(handle);
    std::string gt = b2_netplay_jstr(env, gameTitle);
    std::string rn = b2_netplay_jstr(env, roomName);
    return static_cast<jint>(storm_windos_netplay_start_lan_host(ctx, gt.c_str(), rn.c_str(), static_cast<uint16_t>(tcpPort)));
}

JNIEXPORT jint JNICALL
Java_ru_stormgames_windos_NativeCore_nativeNetplayStartLanClient(JNIEnv* env, jclass, jlong handle, jstring hostIp, jint tcpPort) {
    auto* ctx = reinterpret_cast<StormWindosContext*>(handle);
    std::string ip = b2_netplay_jstr(env, hostIp);
    return static_cast<jint>(storm_windos_netplay_start_lan_client(ctx, ip.c_str(), static_cast<uint16_t>(tcpPort)));
}

JNIEXPORT jint JNICALL
Java_ru_stormgames_windos_NativeCore_nativeNetplayStartInternet(JNIEnv* env, jclass, jlong handle, jint mode, jstring roomCode, jint playerSlot, jstring gameTitle) {
    auto* ctx = reinterpret_cast<StormWindosContext*>(handle);
    std::string rc = b2_netplay_jstr(env, roomCode);
    std::string gt = b2_netplay_jstr(env, gameTitle);
    return static_cast<jint>(storm_windos_netplay_start_internet(ctx, static_cast<int>(mode), rc.c_str(),
                                                            static_cast<int>(playerSlot), gt.c_str(), nullptr, nullptr));
}

JNIEXPORT jobjectArray JNICALL
Java_ru_stormgames_windos_NativeCore_nativeNetplayDiscoverLan(JNIEnv* env, jclass, jint timeoutMs) {
    StormNetplayLanRoom rooms[16]{};
    int n = storm_windos_netplay_discover_lan(rooms, 16, static_cast<int>(timeoutMs));
    if (n < 0) n = 0;
    jclass strCls = env->FindClass("java/lang/String");
    if (!strCls || env->ExceptionCheck()) {
        if (env->ExceptionCheck()) env->ExceptionClear();
        return nullptr;
    }
    jobjectArray arr = env->NewObjectArray(n, strCls, nullptr);
    if (!arr || env->ExceptionCheck()) {
        if (env->ExceptionCheck()) env->ExceptionClear();
        return nullptr;
    }
    for (int i = 0; i < n; ++i) {
        char line[512]{};
        std::snprintf(line, sizeof(line), "%s|%u|%s|%s|%s|%d",
                      rooms[i].host_ip, static_cast<unsigned>(rooms[i].port),
                      rooms[i].room_name, rooms[i].emulator, rooms[i].game_title, rooms[i].player_count);
        jstring js = safe_new_string_utf(env, line);
        if (js) {
            env->SetObjectArrayElement(arr, i, js);
            env->DeleteLocalRef(js);
        }
    }
    return arr;
}

JNIEXPORT jint JNICALL
Java_ru_stormgames_windos_NativeCore_nativeNetplayPushRelayPacket(JNIEnv* env, jclass, jlong handle, jint frame, jint channel,
                               jint playerSlot, jint flags, jbyteArray payload) {
    auto* ctx = reinterpret_cast<StormWindosContext*>(handle);
    jbyte* ptr = nullptr;
    jsize len = 0;
    if (payload) {
        len = env->GetArrayLength(payload);
        if (len > 0) {
            ptr = env->GetByteArrayElements(payload, nullptr);
            if (!ptr) return -1;
        }
    }
    int rc = storm_windos_netplay_push_relay_packet(ctx, static_cast<uint32_t>(frame), static_cast<uint16_t>(channel),
                                             static_cast<uint8_t>(playerSlot), static_cast<uint8_t>(flags),
                                             reinterpret_cast<const uint8_t*>(ptr),
                                             static_cast<uint16_t>(len > 0 ? len : 0));
    if (ptr) env->ReleaseByteArrayElements(payload, ptr, JNI_ABORT);
    return static_cast<jint>(rc);
}

JNIEXPORT jstring JNICALL
Java_ru_stormgames_windos_NativeCore_nativeNetplayGetStatus(JNIEnv* env, jclass, jlong handle) {
    auto* ctx = reinterpret_cast<StormWindosContext*>(handle);
    StormNetplayStatus st{};
    if (storm_windos_netplay_get_status(ctx, &st) != 0) return safe_new_string_utf(env, "");
    char buf[384]{};
    std::snprintf(buf, sizeof(buf), "%d|%d|%d|%d|%d|%d|%llu|%llu|%s|%s",
                  st.mode, st.active, st.connected, st.player_slot, st.player_count, st.ping_ms,
                  static_cast<unsigned long long>(st.tx_packets),
                  static_cast<unsigned long long>(st.rx_packets),
                  st.room_code, st.status_text);
    return safe_new_string_utf(env, buf);
}

JNIEXPORT void JNICALL
Java_ru_stormgames_windos_NativeCore_nativeNetplayStop(JNIEnv*, jclass, jlong handle) {
    auto* ctx = reinterpret_cast<StormWindosContext*>(handle);
    storm_windos_netplay_stop(ctx);
}

} // extern "C"

#endif
