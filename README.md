# Super Mario Party — Android Port Research

This repository is an experimental, community-driven Android porting research project for Super Mario Party (Nintendo Switch, 2018).

## Current status

**Research / foundation stage. No playable game runtime or APK is available yet.**

The first milestone is a clean Android ARM64 application foundation and a repeatable GitHub Actions build. Later milestones depend on technical feasibility research and compatibility testing.

## Scope

- Android application shell and native ARM64/JNI foundation.
- Device and graphics capability diagnostics.
- Build automation through GitHub Actions.
- Feasibility research for graphics, audio, input, and platform services.

## Legal and project boundaries

This repository will contain original code and documentation only. Do not commit game ROMs/NSP files, encryption keys, firmware, copyrighted game assets, or proprietary game code. The project does not provide DRM circumvention or protection-bypass instructions.

Users must provide any game data through lawful means, where technically supported. Selecting a file in the app does not imply that the game is compatible or playable.

## Device testing target

Initial testing target: Android ARM64 devices with Adreno GPUs. Device compatibility must be measured rather than assumed.

## Roadmap

1. Android ARM64 app shell and CI build.
2. Native JNI bridge and device diagnostics.
3. Technical feasibility investigation.
4. Graphics, audio, input, and platform compatibility prototypes.
5. Only after successful prototypes: evaluate whether a playable implementation is realistically achievable.
