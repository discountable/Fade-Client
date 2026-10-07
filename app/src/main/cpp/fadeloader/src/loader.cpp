// libfadeloader.so
//
// Minecraft's MainActivity extends GameActivity. GameActivity reads the library named in the
// activity's `android.app.lib_name` meta-data ("fadeloader"), finds it through the class loader
// and calls its exported `GameActivity_onCreate`.
//
// In the real game that symbol lives in libminecraftpe.so. Fade extracts and loads the game's
// libraries itself (see GameLoader.kt), so this tiny library only has to forward the call to the
// copy of libminecraftpe.so that is already loaded in this process.
#include <android/log.h>
#include <dlfcn.h>
#include <jni.h>
#include <cstddef>
#include <string>

#define TAG "FadeLoader"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)

namespace {
std::string g_gameLibPath;

using OnCreateFn = void (*)(void*, void*, size_t);

OnCreateFn resolveTarget() {
    void* handle = nullptr;
    if (!g_gameLibPath.empty()) handle = dlopen(g_gameLibPath.c_str(), RTLD_NOW | RTLD_NOLOAD);
    if (!handle) handle = dlopen("libminecraftpe.so", RTLD_NOW | RTLD_NOLOAD);
    if (!handle) {
        LOGE("libminecraftpe.so is not loaded: %s", dlerror());
        return nullptr;
    }
    void* sym = dlsym(handle, "GameActivity_onCreate");
    if (!sym) {
        LOGE("GameActivity_onCreate not found in libminecraftpe.so: %s", dlerror());
        return nullptr;
    }
    LOGI("Forwarding GameActivity_onCreate to libminecraftpe.so");
    return reinterpret_cast<OnCreateFn>(sym);
}
}  // namespace

extern "C" {

__attribute__((visibility("default")))
void GameActivity_onCreate(void* activity, void* savedState, size_t savedStateSize) {
    static OnCreateFn target = resolveTarget();
    if (target) target(activity, savedState, savedStateSize);
}

// Optional: lets Kotlin hand over the exact path of the game's library (more reliable than soname lookup).
JNIEXPORT void JNICALL
Java_com_fade_client_core_game_GameNative_nativeSetGameLibPath(JNIEnv* env, jclass, jstring path) {
    if (!path) return;
    const char* chars = env->GetStringUTFChars(path, nullptr);
    if (chars) {
        g_gameLibPath = chars;
        env->ReleaseStringUTFChars(path, chars);
    }
}

}  // extern "C"
