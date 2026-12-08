# Build status — Mario Party Superstars Android

## Milestone 1 — Android ARM64 shell

**Complete and installed by the project owner.** GitHub Actions run [48167872794](https://github.com/Lixmodz/Super-Mario-Party-Android/actions/runs/48167872794) completed successfully. The debug APK contains the Android manifest, DEX bytecode, and ARM64 JNI library.

## Milestone 2 — Device and graphics diagnostics

**Implemented and CI verified.** The app reports Android version, model, ABIs, screen dimensions, OpenGL ES information, memory, JNI status, and Vulkan physical-device enumeration.

## Milestone 3 — Native Vulkan probe

**CI build succeeded** in [run 48169257784](https://github.com/Lixmodz/Super-Mario-Party-Android/actions/runs/48169257784). The native probe attempts to create a Vulkan instance and enumerate physical devices. Device-side output should still be checked from the owner's phone.

## Milestone 4 — NSP document selection

**Implemented and CI verified** in [run 48169933919](https://github.com/Lixmodz/Super-Mario-Party-Android/actions/runs/48169933919). The app can open Android's document picker, restrict selection by the `.nsp` filename extension, display the file name/size, and remember the document URI when the provider supports persistent permission.

This is not a full import, NSP parser, loader, decryptor, or game launcher. The file remains a user-selected document.

## Milestone 5 — Correct game profile

**Documented and reflected in the app UI.** The target is Mario Party Superstars, title ID `01006FE013472000`, not Super Mario Party (2018).

Public profile data reports Bezel Engine 1.55 and NVN, with a large shader workload. The published gameplay test cited in the feasibility notes was on a Mac host; it is not an Android test.

## Not implemented

- Nintendo Switch game runtime/emulator integrated into this app.
- NSP parsing/loading or game execution.
- NVN graphics translation/backend for Android.
- Game audio, controller/motion input, save/platform services.
- Playable Mario Party Superstars build.

A successful APK build proves only that the Android application compiles.

## Latest build verification

The title-profile UI and launcher label have been retargeted to Mario Party Superstars. The consolidated CI build for this commit is the final verification for Milestone 5.
