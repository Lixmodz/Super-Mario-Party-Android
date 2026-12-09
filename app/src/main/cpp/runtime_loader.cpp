#include <jni.h>
#include <dlfcn.h>
#include <cstdio>
#include <cstring>
#include "runtime_backend.h"

namespace {
using GetApiFn = const SmpRuntimeApiV1* (*)();

jstring status(JNIEnv* env, const char* message) {
    return env->NewStringUTF(message);
}
}

extern "C"
JNIEXPORT jstring JNICALL
Java_com_lixmodz_supermarioparty_MainActivity_nativeRuntimeStatus(
        JNIEnv* env, jobject /* this */) {
    // Only load the app-bundled, fixed-name backend. Never load a user-picked
    // .so as executable code from the driver-import directory.
    void* handle = dlopen("libsmpswitch_runtime.so", RTLD_NOW | RTLD_LOCAL);
    if (!handle) {
        return status(env,
            "Runtime loader: READY.\n"
            "Core backend: NOT BUNDLED (libsmpswitch_runtime.so missing).\n"
            "Game launch: UNAVAILABLE.\n"
            "The launcher is self-contained, but the Switch emulation core is not integrated yet.");
    }

    auto getApi = reinterpret_cast<GetApiFn>(
        dlsym(handle, "smp_runtime_get_api_v1"));
    if (!getApi) {
        dlclose(handle);
        return status(env,
            "Runtime loader: backend library found, but ABI entry point is missing.\n"
            "Game launch: UNAVAILABLE.");
    }

    const SmpRuntimeApiV1* api = getApi();
    if (!api || api->abi_version != SMP_RUNTIME_ABI_VERSION ||
        api->struct_size < sizeof(SmpRuntimeApiV1) ||
        !api->backend_name || !api->probe || !api->launch || !api->request_stop) {
        dlclose(handle);
        return status(env,
            "Runtime loader: backend ABI mismatch or incomplete callbacks.\n"
            "Game launch: UNAVAILABLE.");
    }

    char detail[512] = {};
    const int result = api->probe(detail, sizeof(detail));
    detail[sizeof(detail) - 1] = '\0';
    char report[1024] = {};
    std::snprintf(report, sizeof(report),
        "Runtime loader: backend discovered.\nBackend: %s\nProbe result: %d\n%s\n"
        "Launcher JNI bridge: present. Surface and document-URI access are validated only during a launch request. Game execution still requires a compatible Switch core and a backend implementing this ABI.",
        api->backend_name(), result, detail[0] ? detail : "No additional probe details.");
    dlclose(handle);
    return status(env, report);
}
