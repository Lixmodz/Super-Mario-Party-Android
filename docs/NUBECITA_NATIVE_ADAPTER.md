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


## Stage 25 — JNI lifecycle and thread audit (2026-12-09)

Reviewed `runtime_host_adapter.cpp` and the Activity's SurfaceHolder/lifecycle wiring on branch `native-runtime-adapter-foundation`.

### Confirmed behavior

- The host entrypoint runs synchronously on a dedicated pthread with an 8 MiB stack; the pack-directory argv storage remains process-owned.
- Activity forwards SurfaceHolder create/destroy and Android start/resume/pause/stop events to JNI.
- The Activity's `onDestroy` detaches the window and calls `nativeRuntimeStop()`, but the native-host adapter currently has no corresponding join/reap/stop implementation visible in this file.
- Host completion records an exit code and finished flag, but the Activity's launch status does not poll/report that exit code.

### Blocking integration issues (not silently marked fixed)

1. No explicit native-host shutdown/join path: a completed pthread remains joinable, and the adapter intentionally keeps the shared library loaded for process lifetime. Repeated sessions are rejected until process restart.
2. The host lifecycle callback receives integer values 0–5, while the Activity currently sends 0, 1, 2, 3 from pause/stop/start/resume. The semantic mapping must be verified against the pinned upstream ABI rather than inferred from Android callback names.
3. Surface and lifecycle callbacks are invoked while `hostMutex` is held. This couples host callback latency/reentrancy to state synchronization and can deadlock if a callback waits on code that needs this mutex. Refactor requires a documented callback-thread contract and serialization policy.
4. If surface acquisition fails after `dlopen` and symbol resolution, the adapter returns without resetting the loaded state. Similarly, pthread creation failure leaves the loaded host resident. These are recoverability/resource-cleanup gaps.
5. No device-level test proves surface recreation, host exit, pause/resume behavior, or stop while running.

### Gate

Do not advertise the session lifecycle as production-safe until upstream event constants are confirmed, callbacks are serialized without holding the state mutex, failed-start cleanup is transactional, and a join/reap strategy is tested. No gameplay/runtime completeness claim is made by this audit.


## Stage 26 — Upstream packaging and license boundary

Reviewed the pinned companion repository's Android integration notes at commit `663e598b3c9381410eae6ba66be1afe7dbf587ce`.

- The upstream Android README identifies nxnative as MIT, but explicitly states that its default Android build includes the LSFG component under GPL-3.0-or-later and therefore the resulting APK is GPL-3.0-or-later as a whole.
- Upstream documents `-PnxLsfg=false` as a build without that component. This is a build configuration option, not proof that every transitive dependency or copied source is license-compatible; notices and source obligations still require a complete audit.
- The current Super-Mario-Party-Android CI builds its own app and copies the per-title host output. It must not silently inherit upstream's default LSFG binary or claim the project remains under a permissive license without checking what is actually packaged.
- Before distributing an integrated APK, record the exact upstream revision, enumerate packaged native libraries, preserve required notices, identify the effective license for the combined binary, and publish corresponding source/offer obligations where required. User-local testing artifacts and public redistribution should be treated separately.

**Stage 26 outcome:** a concrete distribution blocker and an upstream-supported build switch identified. No license conclusion for the combined project is asserted; no APK was rebuilt in this stage.


## Stage 27 — License-aware host build configuration

Applied the concrete CI and disclosure changes:

- Android CI now passes `-DNX_LSFG=OFF` to the pinned upstream host CMake build, explicitly excluding the optional Lossless Scaling frame-generation sources.
- Added `docs/NUBECITA_UPSTREAM_LICENSE_NOTICE.md` explaining that the integrated host remains GPL-3.0-or-later due to other upstream GPL components; disabling LSFG does not make the combined host MIT-only.
- The notice records the exact pinned upstream revision and the requirement to ship corresponding source and notices with redistributed binaries.

This is a compliance-oriented build adjustment, not a completed legal audit of every app dependency. CI has not yet been confirmed for this commit; no new APK is claimed.
