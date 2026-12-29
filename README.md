# depth extender

[![Status: experimental](https://img.shields.io/badge/status-experimental-b45309)](CHANGELOG.md)
[![Android 16](https://img.shields.io/badge/Android-16-18794e)](docs/compatibility.md)
[![Vector API 102](https://img.shields.io/badge/Vector-API%20102-4051b5)](docs/implementation.md)
[![License: MIT](https://img.shields.io/badge/license-MIT-374151)](LICENSE)

Extends the foreground segmentation timeout in Xiaomi HyperOS lock screen editor, allowing slower devices to finish processing custom depth wallpapers.

> [!WARNING]
> **Experimental · one verified firmware and editor build.** This module runs inside a privileged Android process. Check the [compatibility matrix](docs/compatibility.md) and [recovery steps](docs/installation.md#rollback) before enabling it. An editor update can make the module inactive.

## Why a photo can fail

On the tested Redmi 13, built-in wallpapers placed the foreground over the clock. Gallery photos showed “This wallpaper doesn't support depth effect.” The editor stopped waiting after **6 seconds**. Its segmentation engine kept working and returned foreground bitmaps between **10.620 and 17.081 seconds** after preview processing began.

Depth Extender gives the editor's existing background worker **up to 30 seconds** for a matching still photo. A ready result returns immediately. The module does not accelerate AI inference, edit system APKs, replace the engine or change authorization checks.

## General prerequisites

- Xiaomi HyperOS on Android 16 (SDK 36), with the lock screen depth control available.
- A working foreground segmentation engine and a compatible lock screen editor. This module helps when a valid result arrives late.
- A working libxposed API 102 framework with owner-only scope for `com.miui.aod`. Vector is the framework tested here.

### Single verified profile

**This APK was tested only on the maintainer's Redmi 13.** The general prerequisites alone are insufficient for activation. Version `1.0.0-experimental` checks the device codename, firmware and editor fingerprint at runtime. On a different codename, firmware or editor build it leaves the original behavior unchanged. See [compatibility](docs/compatibility.md) to propose another profile.

| Component | Tested configuration |
|---|---|
| Device | Redmi 13 · `moon` · Indonesia |
| System | HyperOS `OS3.0.304.0.WNTIDXM` · Android 16 · SDK 36 |
| Editor | `com.miui.aod` · code `22328011` · [exact APK fingerprint](docs/compatibility.md#editor-identity) |
| Framework | Vector 2.2 build 3080 · libxposed API 102 |
| Scope | Owner user 0 · `com.miui.aod` only |

## Download and installation

> [!NOTE]
> **No launcher icon is expected.** Depth Extender is a headless Vector module. The APK declares no launcher activity, so no icon appears on the home screen or in the app drawer. There is no standalone settings screen and nothing to launch manually. Verify installation in **Android Settings → Apps → Installed applications**, then enable the module and choose its scope in **Vector Manager**. [Frequently asked questions](docs/faq.md)

1. Open the repository's **Releases** page. Choose `v1.0.0-experimental` and verify the signed APK against the digest below.
2. Install the APK in the owner profile. Open Vector Manager and select **Depth Extender**.
3. Confirm the only target is `com.miui.aod` for user 0. Enable the module. If the manager cannot isolate that target, stop.
4. Open a fresh lock screen editor process. Preview a known preset, then a new still with a distinct foreground. Allow up to 30 seconds for the worker. Exit with **Cancel** and discard the preview.

**Signed prerelease APK SHA-256**

```text
27d31dd51c603f85d7745c0d34fc774bb2118d6aeb7c1be07f78a990a13d947a
```

See [installation and rollback](docs/installation.md) for integrity commands, owner-only installation and session handling.

## How it works

- Matches a newly picked still to one cache miss and the exact submitted task.
- Preserves the request ID, background executor, cancellation and original validation.
- Changes one timed wait inside `com.miui.aod:keyguardeditor`. Other timeouts keep their original values.
- Uses weak references for request tracking and reports timing without logging pixels, paths or request IDs.

<details>
<summary>Request flow and safeguards</summary>

```mermaid
flowchart TD
    A[Editor receives wallpaper] --> B{Matched still and cache miss?}
    B -- No --> C[Original editor behavior]
    B -- Yes --> D{Owner, build, task and ID match?}
    D -- No --> C
    D -- Yes --> E[Worker waits up to 30 seconds]
    E -- Ready --> F[Editor checks ID, bitmap and rectangle]
    E -- Error or timeout --> G[Original error handling]
    F --> H[Editor accepts or rejects the foreground]
```

The picker, task constructor and delivery callback provide context. Only the private worker wait receives a substituted argument. The module passes every unrecognized operation through to the editor. [Implementation and four hook signatures](docs/implementation.md)

</details>

## Device trial

| Preview | Extended worker wait | Observation |
|---|---:|---|
| Built-in preset | Bypassed | Normal clock overlap and responsive controls |
| Previously failing still | 13.902 s | Accepted, visible overlap confirmed |
| New still | 9.146 s | Accepted, visible overlap confirmed |
| Third still | 9.351 s | Accepted, later clock protection triggered |
| Switch after completion | Cache hit | Correct next photo appeared |
| New still after reopening | 8.970 s | Accepted, clock obscured warning blocked depth |
| Known photo after reopening | 8.945 s | Accepted, visible overlap confirmed |

The editor accepted **three of three** original custom requests and both follow-up requests. It can still suppress overlap if a foreground covers too much of the clock. The trial recorded no crash or application-not-responding event. Timing starts differ between the baseline and the worker measurements. [Measurements and methodology](docs/testing.md)

## Limits and recovery

The picker stayed closed while one request ran. Live cancellation, saving, reboot persistence and long-term stability remain untested. A longer wait can keep controls unavailable and hold memory longer. The engine can still reject a photo or finish too late.

If a photo still fails, check the firmware, active editor hash, owner scope and `DepthExtender` log tag. For repeated crashes, exit the editor and disable **Depth Extender** in Vector. Remove only `dev.depth.extender` from user 0 if necessary. Existing hooks can remain until the process exits. [Troubleshooting](docs/troubleshooting.md) · [Rollback](docs/installation.md#rollback)

## Build

Use JDK 17, Android SDK Platform 35, Build Tools 35.0.0 and Python 3.10 or newer. Set `ANDROID_HOME` to your SDK. The wrapper pins Gradle 8.11.1.

```sh
python3 -I -B tools/check_inputs.py
./gradlew --dependency-verification strict :app:testReleaseUnitTest :app:lintRelease :app:assembleRelease
python3 -I -B tools/verify.py app/build/outputs/apk/release/app-release-unsigned.apk
```

On Windows run `.\Build.ps1` in PowerShell. CI and the default local build produce an **unsigned** APK. Official release signing stays local to the maintainer. [Build and verification guide](docs/build.md)

## Development

The [proposed roadmap](docs/roadmap.md) starts with diagnostics and stability, followed by individually verified compatibility profiles. For a new device, use the compatibility request template and provide a redacted timing trace. [Contributing](CONTRIBUTING.md) · [Security policy](SECURITY.md) · [Changelog](CHANGELOG.md)

## Credits and license

Maintained by **zuki**. Thanks to [libxposed](https://github.com/libxposed/api), [Vector](https://github.com/JingMatrix/Vector), [ukriu](https://github.com/ukriu) and the [HyperUnlocked](https://github.com/ukriu/HyperUnlocked) community, especially the contributors who documented different symptoms in [issue 7](https://github.com/ukriu/HyperUnlocked/issues/7).

Depth Extender is an independent community project. Xiaomi and the upstream projects have no affiliation with it and provide no endorsement. Their names identify the tested software and hardware.

    Copyright (c) 2026 Fazuki

    Permission is hereby granted, free of charge, to any person obtaining a copy
    of this software and associated documentation files (the "Software"), to deal
    in the Software without restriction, including without limitation the rights
    to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
    copies of the Software, and to permit persons to whom the Software is
    furnished to do so, subject to the following conditions :

    The above copyright notice and this permission notice shall be included in all
    copies or substantial portions of the Software.

    THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
    IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
    FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
    AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
    LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
    OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
    SOFTWARE. 
[Third-party notices](THIRD-PARTY.md)
