# Super Mario Party — Android Port Research

Experimental Android porting research for Super Mario Party (Nintendo Switch, 2018).

## Current status

**Milestone 1 complete:** the Android ARM64 shell builds successfully with GitHub Actions and contains an ARM64 JNI library. A debug APK artifact is available from the Actions run.

**Milestone 2 in progress:** expanding JNI and device diagnostics. This is not a playable port.

## Scope

- Android application shell and native ARM64/JNI foundation.
- Device and graphics capability diagnostics.
- Reproducible GitHub Actions builds.
- Feasibility research for graphics, audio, input, and platform services.

## Legal and project boundaries

This repository contains original code and documentation only. Do not commit game ROM/NSP files, encryption keys, firmware, copyrighted game assets, or proprietary game code. The project does not provide DRM circumvention or protection-bypass instructions.

Selecting a game file in a future UI would not imply that the game is compatible or playable.

## Roadmap

1. Android ARM64 app shell and CI build — **complete**.
2. Native JNI bridge and device diagnostics — **in progress**.
3. Technical feasibility investigation.
4. Graphics, audio, input, and platform compatibility prototypes.
5. Evaluate playability only if the technical prototypes support it.

No Nintendo Switch runtime, NSP loader, or playable implementation is currently present.
