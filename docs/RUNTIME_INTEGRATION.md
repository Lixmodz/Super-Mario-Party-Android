# Runtime integration — single-APK path

## Previous experiment

An earlier launcher revision attempted to delegate game execution to a separately installed Lemon app. That approach did not meet the project's single-APK requirement and is superseded. The old native ABI and IPC files remain experimental scaffolding and are not the active engine interface.

## Current engine integration

The project now builds the Android source of Lemon 1.7.1 directly into the application package.

- Upstream: https://github.com/Ghael-V/Lemon-Project
- Pinned commit: a9e96c26d28068424e07e76743700218553f0d9e
- License: GPL-3.0-or-later
- Native library: liblemon-android.so
- JNI entry points and Android emulation lifecycle: retained from the pinned upstream source
- App ID: com.lixmodz.supermariaparty

The project-owned IntegratedLauncherActivity selects a user-provided NSP/XCI document through Android's Storage Access Framework and starts the emulator activity explicitly within the same package. The app's in-built library/settings activity remains available for engine setup.

## Build workflow

.github/workflows/build-lemon-runtime.yml fetches the pinned source and submodules, applies the launcher overlay, builds the ARM64 Release variant, checks that the native engine library is packaged, and uploads a single integrated APK.

## Status

The source integration and workflow have been committed. CI and physical-device validation are still pending. Do not describe the engine as playable in this APK until the build passes and the integrated app is tested with the user's own content.

## Legal/content boundary

The upstream engine is GPL-3.0-or-later. Preserve upstream license notices and make corresponding source available for distributed binaries. No game files, encryption keys, firmware or protected content are included.