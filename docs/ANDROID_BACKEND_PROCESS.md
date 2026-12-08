# Android emulator backend process — architecture decision

**Milestone:** 15  
**Decision status:** Architecture selected; IPC transport implementation in progress  
**Reviewed:** 2026-12-08

## Why the current in-process bridge is not the final design

The current JNI bridge is only a placeholder boundary. It calls a hypothetical runtime library from the launcher process. It is not suitable as the final host for a Switch emulator core that requires a large, fixed guest virtual-address reservation.

A recent Eden Android IPC proposal explains the constraint: the Switch guest address space requires a reservation of approximately 2^38 bytes, which a normal zygote-derived Android app process cannot own reliably. Its proposed architecture moves the core into a dedicated backend executable process and keeps the Android UI/JNI layer as a frontend.

Source: https://git.eden-emu.dev/eden-emu/eden/pulls/4901

## Chosen single-APK architecture

The final deliverable remains one installable Android application. It may contain multiple cooperating processes and native binaries inside the same APK.

- **Frontend process:** our Kotlin UI, NSP picker, persistent document permission, driver import UI, diagnostics, and presentation controls.
- **Backend process:** a separately launched native emulator executable with its own address space and the memory reservation/preload mechanism required by the chosen core.
- **IPC:** a versioned request/response protocol over a local socket pair. The protocol must support session start, stop, status, logs, input, audio state, and surface/frame lifecycle.
- **Document access:** the frontend opens the user-selected document through Android's Storage Access Framework and passes a duplicated file descriptor to the backend using descriptor passing. Do not assume that a content URI string is independently readable from the backend process.
- **Graphics:** the frontend owns the Android Surface lifecycle; the backend receives an explicit, validated graphics handoff supported by the selected core. Never pass an ANativeWindow pointer raw across process boundaries.
- **Shutdown:** frontend death or explicit stop must reliably terminate the backend and release its resources.
- **Packaging:** the backend executable, preload library, JNI bridge, native dependencies, and license notices are packaged together in the same APK for ARM64.

## Important implementation constraints

1. An Android Service with android:process=:runtime is not by itself a solution to the guest address-space requirement; it is still an app process created through Android's process model.
2. A renamed upstream shared library is not an executable backend and does not implement this IPC protocol.
3. The launcher must not claim that the game is running merely because the backend process started. It must wait for a successful core initialization/session-ready response.
4. The actual backend must come from a complete, license-compatible emulator source integration. This repository currently has no such core.
5. All upstream GPL license notices and corresponding source obligations must be preserved. No game images, keys, firmware, or protected game content are bundled.

## Implementation sequence

- 15.1 Define and test the versioned IPC message contract.
- 15.2 Implement and test packet framing plus file-descriptor transport over a local socket pair.
- 15.3 Add the native backend process launcher and process-death handling.
- 15.4 Add backend graphics/session lifecycle integration.
- 15.5 Integrate a complete compatible emulator core and its required preload/virtual-memory support.
- 15.6 Build one APK, inspect packaged native components, and test on a physical Adreno device.

## Current status

The current in-process JNI ABI remains a temporary compile-tested scaffold only. The new socket transport is a low-level prerequisite, not an emulator. No game execution is available until the real backend and core are integrated.
