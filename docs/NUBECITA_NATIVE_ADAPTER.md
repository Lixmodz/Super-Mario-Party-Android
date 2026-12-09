# NUBECITA Native backend integration foundation

Status: engineering foundation only; not a game-running implementation.

## Source candidate reviewed

The companion repository `Lixmodz/Nube-native` contains an Android ARM64 host/launcher and a per-title native host library (`libnxhost_<title ID>.so`) with a documented game-pack preparation pipeline. It is a separate application architecture, not a ready-made drop-in plugin for this repository's `SmpRuntimeApiV1`.

The source README describes its current graphics path as replaying NVN clears/copies/presents through Vulkan; it explicitly says draws are not yet on Vulkan. Therefore it must not be advertised as full native execution or full GPU compatibility.

## Integration decision

Do not rename/copy its libraries into `libsmpswitch_runtime.so`. That would be ABI-incorrect and would fail to supply the existing loader callbacks. Integrate at source level and pin a reviewed revision.

## Adapter boundary

The adapter must own and implement these responsibilities before it can be enabled:

1. **Content/document** — receive Android SAF URI and persist/read access; never assume a filesystem path.
2. **Pack/preparation** — invoke the documented pack pipeline on user-owned dumps, surface progress/cancel/errors, and store per-title output in app-private storage.
3. **Host selection** — resolve the matching per-title host library/profile; validate architecture and ABI before loading.
4. **Window/session** — acquire/release an `ANativeWindow` reference, lifecycle and stop synchronization.
5. **Input/audio** — route Android gamepad/touch/motion and audio session lifecycle.
6. **Graphics** — expose honest capability checks; do not label clear/copy replay as complete NVN draw translation.
7. **Packaging/licensing** — pin exact upstream commit, include its notices and applicable license/source obligations, and make the native libraries part of reproducible CI.

## Gate before UI says “Native available”

- ABI and exported symbols verified for arm64-v8a.
- JNI/adapter tests cover missing library, unsupported title, invalid pack, surface recreation, stop while running, and document permission loss.
- CI produces a single APK and inspects its contents (not a stub artifact).
- Device validation records launch result, renderer capabilities, and logs on a physical ARM64/Vulkan device.

## Current status

The main app still has its experimental `smp_runtime_get_api_v1` loader contract. No compatible NUBECITA adapter has been implemented or bundled yet. This document records the verified integration boundary and prevents accidental false-positive integration by library renaming.
