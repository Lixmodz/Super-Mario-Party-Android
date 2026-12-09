# NUBECITA ↔ Nube-native integration boundary

Status: integration research; no runtime is bundled by this file.

## Verified host ABI

The Android host build in Nube-native produces `libnxhost_<titleID>.so` (or `libnxhost.so` with `NX_GENERIC_HOST`). Its exported launcher surface includes:

- `nxhost_main(argc, argv)`: synchronous guest entry, called on a dedicated native thread with an 8 MiB stack.
- `nxhost_set_window(ANativeWindow*)`: pass the current Android Surface window; update on surface lifecycle changes and pass NULL on destruction.
- Vulkan readiness/self-test and input/overlay APIs are separate exported functions.
- The host's Android JNI registration defaults to `dev/nxnative/NxHost`; it is not the NUBECITA package's JNI bridge.

## Why it cannot be wired to the current launch callback yet

NUBECITA's current `SmpRuntimeApiV1` hands the backend a `content://` URI and an Android surface. Nube-native's `nxhost_main` expects argv where argv[1] is a **prepared pack directory**, followed optionally by module names and `-- game arguments`. It does not accept a document URI as argv[1], and the NUP/pack preparation pipeline is separate from host startup.

Passing the selected NSP URI as argv[1], or renaming `libnxhost_<titleID>.so` to `libsmpswitch_runtime.so`, would be invalid and can crash or fail to load modules.

## Required integration sequence

1. Use Android's SAF permission to stream the selected content URI into NUBECITA-owned storage (never assume the URI is a filesystem path).
2. Run/port the Nube-native pack/import preparation pipeline and validate the output pack directory, module manifest, profile, and any title-specific requirements.
3. Build the ARM64 host for the selected supported title/profile with the NDK, API 33+, and Nube-native's own CMake project; preserve all notices and the LSFG GPL-3.0-or-later licensing choice.
4. Implement a dedicated adapter that owns the host library for the entire session, forwards every Surface lifecycle update to `nxhost_set_window`, invokes `nxhost_main` with the prepared pack directory on a dedicated 8 MiB-stack thread, and connects input/lifecycle/audio callbacks.
5. Add an end-to-end build and device test. Until those pass, show Native as unavailable rather than launching a stub.

## Current compatibility verdict

- ARM64 Android host: present upstream.
- Vulkan replay: present upstream, but upstream documents that draw calls are not yet fully replayed; do not claim broad game compatibility.
- Direct NSP URI → host launch: **not supported by the current interfaces**.
- NUBECITA ABI adapter / APK containing this host: **not implemented or validated**.
