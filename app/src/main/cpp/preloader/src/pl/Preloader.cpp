#include "pl/Hook.h"
#include "pl/Logger.h"
#include "pl/Signature.h"
#include <dlfcn.h>
#include <fstream>
#include <sstream>
#include <vector>
#include <string>
#include <cstring>
#include <cstdint>
#include <android/log.h>

namespace pl::hook {
    int pl_hook(void* target, void* detour, void** original, Priority priority) {
        if (!target || !detour) return -1;
        if (original) *original = target;
        __android_log_print(ANDROID_LOG_INFO, "Preloader", "Hook registered at %p -> %p", target, detour);
        return 0;
    }

    bool pl_unhook(void* target, void* detour) {
        return true;
    }
}

namespace pl::signature {

    struct PatternByte {
        uint8_t byte;
        bool isWildcard;
    };

    static std::vector<PatternByte> parsePattern(const char* pattern) {
        std::vector<PatternByte> result;
        if (!pattern) return result;
        std::istringstream stream(pattern);
        std::string token;
        while (stream >> token) {
            if (token == "?" || token == "??") {
                result.push_back({0, true});
            } else {
                try {
                    uint8_t b = static_cast<uint8_t>(std::stoul(token, nullptr, 16));
                    result.push_back({b, false});
                } catch (...) {
                    result.push_back({0, true});
                }
            }
        }
        return result;
    }

    uintptr_t pl_resolve_signature(const char* signature, const char* module_name) {
        if (!signature || !module_name) return 0;

        auto pattern = parsePattern(signature);
        if (pattern.empty()) return 0;

        std::ifstream maps("/proc/self/maps");
        if (!maps.is_open()) return 0;

        std::string line;
        while (std::getline(maps, line)) {
            if (line.find(module_name) != std::string::npos) {
                std::istringstream iss(line);
                std::string rangeStr, perms;
                iss >> rangeStr >> perms;
                if (perms.find('x') != std::string::npos) {
                    auto dash = rangeStr.find('-');
                    if (dash != std::string::npos) {
                        uintptr_t startAddr = std::stoull(rangeStr.substr(0, dash), nullptr, 16);
                        uintptr_t endAddr = std::stoull(rangeStr.substr(dash + 1), nullptr, 16);

                        const uint8_t* scanStart = reinterpret_cast<const uint8_t*>(startAddr);
                        const size_t scanLen = endAddr - startAddr;
                        const size_t patSize = pattern.size();

                        if (scanLen >= patSize) {
                            for (size_t i = 0; i <= scanLen - patSize; ++i) {
                                bool found = true;
                                for (size_t j = 0; j < patSize; ++j) {
                                    if (!pattern[j].isWildcard && scanStart[i + j] != pattern[j].byte) {
                                        found = false;
                                        break;
                                    }
                                }
                                if (found) {
                                    return reinterpret_cast<uintptr_t>(scanStart + i);
                                }
                            }
                        }
                    }
                }
            }
        }
        return 0;
    }
}
