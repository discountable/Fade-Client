// libfadediscord.so - JNI bridge to Discord's Social SDK (the SDK's API is C++ only; its Java part
// just initialises it). Kotlin drives everything from one thread: it calls nativeRunCallbacks()
// regularly and polls the small pieces of state below instead of receiving JNI callbacks.
#define DISCORDPP_IMPLEMENTATION
#include "discordpp.h"

#include <android/log.h>
#include <jni.h>

#include <memory>
#include <mutex>
#include <optional>
#include <string>

#define TAG "FadeDiscord"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)
#define LOGW(...) __android_log_print(ANDROID_LOG_WARN, TAG, __VA_ARGS__)

namespace {
std::mutex g_mutex;
std::shared_ptr<discordpp::Client> g_client;
uint64_t g_appId = 0;

bool g_ready = false;
bool g_needsAuth = false;
std::string g_lastError;
std::optional<std::string> g_newAccess;   // handed to Kotlin once through nativeTakeTokens
std::optional<std::string> g_newRefresh;

std::string str(JNIEnv* env, jstring s) {
    if (!s) return {};
    const char* c = env->GetStringUTFChars(s, nullptr);
    std::string out = c ? c : "";
    if (c) env->ReleaseStringUTFChars(s, c);
    return out;
}

std::optional<std::string> optStr(JNIEnv* env, jstring s) {
    if (!s) return std::nullopt;
    return str(env, s);
}

// Called inside RunCallbacks (g_mutex is held by nativeRunCallbacks).
void onToken(const std::shared_ptr<discordpp::Client>& c, discordpp::ClientResult r,
             std::string access, std::string refresh) {
    if (!r.Successful()) {
        g_lastError = "token: " + r.Error();
        g_needsAuth = true;
        LOGW("%s", g_lastError.c_str());
        return;
    }
    g_newAccess = access;
    g_newRefresh = refresh;
    c->UpdateToken(discordpp::AuthorizationTokenType::Bearer, access,
                   [c](discordpp::ClientResult) { c->Connect(); });
}
}  // namespace

extern "C" {

JNIEXPORT jboolean JNICALL
Java_com_fade_client_core_discord_DiscordNative_nativeInit(JNIEnv*, jobject, jlong appId) {
    std::lock_guard<std::mutex> lock(g_mutex);
    g_appId = static_cast<uint64_t>(appId);
    g_ready = false;
    g_needsAuth = false;
    g_lastError.clear();
    g_client = std::make_shared<discordpp::Client>();
    g_client->SetApplicationId(g_appId);
    g_client->SetStatusChangedCallback(
        [](discordpp::Client::Status status, discordpp::Client::Error error, int32_t detail) {
            g_ready = status == discordpp::Client::Status::Ready;
            if (error != discordpp::Client::Error::None) {
                g_lastError = "connection error " + std::to_string(static_cast<int>(error)) +
                              " (" + std::to_string(detail) + ")";
            }
            LOGI("status: %s", discordpp::Client::StatusToString(status).c_str());
        });
    return JNI_TRUE;
}

JNIEXPORT void JNICALL
Java_com_fade_client_core_discord_DiscordNative_nativeRunCallbacks(JNIEnv*, jobject) {
    std::lock_guard<std::mutex> lock(g_mutex);
    if (g_client) discordpp::RunCallbacks();
}

// Connect with a previously saved access token.
JNIEXPORT void JNICALL
Java_com_fade_client_core_discord_DiscordNative_nativeConnectWithToken(JNIEnv* env, jobject, jstring token) {
    std::lock_guard<std::mutex> lock(g_mutex);
    if (!g_client) return;
    auto c = g_client;
    c->UpdateToken(discordpp::AuthorizationTokenType::Bearer, str(env, token),
                   [c](discordpp::ClientResult r) {
                       if (!r.Successful()) { g_needsAuth = true; return; }
                       c->Connect();
                   });
}

// Trade a saved refresh token for a fresh access token, then connect.
JNIEXPORT void JNICALL
Java_com_fade_client_core_discord_DiscordNative_nativeRefresh(JNIEnv* env, jobject, jstring refresh) {
    std::lock_guard<std::mutex> lock(g_mutex);
    if (!g_client) return;
    auto c = g_client;
    c->RefreshToken(g_appId, str(env, refresh),
                    [c](discordpp::ClientResult r, std::string access, std::string newRefresh,
                        discordpp::AuthorizationTokenType, int32_t, std::string) {
                        onToken(c, r, access, newRefresh);
                    });
}

// Opens Discord (app or browser) so the user can approve the application.
JNIEXPORT void JNICALL
Java_com_fade_client_core_discord_DiscordNative_nativeAuthorize(JNIEnv*, jobject) {
    std::lock_guard<std::mutex> lock(g_mutex);
    if (!g_client) return;
    g_needsAuth = false;
    auto c = g_client;
    auto verifier = std::make_shared<discordpp::AuthorizationCodeVerifier>(
        c->CreateAuthorizationCodeVerifier());
    discordpp::AuthorizationArgs args;
    args.SetClientId(g_appId);
    args.SetScopes(discordpp::Client::GetDefaultPresenceScopes());
    args.SetCodeChallenge(verifier->Challenge());
    c->Authorize(args, [c, verifier](discordpp::ClientResult r, std::string code, std::string redirectUri) {
        if (!r.Successful()) {
            g_lastError = "authorize: " + r.Error();
            LOGW("%s", g_lastError.c_str());
            return;
        }
        c->GetToken(g_appId, code, verifier->Verifier(), redirectUri,
                    [c](discordpp::ClientResult tr, std::string access, std::string refresh,
                        discordpp::AuthorizationTokenType, int32_t, std::string) {
                        onToken(c, tr, access, refresh);
                    });
    });
}

JNIEXPORT jboolean JNICALL
Java_com_fade_client_core_discord_DiscordNative_nativeIsReady(JNIEnv*, jobject) {
    std::lock_guard<std::mutex> lock(g_mutex);
    return g_ready ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL
Java_com_fade_client_core_discord_DiscordNative_nativeNeedsAuth(JNIEnv*, jobject) {
    std::lock_guard<std::mutex> lock(g_mutex);
    return g_needsAuth ? JNI_TRUE : JNI_FALSE;
}

// Returns {access, refresh} once after a new login/refresh, otherwise null.
JNIEXPORT jobjectArray JNICALL
Java_com_fade_client_core_discord_DiscordNative_nativeTakeTokens(JNIEnv* env, jobject) {
    std::lock_guard<std::mutex> lock(g_mutex);
    if (!g_newAccess) return nullptr;
    jclass strCls = env->FindClass("java/lang/String");
    jobjectArray arr = env->NewObjectArray(2, strCls, nullptr);
    env->SetObjectArrayElement(arr, 0, env->NewStringUTF(g_newAccess->c_str()));
    env->SetObjectArrayElement(arr, 1, env->NewStringUTF(g_newRefresh.value_or("").c_str()));
    g_newAccess.reset();
    g_newRefresh.reset();
    return arr;
}

JNIEXPORT jstring JNICALL
Java_com_fade_client_core_discord_DiscordNative_nativeLastError(JNIEnv* env, jobject) {
    std::lock_guard<std::mutex> lock(g_mutex);
    return env->NewStringUTF(g_lastError.c_str());
}

JNIEXPORT void JNICALL
Java_com_fade_client_core_discord_DiscordNative_nativeUpdatePresence(
    JNIEnv* env, jobject, jstring details, jstring state, jlong startMs,
    jstring largeImage, jstring largeText, jstring smallImage, jstring smallText) {
    std::lock_guard<std::mutex> lock(g_mutex);
    if (!g_client || !g_ready) return;

    discordpp::Activity activity;
    activity.SetType(discordpp::ActivityTypes::Playing);
    activity.SetDetails(optStr(env, details));
    activity.SetState(optStr(env, state));

    discordpp::ActivityAssets assets;
    assets.SetLargeImage(optStr(env, largeImage));
    assets.SetLargeText(optStr(env, largeText));
    assets.SetSmallImage(optStr(env, smallImage));
    assets.SetSmallText(optStr(env, smallText));
    activity.SetAssets(assets);

    if (startMs > 0) {
        discordpp::ActivityTimestamps ts;
        ts.SetStart(static_cast<uint64_t>(startMs));
        activity.SetTimestamps(ts);
    }

    g_client->UpdateRichPresence(std::move(activity), [](discordpp::ClientResult r) {
        // Reported to Kotlin through nativeLastError so the app can show it as a toast while debugging.
        if (r.Successful()) {
            g_lastError = "presence accepted by Discord";
            LOGI("update presence: ok");
        } else {
            g_lastError = "presence rejected: " + r.Error();
            LOGW("update presence: %s", r.Error().c_str());
        }
    });
}

JNIEXPORT void JNICALL
Java_com_fade_client_core_discord_DiscordNative_nativeClearPresence(JNIEnv*, jobject) {
    std::lock_guard<std::mutex> lock(g_mutex);
    if (g_client && g_ready) g_client->ClearRichPresence();
}

JNIEXPORT void JNICALL
Java_com_fade_client_core_discord_DiscordNative_nativeShutdown(JNIEnv*, jobject) {
    std::lock_guard<std::mutex> lock(g_mutex);
    if (g_client) g_client->Disconnect();
    g_client.reset();
    g_ready = false;
}

}  // extern "C"