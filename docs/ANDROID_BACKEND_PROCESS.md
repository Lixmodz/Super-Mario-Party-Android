# Android emulator integration architecture

**Current direction:** one APK with the upstream Android emulator core embedded
**Integration milestone:** 16
**Pinned engine:** Lemon 1.7.1, commit a9e96c26d28068424e07e76743700218553f0d9e

## Why the architecture changed

Milestone 15 explored a separate native backend process and added a versioned IPC transport. That was based on a recent Eden Android IPC proposal and remains useful experimental infrastructure, but it is not the chosen integration route for the current project.

The user independently tested Lemon 1.7.1 Standard on the target Android device and confirmed that their selected NSP opened and ran. The most direct route to a self-contained APK is therefore to build the actual Android Lemon application source into our app package, rather than trying to wrap a shared library with a custom ABI or invent a new backend executable.

Lemon's Android project builds its native emulator core as liblemon-android.so and exposes it through its own JNI layer. The integrated workflow keeps that native/JNI implementation and adds our launcher as the APK's entry activity.

## Single-APK layout

- Application ID: com.lixmodz.supermariaparty
- Entry activity: project-owned IntegratedLauncherActivity
- Game activity: upstream EmulationActivity, started explicitly inside the same package
- Engine: upstream native liblemon-android.so, compiled for ARM64
- Android integration: upstream JNI, Android Surface lifecycle, graphics, audio, input, and platform services
- Game document: selected through Android Storage Access Framework; read permission is granted to the in-app emulator activity
- Settings/setup: the integrated upstream library/settings activity is available from the launcher

No separate Lemon package or background application is needed. This is source-level integration into one APK, not an external app handoff.

## Build process

The GitHub Actions workflow fetches the exact pinned Lemon commit and recursive submodules, applies the project overlay, changes the application ID and launcher activity, builds the standard ARM64 Release variant, checks that lib/arm64-v8a/liblemon-android.so is inside the APK, and uploads the integrated APK.

The source is pinned to avoid silently changing the engine between builds. Upstream license notices and GPL-3.0-or-later corresponding-source obligations must be preserved.

## Role of the earlier IPC code

The protocol and socket transport are still compiled and tested in the original launcher project's native target. They are not currently wired into Lemon's runtime, because the integrated Lemon Android JNI lifecycle is the implementation being reused. Do not describe the IPC prototype as the active game backend.

## Verification gates

1. GitHub Actions fetches the pinned source and all submodules.
2. Overlay validation passes.
3. Lemon native engine and Android application compile.
4. APK inspection confirms the ARM64 native engine library is packaged.
5. Install the integrated APK on the target device.
6. Configure the user's own content/system files inside this app.
7. Launch Mario Party Superstars and collect actual logs, image output, audio and performance.

Until steps 1–4 pass, there is no new integrated APK. Until steps 5–7 pass, device compatibility and game playability remain unverified.