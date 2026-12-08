# Build status — Mario Party Superstars Android

## Milestones 1–5 — Android foundation and target profile

**Implemented.** The Android ARM64 shell, JNI diagnostics, Vulkan physical-device probe, NSP document picker, and Mario Party Superstars title profile are in the repository. The project owner confirmed the Stage 7/8 APK installed successfully.

## Milestone 7 — Vulkan surface and clear-frame test

**Implemented and CI-built.** The native code creates an Android Vulkan surface and swapchain, submits a clear-color render pass, and presents one test frame. This is a graphics API smoke test, not game rendering. A successful build does not confirm physical-device presentation unless the app's on-device status reports success.

## Milestone 8 — PFS0 package table inspection

**Implemented and CI-built.** The app reads PFS0 table metadata and displays package entry names and sizes. It does not decrypt NCA content or launch the game.

## Milestone 9 — Driver ZIP / ARM64 .so import

**Implemented in source; awaiting CI build and device test.**

- Import a driver ZIP and stage validated ARM64 ELF `.so` files.
- Import a standalone ARM64 ELF `.so`.
- Enforce file-size and ZIP expansion limits; reject non-ARM64/non-ELF libraries.
- Store imported files inside app-private storage.
- Imported libraries are not dynamically loaded or activated.

## Milestone 10 — Game launcher UI and runtime gate

**Implemented in source; awaiting CI build and device test.**

- Original placeholder artwork for the launcher (not official game art).
- A **JUGAR** button that enables when an NSP document is selected.
- Persistent selected-NSP state controls the button after app restart.
- Pressing JUGAR clearly reports that the Switch runtime is not integrated; it does not fake game execution.

## Milestone 11 — Runtime ABI and upstream core audit

**Implemented in source; awaiting CI build. No emulator core is linked.**

- Added a versioned C ABI contract for runtime identity, capability probing, launch requests, Android content URIs, presentation surface handoff, and stop requests.
- Added a native runtime status probe; it reports that no core is linked and game launch is unavailable.
- Audited Android ARM64 source candidates. Lemon is a relevant Adreno-oriented Android-only project; Eden and OpenSw are additional GPLv3-or-later candidates. A full source-level integration and license review is required; a standalone shared library is not a runtime.

## Milestone 12 — Fixed-name native backend discovery\n\n**Implemented in source; build verification pending.**\n\n- Added a native loader that looks only for the app-bundled `libsmpswitch_runtime.so` (not arbitrary user-imported driver files).\n- Resolves the versioned `smp_runtime_get_api_v1` entry point and validates ABI version, structure size, and required callbacks before probing.\n- Reports missing library, missing ABI symbol, ABI mismatch, and backend probe details.\n- This is loader infrastructure only: no Switch emulator core is bundled, and game launch remains unavailable until the actual Switch core is integrated.\n\n## Milestone 13 — In-process Android launch bridge\n\n**Implemented in source; CI build and device test pending; duplicate Kotlin source was removed after CI exposed it.**\n\n- Removed the explicit Lemon activity handoff from the JUGAR action.\n- JUGAR now sends the saved Android document URI and the app's own SurfaceView surface to a JNI entry point.\n- The JNI bridge searches only for the app-bundled `libsmpswitch_runtime.so`, validates the runtime ABI, and calls its launch callback.\n- If no core is bundled, the app reports that launch is unavailable; it does not silently open another emulator.\n\n## Milestone 14 — Stop-safe native session bridge\n\n**Implemented in source; CI build pending.**\n\n- The native bridge no longer holds its global mutex while calling the runtime launch callback.\n- A second launch request is rejected while a session is active.\n- The stop callback can be called from another thread while a synchronous game loop is active, avoiding a stop-vs-launch mutex deadlock.\n- The ABI contract now requires `request_stop` to be thread-safe and non-blocking; the backend must copy the URI and acquire its own native-window reference if it uses them asynchronously.\n- The runtime library stays loaded for process lifetime so in-flight callbacks cannot call unloaded code.\n\n## Milestone 15 — Dedicated backend process architecture

**Architecture decision recorded; implementation not yet complete.**

- Reviewed the recent Eden Android IPC proposal describing the guest address-space constraint and a separate native backend process.
- Selected a one-APK / multi-process design: UI frontend plus native backend executable packaged in the same APK.
- Specified versioned local IPC, safe NSP file-descriptor transfer, explicit graphics lifecycle, and backend shutdown requirements.
- Documented why a normal Android Service process or a renamed shared library is not a sufficient substitute.
- Added a versioned fixed-width IPC packet header, bounded payload/descriptor validation, and compile-time layout assertions. This is protocol scaffolding only; socket creation, descriptor passing, backend spawning, and core integration are still pending.
- Detailed implementation steps are in `docs/ANDROID_BACKEND_PROCESS.md`.

## Not implemented

- Nintendo Switch runtime/emulator integrated into this app.
- Loading or executing a selected game.
- NVN-to-Vulkan graphics translation/backend.
- Game audio, controller/motion input, save/platform services.
- Playable Mario Party Superstars build.
- ProdKeys/firmware ingestion or protected-content decryption.

A successful APK build proves only that the Android application compiles. A successful driver import proves only that a compatible-looking library file was staged, not that it is compatible with a renderer.
