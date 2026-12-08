# Technical Feasibility — Mario Party Superstars

## Correct target profile

The project targets **Mario Party Superstars**, Nintendo Switch title ID `01006FE013472000`. It does not target Super Mario Party (2018), which is a different game.

The public game profile at https://github.com/cheemu21/plumber-racer-2/tree/843170ac3e7068d0a096acc9694aea478cc8873b/dm/games/01006FE013472000 reports:

- Update 1.1.1 and Nintendo SDK 11.4.3.
- NintendoWare Bezel Engine 1.55 by NDcube.
- NVN graphics API.
- 126 NRO modules for boards and minigames.
- Approximately 82,790 shaders and 140,036 shader pairs.
- About 2.69 GB of RomFS files.
- A reported 3.14 GB game heap in a 4 GB address layout.

That profile describes a gameplay smoke test on an Apple M6 Mac host: title flow, Party Plaza, one board, and two minigames. It explicitly leaves other boards/modes, most minigames, local/online play, and iPhone testing unverified. These are upstream claims, not tests performed by this Android project.

## Android implications

- A native Android ARM64 shell is not itself a Nintendo Switch runtime.
- The title uses NVN, so an Android port needs a working graphics translation or compatible reimplementation path. Android Vulkan device enumeration alone does not provide that.
- The reported shader and module counts make graphics pipeline handling and dynamic module loading significant engineering tasks.
- Memory, audio, controller/touch input, motion-related behavior, save data, and platform services need separate implementations and physical-device tests.
- Mac gameplay results cannot be used to claim Android compatibility.

## Current project state

The app has an Android shell, JNI diagnostics, a native Vulkan device-enumeration probe, and a document picker that remembers a selected NSP URI. The app does not parse or execute the NSP. No Nintendo Switch runtime, game loader, NVN backend, or game platform-service layer is present.

## Milestones

- [x] Build the ARM64 Android shell in GitHub Actions.
- [x] Add JNI and device diagnostics.
- [x] Add a native Vulkan physical-device probe (CI verified; device output pending).
- [x] Add NSP document selection (not parsing or execution).
- [x] Correctly identify Mario Party Superstars and document its public technical profile.
- [ ] Prototype an Android Vulkan presentation surface.
- [ ] Validate rendering on a physical Adreno device.
- [ ] Investigate an original, legally distributable runtime architecture and platform-service requirements.
- [ ] Prototype audio and controller/touch input.
- [ ] Validate memory behavior, stability, and performance on real devices.
- [ ] Reassess complete playability only after subsystem prototypes work.

## Acceptance criteria

A milestone is complete only with a reproducible build or physical-device test and documented limitations. File selection, successful APK installation, or Vulkan enumeration alone does not mean the game runs.
