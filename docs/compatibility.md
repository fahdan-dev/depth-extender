# Compatibility

## General prerequisites

Depth Extender needs HyperOS on Android 16 (SDK 36), a working lock screen depth control, a segmentation engine that eventually returns usable foregrounds and a compatible editor. The framework must provide libxposed API 102 and support owner-only scope for `com.miui.aod`.

## Single verified profile

**Only the maintainer's Redmi 13 was tested**, using lock screen previews. This APK checks the codename, firmware and editor identity at runtime. Other devices may install the APK successfully and still see the original timeout. A different codename, firmware string or editor fingerprint prevents activation.

For another device, open a **Device compatibility request** under Issues. Include the build, editor digest and redacted timing evidence if available. Keep the module disabled on unsupported builds. Do not upload the editor APK, device identifiers or photos.

| Component | Trial configuration | How it affects compatibility |
|---|---|---|
| Device | Redmi 13 · `moon` | Codename checked at runtime |
| SoC | MediaTek Helio G91-Ultra | Observed platform, no SoC check |
| GPU | Arm Mali-G52 MC2 | Observed GPU, no vendor or backend override |
| Region | Indonesia (ID) | Identified by the firmware build |
| HyperOS | 3.0.304.0.WNTIDXM | Exact incremental string `OS3.0.304.0.WNTIDXM` required |
| Android | 16 · SDK 36 | Exact SDK check |
| Framework | Vector 2.2 build 3080 | Verified implementation of the required modern module API |
| libxposed | API 102 | Exact API level required |
| Editor | `com.miui.aod` | Must be the first loaded package in the verified process |
| Target process | `com.miui.aod:keyguardeditor` | Exact process check in the module |
| Android user | 0 | Full UID 1000, owner-only scope and foreground-user check |
| HyperAI Engine | `com.xiaomi.aicr` 3.4.13 | Present in the working pipeline, version unpinned |
| HyperUnlocked | 2.3.2 by ukriu | Present during testing, no direct dependency |

The handset was identified as Redmi 13 by its owner. The firmware also reported the market name **Redmi 13x**. These observations describe one handset. Match the codename, build and editor identity before considering a test.

## Editor identity

| Property | Required |
|---|---|
| Version code | `22328011` |
| Version name | `DEV-PAD-2328.0.1.1-03112242` |
| Active base APK | `/product/priv-app/MIUIAod/MIUIAod.apk` |
| File size | 32,877,841 bytes |
| Packaging | Single APK, no splits |
| SHA-256 | `cec0dc4394532329a967e63785c6eba99898dcc4f5dd1a01aad42df6d1225da9` |

The editor identity is distinct from the [module release fingerprint](installation.md#verify-the-release). A matching version code alone is insufficient. The loader also checks field types, method descriptors, modifiers and class ownership.

## Requirements and test environment

The deployment needs an already functioning module framework, compatible editor and a working foreground segmentation route. The depth control must be available. The module supplies a longer wait and leaves feature enablement and AI processing to the installed system. The framework build number was verified separately during the trial. The code checks the API number at runtime.

The test phone also used KernelSU Next, Zygisk Next 1.5.3, Hybrid Mount 6.3.0, HyperCeiler, Core Patch and a modified launcher. These describe the environment. Depth Extender calls none of their private interfaces. HyperCeiler loaded alongside the module. Testing did not isolate its individual settings or establish that any of these packages must be installed. The build needs only the dependencies in the [build guide](build.md).

| Status | Configurations |
|---|---|
| Confirmed in preview | The single profile above, preset depth, three initial matches and two matches after reopening |
| Excluded by design | Other users including Second Space, system server, different processes, firmware strings, API levels, splits or editor hashes |
| Outside this operation | Video, motion, generated or pre-masked inputs, unrecognized imports, cache hits and mode-2 fallback |
| Untested | Other API 102 implementations, other Vector releases, different AI stacks and module combinations, persistent wallpaper application |
| Future candidates | A new `moon` firmware or a different model after separate static review, timing evidence and a controlled preview trial |

A model with missing inference support, authorization failure or GPU initialization failure may have the same visible error. A longer wait helps when a usable result actually arrives. [Testing](testing.md) · [Implementation](implementation.md)
