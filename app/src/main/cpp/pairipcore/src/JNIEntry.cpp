#include <jni.h>
#include "HookManager.h"

extern "C" void ExecuteProgram(void);

extern "C" jint JNICALL
JNI_OnLoad(JavaVM *vm, void *reserved) {
    ExecuteProgram();
    return JNI_VERSION_1_6;
}
