# Technical Feasibility

## Verified title profile

The public nxnative game profile for title ID `010036B0034E4000` identifies Super Mario Party as using NintendoWare Bezel Engine 1.21.1, NVN graphics, and Nintendo SDK 9.4.0. It records a startup heap request of approximately 3.14 GiB in the standard 4 GiB address layout and 11,201 generated shader pipelines in its documented Mac development run.

The same profile reports smoke coverage on a Mac host for player setup, intro/title flow, character selection, a save commit, and movement at Party Plaza. It explicitly says the base game alone, boards, minigames, motion controls, and multiplayer remain untested. These are upstream profile claims, not tests performed by this Android project.

Source: https://github.com/seedds/nxnative/tree/main/dm/games/010036B0034E4000

## Android implications

- The title is not a conventional Android game and does not have an Android build in this repository.
- An Android implementation needs a compatible host for the title's platform services and a graphics path that can translate/replay NVN workloads through a supported Android graphics backend.
- Audio, controller/touch input, motion features, save behavior, memory layout, and shader/pipeline handling each need independent validation.
- A successful ARM64 APK build proves only that the Android shell and its own native library compile. It does not prove that the game's code can execute.

## Current finding

The Android shell and JNI bridge are infrastructure only. They do not load or execute the Nintendo Switch game. No game loader, platform-service implementation, NVN graphics backend, or game runtime is present in this repository.

A playable port requires a verified path for the title's compiled code, graphics API, audio, input, operating-system services, and other dependencies. No compatibility claim is made until each subsystem has a working prototype.

## Milestones

- [x] Build the ARM64 Android shell in GitHub Actions.
- [ ] Install and run the shell on the target Android device.
- [ ] Confirm native library loading on a physical device.
- [x] Add JNI and device diagnostics to the shell (CI build pending).
- [x] Identify the title's documented engine and platform dependencies.
- [ ] Prototype an Android graphics/presentation backend.
- [ ] Prototype audio and controller/touch input.
- [ ] Validate platform services, saves, and memory behavior.
- [ ] Measure performance and stability on real devices.
- [ ] Reassess whether a complete playable implementation is feasible.

## Acceptance criteria

A milestone is complete only when there is a reproducible build or test result, logs, and documented limitations. A file picker or successful APK installation is not evidence that the game itself runs.
