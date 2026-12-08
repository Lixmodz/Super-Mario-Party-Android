# Single-APK Lemon core integration

This integration builds the project-owned launcher and the pinned Lemon Android
emulation runtime into **one installable APK**. It does not install or launch a
separate Lemon application.

## Upstream source

- Project: https://github.com/Ghael-V/Lemon-Project
- Pinned commit: `a9e96c26d28068424e07e76743700218553f0d9e` (Lemon 1.7.1)
- License: GPL-3.0-or-later; preserve upstream notices and provide corresponding
  source for distributed binaries.

The build workflow fetches this exact commit and its recursive submodules, then
applies `apply_overlay.py`. The original Lemon Android module supplies the
native emulator core, Android JNI bridge, graphics, audio, input and platform
services. Our launcher becomes the APK's entry activity and starts the emulator
activity inside the same package.

## Launcher behavior

- Selects a user-provided NSP or XCI document with Android's Storage Access Framework.
- Retains read permission when the provider supports persistable grants.
- Starts the bundled emulator activity explicitly inside the same application.
- Opens the upstream in-app library/settings screen for engine setup.
- Does not bundle game files, firmware, encryption keys or protected content.

## Important limits

This is an integration build, not a claim of a completed device test. The first
build must pass CI; then the resulting APK must be installed and tested on the
target Adreno device with user-owned game content. The engine may still require
its own user-provided system files and per-device configuration. No external
Lemon APK or background app is required by the integrated build.

The upstream engine is GPL-3.0-or-later. This repository's overlay is provided
for source integration and must be distributed with the corresponding pinned
upstream source and license notices.
