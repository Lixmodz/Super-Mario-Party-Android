# Runtime integration — Stage 11

## Selected runtime candidate

The project has selected **Lemon Android** as the first external runtime target for an Adreno-based phone. Lemon is an Android-only Nintendo Switch emulator built around the yuzu-family open-source core. Its Android manifest exports `EmulationActivity` and accepts `ACTION_VIEW` with a `content://` URI and MIME type `application/octet-stream`. Its emulation screen reads the incoming document URI and resolves it as a game file.

Upstream repository: https://github.com/Ghael-V/Lemon-Project  
Pinned audit commit: `a9e96c26d28068424e07e76743700218553f0d9e`  
Declared license: GPL-3.0-or-later.

## Stage 11 implementation in this launcher

The JUGAR action now attempts a documented Android activity handoff to:

- Package: `dev.lemon.lemon_emulator`
- Activity: `dev.lemon.lemon_emu.activities.EmulationActivity`
- Action: `android.intent.action.VIEW`
- Data: the user's previously selected Android document URI
- MIME: `application/octet-stream`
- Permission: temporary read-only URI grant

The launcher does not copy the NSP into its own storage and does not attempt to decrypt or transform game content. If Lemon is absent, the app reports that the runtime is not installed. A successful Android activity handoff only confirms that the external app opened; the emulator itself must report whether it accepted and loaded the game.

## Important boundary

This is **external runtime delegation**, not an embedded Lemon core. The current launcher APK still does not contain Lemon's CPU, HLE services, NVN renderer, audio, or input implementation. The separate Lemon APK must be installed by the user. The upstream project is GPL-3.0-or-later; merging its source into this app or redistributing a combined APK would require a complete license and corresponding-source compliance review.

## Next integration gates

1. Verify the external handoff on a physical Android device with Lemon installed.
2. Record the emulator's actual NSP acceptance/error result.
3. Decide whether to keep the separate-runtime architecture or undertake a full GPL-compliant source merge.
4. Only claim in-app execution if the emulator core is actually built into this APK and tested end-to-end.

## Content and protection boundary

This project does not bundle game files, keys, firmware, or instructions for bypassing content protection. It only passes the user's selected document URI to the separate runtime.
