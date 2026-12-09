# Build status — Mario Party Superstars Android

## Android foundation

**Implemented and CI-built in the launcher project.** ARM64 Android shell, Kotlin UI, JNI diagnostics, Vulkan GPU probe, Android document picker, persistent selected-game state, PFS0 package-table inspection, and a Vulkan swapchain clear-frame test are present. The clear-frame test is only a graphics smoke test, not game rendering.

## Driver import groundwork

**Implemented in source.** The app can stage ZIP-contained ARM64 ELF .so files and standalone ARM64 ELF libraries in private storage with size and architecture validation. This does not prove a driver is compatible, and these imported files are not automatically loaded by the engine.

## Native bridge and IPC experiments

**Implemented and tested in CI where noted; not the final game engine path.**

- Versioned native ABI and fixed-name backend loader were added as scaffolding.
- Stop-safe launch bridge was added as scaffolding.
- Versioned IPC packet framing and SOCK_SEQPACKET transport with SCM_RIGHTS descriptor passing were added.
- The IPC transport smoke test now runs in GitHub Actions and passed in run 48187000547.
- These interfaces are not a Nintendo Switch emulator and are not used by the integrated Lemon launch path.

## Milestone 16 — Single-APK emulator integration

**Integration source and build workflow added; CI build and device test pending.**

- Pinned upstream Lemon Android source at commit a9e96c26d28068424e07e76743700218553f0d9e (Lemon 1.7.1).
- Added a project-owned Spanish launcher screen with NSP/XCI document selection, persisted URI permission, and a JUGAR action.
- The launcher explicitly starts Lemon's emulation activity inside the same application package. The native engine library, JNI bridge, graphics, audio, input and platform code are compiled into that same APK.
- Changed the integrated APK application ID to com.lixmodz.supermariaparty.
- Updated GitHub Actions to fetch the pinned source and recursive submodules, apply the overlay, build the ARM64 release APK, verify that liblemon-android.so is packaged, and upload one integrated APK artifact.
- No external Lemon application is required by this integration build.
- Upstream source is GPL-3.0-or-later; corresponding source and license notices must remain available.

## What is not yet verified

- The integrated workflow has not yet completed successfully.
- The resulting integrated APK has not yet been installed or tested on the POCO F7 Ultra.
- The integrated app has not yet been shown to launch Mario Party Superstars successfully.
- User-provided system files and game content must be configured within this app; nothing protected is bundled.

A successful build proves that the APK compiled and contains the native engine library. Only an on-device game test can confirm actual playability and performance.

## Milestone 19–20 — NUBECITA ARM64 host + debug APK CI (2026-12-09)

**CI succeeded for commit 3d1238dfaeddca5bc35268cbd3384b999a0ed920.** Workflow run 48305927742 completed successfully and published artifact `super-mario-party-android-debug` (5,300,399 bytes; expires 2027-03-09).

- The pinned Nube-native source checkout completed.
- Native IPC transport test passed.
- Android SDK setup and component installation passed.
- Title-specific ARM64 host build passed; exported host entry points were checked by the workflow.
- Gradle debug APK build and artifact upload passed.
- Pull request #2 is still open, mergeable, and has a clean merge state; it has not been merged.

**Scope caveat:** this CI result proves reproducible compilation and packaging of the debug APK and title-specific host. It does not prove that the NUBECITA host is a compatible implementation of the app's experimental `SmpRuntimeApiV1`, nor that the title is playable. The adapter document remains authoritative: graphics currently described upstream are limited and device/game validation is still outstanding.
