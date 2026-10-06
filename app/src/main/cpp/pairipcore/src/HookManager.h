#pragma once
#include <jni.h>

namespace core {
    void hookTimer();
    void setupHooks();
    void patchMinecraftLogo();
    void setModuleEnabled(const char* id, bool enabled);
    bool isModuleEnabled(const char* id);
}

extern "C" {
    JNIEXPORT void JNICALL
    Java_com_fade_client_modules_manager_ModuleManager_nativeSetModuleEnabled(
            JNIEnv* env, jobject thiz, jstring moduleId, jboolean enabled);
}
