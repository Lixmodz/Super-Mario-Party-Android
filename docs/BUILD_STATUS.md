# Build status

## Milestone 1 — Android ARM64 shell

**Complete.** GitHub Actions run [48167872794](https://github.com/Lixmodz/Super-Mario-Party-Android/actions/runs/48167872794) completed successfully on 2026-12-08. The debug APK artifact was uploaded.

Verified in the APK archive:
- Android manifest is present.
- DEX bytecode is present.
- ARM64 native library `lib/arm64-v8a/libsmp_native.so` is present.

Artifact: `super-mario-party-android-debug` (debug build, not a game port).

## Milestone 2 — JNI and device diagnostics

The app now reports Android version, manufacturer/model, supported ABIs, JNI load status, and the native library's compile-time architecture. The next CI build must pass before this milestone is marked complete.

## Not implemented

- Nintendo Switch game runtime or emulator.
- NSP parsing/loading.
- Graphics/audio/input compatibility.
- Launching or playing Super Mario Party.

A successful APK build is not evidence that the game itself runs.
