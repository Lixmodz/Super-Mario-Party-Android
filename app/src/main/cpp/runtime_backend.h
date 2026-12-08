#pragma once

#include <cstddef>
#include <cstdint>

// Stable boundary between the Android launcher and a future, separately
// audited Nintendo Switch emulation core. No implementation is bundled yet.
#define SMP_RUNTIME_ABI_VERSION 1u

enum SmpRuntimeResult : std::int32_t {
    SMP_RUNTIME_OK = 0,
    SMP_RUNTIME_UNAVAILABLE = -1,
    SMP_RUNTIME_BAD_ABI = -2,
    SMP_RUNTIME_INVALID_REQUEST = -3,
    SMP_RUNTIME_FAILED = -4
};

struct SmpRuntimeLaunchRequestV1 {
    std::uint32_t struct_size;
    const char* content_uri;  // Borrowed only for the launch call; async backends must copy it before returning.
    void* android_surface;    // Borrowed only for the launch call; async backends must acquire their own ANativeWindow ref.
    std::uint32_t flags;
};

struct SmpRuntimeApiV1 {
    std::uint32_t abi_version;
    std::uint32_t struct_size;
    const char* (*backend_name)();
    std::int32_t (*probe)(char* message, std::size_t message_capacity);
    // May block for the lifetime of a game session. If so, request_stop must be
    // safe to call concurrently from another thread and cause launch to return.
    std::int32_t (*launch)(const SmpRuntimeLaunchRequestV1* request);
    // Must be thread-safe, non-blocking, and safe while launch() is active.
    void (*request_stop)();
};

// Future core integration must export:
// extern "C" const SmpRuntimeApiV1* smp_runtime_get_api_v1();
//
// The launcher must verify ABI version, struct size, required callbacks,
// Android ABI, and license notices before any backend can be used.
