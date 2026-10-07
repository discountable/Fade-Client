// libfadegame.so - counts the frames the game really renders by hooking eglSwapBuffers.
// Kotlin samples nativeFrameCount() twice a second and turns the difference into FPS.
#include <EGL/egl.h>
#include <android/log.h>
#include <jni.h>
#include <atomic>
#include <cstdint>

#include "shadowhook.h"

#define TAG "FadeGame"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)

namespace {
using SwapFn = EGLBoolean (*)(EGLDisplay, EGLSurface);

std::atomic<uint64_t> g_frames{0};
SwapFn g_origSwap = nullptr;
void* g_stub = nullptr;

EGLBoolean proxySwap(EGLDisplay display, EGLSurface surface) {
    g_frames.fetch_add(1, std::memory_order_relaxed);
    return g_origSwap ? g_origSwap(display, surface) : EGL_FALSE;
}
}  // namespace

extern "C" {

JNIEXPORT jboolean JNICALL
Java_com_fade_client_core_game_GameNative_nativeInstallFpsHook(JNIEnv*, jclass) {
    if (g_stub) return JNI_TRUE;
    if (shadowhook_init(SHADOWHOOK_MODE_UNIQUE, false) != 0) {
        LOGE("shadowhook_init failed");
        return JNI_FALSE;
    }
    g_stub = shadowhook_hook_sym_name("libEGL.so", "eglSwapBuffers",
                                      reinterpret_cast<void*>(proxySwap),
                                      reinterpret_cast<void**>(&g_origSwap));
    if (!g_stub) {
        LOGE("could not hook eglSwapBuffers (errno %d)", shadowhook_get_errno());
        return JNI_FALSE;
    }
    LOGI("eglSwapBuffers hooked");
    return JNI_TRUE;
}

JNIEXPORT jlong JNICALL
Java_com_fade_client_core_game_GameNative_nativeFrameCount(JNIEnv*, jclass) {
    return static_cast<jlong>(g_frames.load(std::memory_order_relaxed));
}

}  // extern "C"
