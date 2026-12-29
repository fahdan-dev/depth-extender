# Frequently asked questions

## I installed Depth Extender, but where is the app?

**No launcher icon is expected.** Depth Extender is a headless Vector module. The APK declares no launcher activity, so it has no icon on the home screen or in the app drawer. It has no standalone interface or settings screen. You never need to launch it manually.

- To verify installation, look for **Depth Extender** in **Android Settings → Apps → Installed applications** under the owner profile. The exact menu name can vary.
- To enable it, open **Vector Manager → Modules → Depth Extender** and select only `com.miui.aod` for owner user 0. Follow the [installation guide](installation.md#install-and-enable) to start a fresh editor process.

## Can I use it on another device?

Only the maintainer's Redmi 13 was tested. This APK checks the codename, firmware and editor fingerprint before extending a wait. A different profile keeps the stock behavior. See the [compatibility guide](compatibility.md) for prerequisites and how to request support for another device.

## How do I know it is working?

Installation and activation are separate checks. A new, uncached still can trigger the longer wait in the supported editor. The [troubleshooting guide](troubleshooting.md) explains how to recognize the activation message and diagnose missing results.

## Does every photo get a depth effect?

No. The module gives the existing engine more time. If the subject obscures too much of the clock, the editor may still block overlap. Try adjusting the crop or placement. See the [preview results](testing.md#follow-up-after-reopening).
