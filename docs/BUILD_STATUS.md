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

## Not implemented

- Nintendo Switch runtime/emulator integrated into this app.
- Loading or executing a selected game.
- NVN-to-Vulkan graphics translation/backend.
- Game audio, controller/motion input, save/platform services.
- Playable Mario Party Superstars build.
- ProdKeys/firmware ingestion or protected-content decryption.

A successful APK build proves only that the Android application compiles. A successful driver import proves only that a compatible-looking library file was staged, not that it is compatible with a renderer.
