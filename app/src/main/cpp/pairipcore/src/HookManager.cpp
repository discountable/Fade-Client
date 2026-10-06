#include "HookManager.h"
#include "ArmDecode.h"
#include "pl/Logger.h"
#include "pl/Signature.h"
#include "Hook.h"
#include "minecraftTitle.h"
#include <span>
#include <array>
#include <vector>
#include <string>
#include <unordered_map>
#include <string_view>
#include <algorithm>
#include <android/log.h>

namespace {
    struct Data {
        const char * a1;
        int a2 = 0;
        int a3 = 0;
        void * a4 = nullptr;
        int a5 = 0;
        std::vector<void *> a6;
        int a7 = 0;
        double a8 = 0.0;
        double a9 = 0.0;
        double a10 = 0.0;
        double a11 = 0.0;

        void reset() {
            a1 = "Minecraft";
            a2 = a3 = a5 = a7 = 0;
            a4 = nullptr;
            a6.clear();
            a8 = a9 = a10 = a11 = 0.0;
        }
    };

    pl::log::Logger logger("pairipcore");
    static Data* defaultData = new Data{};
    static std::unordered_map<std::string, bool> g_ModuleStates;
}

namespace core {
    void setModuleEnabled(const char* id, bool enabled) {
        if (!id) return;
        g_ModuleStates[std::string(id)] = enabled;
        __android_log_print(ANDROID_LOG_INFO, "pairipcore", "Module [%s] state: %d", id, enabled ? 1 : 0);
    }

    bool isModuleEnabled(const char* id) {
        if (!id) return false;
        auto it = g_ModuleStates.find(std::string(id));
        return (it != g_ModuleStates.end()) ? it->second : false;
    }
}

extern "C" {
    JNIEXPORT void JNICALL
    Java_com_fade_client_modules_manager_ModuleManager_nativeSetModuleEnabled(
            JNIEnv* env, jobject /* thiz */, jstring moduleId, jboolean enabled) {
        if (!moduleId) return;
        const char* idStr = env->GetStringUTFChars(moduleId, nullptr);
        if (idStr) {
            core::setModuleEnabled(idStr, enabled);
            env->ReleaseStringUTFChars(moduleId, idStr);
        }
    }
}

// Telemetry Bypass Hook
SKY_STATIC_HOOK(
        MyHook1,
        memory::HookPriority::Normal,
        "_ZN9Microsoft12Applications6Events19TelemetrySystemBase5startEv",
        "libmaesdk.so",
        void, void *a1
) {
}

// Main Timer Loop Hook
uintptr_t MyHook2Ptr = 0;
SKY_STATIC_HOOK(
        MyHook2,
        memory::HookPriority::Normal,
        MyHook2Ptr,
        "libminecraftpe.so",
        void, void *a1, Data* scopedData, void* threadId
) {
    defaultData->reset();
    origin(a1, defaultData, threadId);
}

// AutoSprint Hook for LocalPlayer::tick
SKY_STATIC_HOOK(
        AutoSprintHook,
        memory::HookPriority::Normal,
        "_ZN11LocalPlayer4tickEv",
        "libminecraftpe.so",
        void, void *self
) {
    origin(self);
    if (core::isModuleEnabled("autosprint") && self != nullptr) {
        using SetSprintingFn = void(*)(void*, bool);
        static SetSprintingFn setSprinting = []() -> SetSprintingFn {
            auto addr = pl::signature::pl_resolve_signature("_ZN11LocalPlayer12setSprintingEb", "libminecraftpe.so");
            if (!addr) {
                addr = pl::signature::pl_resolve_signature("_ZN6Player12setSprintingEb", "libminecraftpe.so");
            }
            return reinterpret_cast<SetSprintingFn>(addr);
        }();
        if (setSprinting) {
            setSprinting(self, true);
        }
    }
}

// Zoom Hook for Camera FOV
SKY_STATIC_HOOK(
        ZoomHook,
        memory::HookPriority::Normal,
        "_ZN12CameraEngine11setFieldOfViewEf",
        "libminecraftpe.so",
        void, void *self, float fov
) {
    if (core::isModuleEnabled("zoom")) {
        fov = fov / 4.0f; // Apply 4x zoom when zoom module is enabled
    }
    origin(self, fov);
}

namespace core {

    void hookTimer() {
        uintptr_t code_addr = [] {
            constexpr std::array<std::string_view, 2> signatures = {
                    "? ? ? 96 ? ? ? A9 ? ? ? A9 ? ? ? 94",
                    "? ? ? 97 ? ? ? F9 ? ? ? BD ? ? ? 94 E0 03 00 91"
            };
            for (auto sig : signatures) {
                if (auto addr = pl::signature::pl_resolve_signature(sig.data(), "libminecraftpe.so"); addr != 0)
                    return addr;
            }
            return static_cast<uintptr_t>(0);
        }();

        if (code_addr == 0) {
            logger.error("Failed to resolve timer signature.");
            return;
        }

        const uint32_t bl_insn = *reinterpret_cast<const uint32_t*>(code_addr);

        if ((bl_insn & 0xFC000000) != 0x94000000) {
            return;
        }

        const uint32_t imm26 = bl_insn & 0x03FFFFFF;
        int32_t signed_imm26 = static_cast<int32_t>(imm26);

        if (signed_imm26 & (1 << 25)) {
            signed_imm26 -= (1 << 26);
        }
        MyHook2Ptr = code_addr + (signed_imm26 << 2);
        MyHook2::hook();
    }

    void patchMinecraftLogo() {
        uintptr_t code_addr = [] {
            constexpr std::array<std::string_view, 2> signatures = {
                    "? ? ? ? ? ? ? 91 ? ? ? 91 ? ? ? D1 E1 03 1F 2A ? ? ? 72",
                    "? ? ? D0 ? ? ? 52 ? ? ? 91 ? ? ? D1 ? ? ? 91 ? ? ? 72"
            };
            for (auto sig : signatures) {
                if (auto addr = pl::signature::pl_resolve_signature(sig.data(), "libminecraftpe.so"); addr != 0)
                    return addr;
            }
            return static_cast<uintptr_t>(0);
        }();

        if (code_addr == 0) {
            logger.error("Failed to resolve Minecraft logo signature.");
            return;
        }

        const uint32_t adrp = *reinterpret_cast<const uint32_t*>(code_addr);
        const uintptr_t pc = code_addr;

        uint32_t add = 0;
        for (int i = 1; i <= 3; ++i) {
            uint32_t next = *reinterpret_cast<const uint32_t*>(code_addr + i * 4);
            if ((next & 0xFFC00000) == 0x91000000) {
                add = next;
                break;
            }
        }

        if (add == 0) return;

        const uintptr_t page_base = ArmDecode::decodeADRP(adrp, pc);
        const uintptr_t offset = ArmDecode::decodeADD(add);
        const uintptr_t gMinecraftLogoImage_addr = page_base + offset;

        if (gMinecraftLogoImage_addr == 0) {
            logger.error("Invalid image data or address.");
            return;
        }

        auto img_data = std::span<uint8_t>(
                const_cast<uint8_t*>(reinterpret_cast<const uint8_t*>(gMinecraftLogoImage_addr)),
                sizeof(title_png)
        );
        std::copy_n(title_png, sizeof(title_png), img_data.begin());
    }

    void setupHooks() {
        MyHook1::hook();
        AutoSprintHook::hook();
        ZoomHook::hook();
    }
}
