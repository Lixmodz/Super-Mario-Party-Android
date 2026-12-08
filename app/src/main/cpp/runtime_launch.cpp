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

    std::lock_guard<std::mutex> lock(runtimeMutex);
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

    ANativeWindow* window = ANativeWindow_fromSurface(env, surfaceValue);
    if (!window) {
        env->ReleaseStringUTFChars(uriValue, uri);
        return message(env, "Could not acquire Android native render window.");
    }

    SmpRuntimeLaunchRequestV1 request{};
    request.struct_size = sizeof(request);
    request.content_uri = uri;
    request.android_surface = window;
    request.flags = 0;
    const std::int32_t result = activeApi->launch(&request);
    char report[512]{};
    std::snprintf(report, sizeof(report), "Native backend: %s\nLaunch callback result: %d\nBackend remains loaded for the activity lifetime.",
                  activeApi->backend_name(), result);
    ANativeWindow_release(window);
    env->ReleaseStringUTFChars(uriValue, uri);
    return message(env, report);
}

extern "C" JNIEXPORT void JNICALL
Java_com_lixmodz_supermariaparty_MainActivity_nativeRuntimeStop(JNIEnv*, jobject) {
    std::lock_guard<std::mutex> lock(runtimeMutex);
    if (activeApi) activeApi->request_stop();
    // Keep the library loaded until process exit: an asynchronous backend may
    // still be unwinding worker threads after request_stop() returns.
}
