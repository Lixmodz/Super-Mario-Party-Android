# Android Switch core integration audit

**Audit date:** 2026-12-08  
**Upstream source reviewed:** [Ghael-V/Lemon-Project](https://github.com/Ghael-V/Lemon-Project)  
**Pinned upstream revision:** `a9e96c26d28068424e07e76743700218553f0d9e`

## Finding

Lemon is a full Android application around a yuzu/Eden-family emulation core. Its Android native frontend is not currently a drop-in shared-library runtime for this launcher.

The upstream Android app builds a JNI shared library named `lemon-android` from its Android frontend files. Its CMake target links the emulator subsystems `audio_core`, `common`, `core`, `input_common`, `frontend_common`, and `video_core`, plus Android graphics, audio, input, and supporting dependencies. The app's Gradle project includes the upstream root as a separate Gradle project named `:Lemon`.

The Android JNI layer is coupled to upstream Kotlin/Java classes and callbacks. The native wrapper uses the upstream `NativeLibrary` object, its document/file helpers, and the upstream emulation activity/session lifecycle. It exports the upstream JNI surface; the reviewed build does **not** expose this repository's custom `smp_runtime_get_api_v1` C ABI.

## Consequence for this project

The current loader expects an app-bundled `libsmpswitch_runtime.so` exporting `smp_runtime_get_api_v1`. Renaming or copying Lemon's `liblemon-android.so` to that filename would not make it compatible: the required symbol and ABI are different, and the native frontend expects its Android-side dependencies.

A standalone native library extraction is therefore not a valid integration. The existing `.github/workflows/build-lemon-runtime.yml` produces a separate Lemon APK for upstream build verification; it does not integrate Lemon into this launcher APK.

## Viable single-APK engineering path

1. Keep this launcher UI and its original NSP selection/diagnostic features.
2. Vendor or otherwise reproducibly pin the complete, license-compatible upstream source revision as a source dependency.
3. Integrate the upstream Android Gradle project, native CMake targets, required Java/Kotlin classes, resources, and assets into one application build.
4. Replace the placeholder runtime ABI adapter with an adapter implemented against the real upstream emulation session API. It must preserve Android document-provider access, surface lifecycle, input, audio, and stop behavior.
5. Build the combined APK in CI and inspect its packaged ARM64 native libraries and required resources.
6. Test on a physical Adreno device with user-provided game content. A successful compile is not proof of a booting game or stable gameplay.

This is a substantial source-level integration, not a small JNI bridge change. It must be done as a GPL-compliant fork/derivative with the applicable license texts, notices, and corresponding source made available. Do not remove upstream attribution or license notices.

## Explicitly not included

This repository does not include game NSPs, encryption keys, console firmware, or protected game content. This audit does not provide instructions for bypassing content protection. The user supplies their own legally obtained game content and any legally required files.

## Upstream files reviewed

- `src/android/app/build.gradle.kts` — Android application project, native build configuration, and `:Lemon` project dependency.
- `src/android/app/src/main/jni/CMakeLists.txt` — `lemon-android` JNI target and linked emulator subsystems.
- `src/android/app/src/main/java/dev/lemon/lemon_emu/NativeLibrary.kt` — Android-side native API and document URI callbacks.
- `src/android/app/src/main/jni/native.cpp` — native emulation session and Android window lifecycle.
- `src/android/app/src/main/AndroidManifest.xml` — app components and emulation activity.

All references above are from the pinned upstream revision.
