#pragma once
#include <android/log.h>
#include <string>

namespace pl::log {
    class Logger {
        std::string mTag;
    public:
        explicit Logger(const char* tag) : mTag(tag ? tag : "Preloader") {}

        void error(const char* msg) {
            __android_log_print(ANDROID_LOG_ERROR, mTag.c_str(), "%s", msg);
        }
        void info(const char* msg) {
            __android_log_print(ANDROID_LOG_INFO, mTag.c_str(), "%s", msg);
        }
        void warn(const char* msg) {
            __android_log_print(ANDROID_LOG_WARN, mTag.c_str(), "%s", msg);
        }
    };
}
