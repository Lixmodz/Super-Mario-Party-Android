# Runtime integration — Stage 11

## Decision

The current application is an Android ARM64 launcher and Vulkan presentation test, not a Switch emulator. The next major component must be a complete, Android-compatible Switch emulation core. A standalone Vulkan driver library is not a CPU emulator, HLE system-services implementation, NVN renderer, or game runtime.

## Candidate audit

### Lemon (Android-only, Adreno-focused)

The public Lemon Android project describes itself as an Android-only frontend/core build derived from the yuzu/Eden family, using a native C++ core and Android Kotlin/Java frontend. Its Android Gradle configuration builds native CMake code for arm64-v8a, uses a dedicated lemon-android JNI library, and has a substantial Android app and native build tree. The repository declares GPL-3.0-or-later.

This makes it a technically relevant candidate for an Adreno phone, but not a drop-in AAR or a single .so. Integrating it means a deliberate source-level port/merge of its Android frontend, native core, dependencies, assets/resources, and lifecycle. GPL-3.0-or-later obligations and notices must be handled before redistributing a combined APK. The project README also says it is a small project and is not actively seeking external contributions.

### Eden

Eden is a C++ Switch emulator with Android builds and GPLv3-or-later licensing. Its broader multi-platform CMake project is another possible source base, but it still requires a full Android build and frontend integration rather than a simple Gradle dependency.

### OpenSw

OpenSw is an Android ARM64 fork based on Eden and declares GPLv3-or-later. Its README documents Android build targets and a Vulkan renderer. It is another possible candidate, but the same full-core and copyleft integration work applies.

## Selected engineering direction

Do not copy arbitrary prebuilt emulator libraries into the app. First preserve a clean boundary between the launcher and any future core. Stage 11 adds a versioned C ABI contract in runtime_backend.h and a native status probe. The contract describes the minimum calls needed for capability probing, launching from a granted Android document URI, receiving a presentation surface, and stopping safely.

No emulator core is linked in this stage. The status probe explicitly reports that game launch is unavailable. This avoids falsely enabling JUGAR or loading an untrusted .so as executable code.

## Required integration gates

1. Choose and pin an upstream commit; review its complete license and third-party notices.
2. Bring the full Android ARM64 source/build system into the repository (or maintain a reproducible, pinned source dependency).
3. Build the native core for arm64-v8a in CI and preserve all required notices/source offers.
4. Connect the Android document URI and lifecycle to the core without assuming a raw filesystem path.
5. Connect the core renderer to the Android surface and the existing Vulkan-capable device.
6. Implement safe pause/resume/stop, input, audio, and diagnostic reporting.
7. Only enable JUGAR when the real core reports that it is initialized and accepts the selected document.

## Out of scope

This project does not provide game content, keys, firmware, or instructions for bypassing content protection. The runtime contract does not decrypt or transform protected content.
