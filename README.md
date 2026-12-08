# Mario Party Superstars — Android Compatibility Research

Experimental Android compatibility and porting research for **Mario Party Superstars** (Nintendo Switch).

## Target profile

- Title ID: `01006FE013472000`
- Reported game update: 1.1.1
- Engine: NintendoWare Bezel Engine 1.55
- Graphics API: NVN
- Target architecture: Android ARM64

## Current status

- Android ARM64 diagnostic shell: builds and has been installed by the project owner.
- JNI device diagnostics and Vulkan physical-device probe: implemented; CI build succeeded.
- NSP document picker: implemented; selected URI and file name are remembered. This is selection only, not a game loader.
- Mario Party Superstars title profile: documented.
- Nintendo Switch runtime, game execution, and NVN-to-Android graphics backend: not implemented.

## Technical reality

The available public profile for this title reports a substantial graphics workload: about 82,790 shaders and 140,036 shader pairs. Its documented gameplay smoke test was performed on an Apple M6 Mac host, not Android. That result does not establish Android compatibility.

## Legal and project boundaries

This repository contains original code and documentation only. Do not commit game NSP files, encryption keys, firmware, copyrighted game assets, or proprietary game code. The project does not provide DRM circumvention or protection-bypass instructions.

## Roadmap

1. Android ARM64 shell and reproducible CI — complete.
2. Device/JNI/Vulkan diagnostics — implemented; physical-device report still needs confirmation.
3. Correct Mario Party Superstars title profile — documented.
4. NSP file selection — implemented; not parsed or executed.
5. Android Vulkan presentation prototype — next technical milestone.
6. Investigate runtime and platform compatibility only after graphics prototype validation.

A successful APK build or selecting an NSP file is not evidence that the game itself runs.
