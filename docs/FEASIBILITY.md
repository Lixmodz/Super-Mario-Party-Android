# Technical Feasibility

## Current finding

The Android shell and JNI bridge are only infrastructure. They do not load or execute the Nintendo Switch game.

A playable port requires a verified path for the title's compiled code, graphics API, audio, input, operating-system services, and other dependencies. No compatibility claim is made until each subsystem has a working prototype.

## Milestones

- [ ] Build and install the ARM64 Android shell.
- [ ] Confirm native library loading on target devices.
- [ ] Identify the title's runtime and platform dependencies using lawful, non-circumventing research.
- [ ] Prototype graphics and presentation independently.
- [ ] Prototype audio and controller/touch input.
- [ ] Measure performance and stability on real devices.
- [ ] Reassess whether a complete playable implementation is feasible.

## Acceptance criteria

A milestone is complete only when there is a reproducible build or test result, logs, and documented limitations. A file picker or successful APK installation is not evidence that the game itself runs.
