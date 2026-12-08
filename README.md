# Mario Party Superstars Android

Experimental single-APK Android integration for Mario Party Superstars (Nintendo Switch).

## Target profile

- Title ID: 01006FE013472000
- Reported game update: 1.1.1
- Target architecture: Android ARM64
- Target device for testing: Adreno 830

## Current integration

The repository now contains a GitHub Actions workflow that builds a project-owned launcher together with the pinned Lemon 1.7.1 Android emulator source in one APK. It does not depend on a separately installed Lemon app.

- Project-owned Spanish launcher and NSP/XCI document picker.
- Internal launch of the emulator activity in the same application.
- Native Android emulator core and JNI integration built from pinned upstream source.
- ARM64 native library packaging verification in CI.
- Driver import staging and Vulkan diagnostics remain available as separate groundwork.

The integration source and build instructions are in integration/lemon/README.md.

## Verification status

**Build and device testing are pending.** The integrated APK must first pass GitHub Actions and then be installed and tested on the target phone. A successful build or selecting a game file does not prove the game runs.

## Licensing and content

The integrated engine source is Lemon 1.7.1, pinned at a9e96c26d28068424e07e76743700218553f0d9e, licensed GPL-3.0-or-later. Preserve all upstream notices and provide corresponding source for distributed builds.

This repository does not bundle game files, firmware, encryption keys, copyrighted game assets, or protected content.