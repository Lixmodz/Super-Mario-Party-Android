# Build status

## Milestone 1 — Android ARM64 shell

**Complete and installed by the project owner.** GitHub Actions run [48167872794](https://github.com/Lixmodz/Super-Mario-Party-Android/actions/runs/48167872794) completed successfully on 2026-12-08. The debug APK artifact was uploaded, and the owner confirmed that it installed successfully on the target Android device.

Verified in the APK archive:
- Android manifest is present.
- DEX bytecode is present.
- ARM64 native library `lib/arm64-v8a/libsmp_native.so` is present.

This is a diagnostic shell, not a playable game port.

## Milestone 2 — Device and graphics diagnostics

**Implementation added; CI build pending.** The app reports:
- Android version, manufacturer/model, and supported ABIs.
- JNI load status and native compile-time architecture.
- Screen dimensions and reported OpenGL ES version.
- Android package-manager Vulkan hardware feature flags.
- Total and currently available system memory.
- A refresh action and a copy-diagnostics action.

The Vulkan feature flags are Android feature declarations; they are not a Vulkan benchmark and do not identify a specific driver or guarantee NVN compatibility.

## Not implemented

- Nintendo Switch game runtime or emulator.
- NSP parsing/loading.
- NVN graphics translation/backend.
- Game audio, input, save/platform services.
- Launching or playing Super Mario Party.

A successful APK build is not evidence that the game itself runs.
