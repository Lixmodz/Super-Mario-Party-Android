# Mario Party Superstars — Android Compatibility Research

Experimental Android compatibility and porting research for **Mario Party Superstars** (Nintendo Switch).

## Target profile

- Title ID: `01006FE013472000`
- Reported game update: 1.1.1
- Engine: NintendoWare Bezel Engine 1.55
- Graphics API: NVN
- Target architecture: Android ARM64

## Current status

- Android ARM64 shell, JNI diagnostics, Vulkan physical-device probe, and a Vulkan clear-frame/swapchain test are implemented.
- NSP document selection and PFS0 package-table inspection are implemented.
- Stage 9 adds driver ZIP and ARM64 ELF `.so` import as private, staged file storage with size and ELF architecture validation.
- Imported driver libraries are not dynamically loaded or activated.
- Stage 10 adds an original launcher placeholder illustration, persistent NSP-aware JUGAR button, and an honest runtime readiness gate. Selecting an NSP enables JUGAR; pressing it reports that the runtime is not yet integrated.
- Stage 11 adds a versioned native runtime ABI contract and an explicit runtime capability/status probe. No emulator core is linked yet.
- No Nintendo Switch game runtime, NVN graphics translation, or game execution is implemented.

## Technical reality

The available public profile for this title reports a substantial graphics workload: about 82,790 shaders and 140,036 shader pairs. Its documented gameplay smoke test was performed on an Apple M6 Mac host, not Android. That result does not establish Android compatibility.

## Legal and project boundaries

This repository contains original code and documentation only. Do not commit game NSP files, encryption keys, firmware, copyrighted game assets, or proprietary game code. The project does not provide DRM circumvention or protection-bypass instructions.

## Roadmap

1. Android ARM64 shell and reproducible CI — complete.
2. Device/JNI/Vulkan diagnostics — implemented.
3. Mario Party Superstars title profile — documented.
4. NSP file selection and PFS0 metadata inspection — implemented.
5. Vulkan Android surface/swapchain clear-frame test — implemented; CI success does not by itself prove device-side compatibility.
6. Driver ZIP / ARM64 `.so` staging — implemented in Stage 9.
7. Launcher artwork, NSP-aware JUGAR button, and runtime readiness gate — implemented in Stage 10.
8. Runtime ABI contract and upstream core integration audit — implemented as Stage 11 groundwork; no core linked.
9. Integrate a pinned, license-compatible Android ARM64 emulator core — pending.
10. NVN graphics translation, CPU, audio, controls, and platform services — not implemented.

A successful APK build or selecting an NSP file is not evidence that the game itself runs.
