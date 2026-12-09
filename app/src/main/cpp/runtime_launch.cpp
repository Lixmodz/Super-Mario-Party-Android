#include <jni.h>
#include <android/native_window_jni.h>
#include <dlfcn.h>
#include <cstdio>
#include <cstring>
#include <mutex>
#include "runtime_backend.h"

namespace {
using GetApiFn = const SmpRuntimeApiV1* (*)();
std::mutex runtimeMutex;
void* activeHandle = nullptr;
const SmpRuntimeApiV1* activeApi = nullptr;
bool launchInProgress = false;

jstring message(JNIEnv* env, const char* value) {
    return env->NewStringUTF(value);
}

const SmpRuntimeApiV1* resolveApi(void* handle) {
    auto getApi = reinterpret_cast<GetApiFn>(dlsym(handle, "smp_runtime_get_api_v1"));
    if (!getApi) return nullptr;
    const auto* api = getApi();
    if (!api || api->abi_version != SMP_RUNTIME_ABI_VERSION ||
        api->struct_size < sizeof(SmpRuntimeApiV1) || !api->backend_name ||
        !api->probe || !api->launch || !api->request_stop) return nullptr;
    return api;
}
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_lixmodz_supermariaparty_MainActivity_nativeRuntimeLaunch(
        JNIEnv* env, jobject, jstring uriValue, jobject surfaceValue) {
    if (!uriValue || !surfaceValue) return message(env, "Launch request is missing the NSP URI or render surface.");
    const char* uri = env->GetStringUTFChars(uriValue, nullptr);
    if (!uri) return message(env, "Could not read selected NSP URI.");
    if (std::strncmp(uri, "content://", 10) != 0) {
        env->ReleaseStringUTFChars(uriValue, uri);
        return message(env, "Only Android content document URIs are accepted.");
    }

    const SmpRuntimeApiV1* api = nullptr;
    {
        std::lock_guard<std::mutex> lock(runtimeMutex);
        if (launchInProgress) {
            env->ReleaseStringUTFChars(uriValue, uri);
            return message(env, "A game session is already running.");
        }
        if (!activeHandle) {
            activeHandle = dlopen("libsmpswitch_runtime.so", RTLD_NOW | RTLD_LOCAL);
            if (!activeHandle) {
                env->ReleaseStringUTFChars(uriValue, uri);
                return message(env, "Built-in Switch core is not bundled. External emulator handoff is disabled. Game launch unavailable.");
            }
            activeApi = resolveApi(activeHandle);
            if (!activeApi) {
                dlclose(activeHandle);
                activeHandle = nullptr;
                env->ReleaseStringUTFChars(uriValue, uri);
                return message(env, "Bundled runtime failed ABI validation. Launch stopped.");
            }
        }
        api = activeApi;
    }

    // Probe on every session: a backend can be present but lack a prepared
    // title pack, required files, or a usable device renderer. Never enter its
    // launch callback when its readiness check fails.
    char probeDetail[512]{};
    const std::int32_t probeResult = api->probe(probeDetail, sizeof(probeDetail));
    probeDetail[sizeof(probeDetail) - 1] = '\\0';
    if (probeResult != SMP_RUNTIME_OK) {
        char report[768]{};
        std::snprintf(report, sizeof(report),
            "Backend %s is installed but not ready (probe=%d).\\n%s",
            api->backend_name(), probeResult,
            probeDetail[0] ? probeDetail : "Backend supplied no readiness details.");
        env->ReleaseStringUTFChars(uriValue, uri);
        return message(env, report);
    }

    {
        std::lock_guard<std::mutex> lock(runtimeMutex);
        if (launchInProgress) {
            env->ReleaseStringUTFChars(uriValue, uri);
            return message(env, "A game session is already running.");
        }
        launchInProgress = true;
    }

    ANativeWindow* window = ANativeWindow_fromSurface(env, surfaceValue);
    if (!window) {
        {
            std::lock_guard<std::mutex> lock(runtimeMutex);
            launchInProgress = false;
        }
        env->ReleaseStringUTFChars(uriValue, uri);
        return message(env, "Could not acquire Android native render window.");
    }

    SmpRuntimeLaunchRequestV1 request{};
    request.struct_size = sizeof(request);
    request.content_uri = uri;
    request.android_surface = window;
    request.flags = 0;

    // Do not hold runtimeMutex while entering the core. A synchronous game
    // loop must remain stoppable from nativeRuntimeStop on another thread.
    const std::int32_t result = api->launch(&request);
    char report[512]{};
    std::snprintf(report, sizeof(report), "Native backend: %s\nLaunch callback result: %d",
                  api->backend_name(), result);
    ANativeWindow_release(window);
    env->ReleaseStringUTFChars(uriValue, uri);
    {
        std::lock_guard<std::mutex> lock(runtimeMutex);
        launchInProgress = false;
    }
    return message(env, report);
}

extern "C" JNIEXPORT void JNICALL
Java_com_lixmodz_supermariaparty_MainActivity_nativeRuntimeStop(JNIEnv*, jobject) {
    const SmpRuntimeApiV1* api = nullptr;
    {
        std::lock_guard<std::mutex> lock(runtimeMutex);
        api = activeApi;
    }
    // request_stop must be thread-safe and callable while launch() is running.
    if (api) api->request_stop();
    // Keep the library loaded until process exit so in-flight callbacks remain valid.
}
