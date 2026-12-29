# Installation and recovery

Read the [compatibility matrix](compatibility.md) before installation. This prerelease runs in a privileged process. An incompatible hook can affect editor or lock screen stability. Prepare a way to reach Vector Manager or owner app settings and know your root framework's documented recovery procedure. ADB access can disappear during startup or a network change.

## Check compatibility first

Review the [general prerequisites](compatibility.md#general-prerequisites), then check the [single verified profile](compatibility.md#single-verified-profile). Testing covered only the maintainer's Redmi 13. The current APK skips activation when the codename, firmware or editor fingerprint differs.

## Verify the release

Choose `Depth-Extender-1.0.0-experimental.apk` and its `.sha256` sidecar under **Releases → v1.0.0-experimental**. The Actions artifact is an unsigned build for inspection.

| Fingerprint | SHA-256 |
|---|---|
| Signed APK | `27d31dd51c603f85d7745c0d34fc774bb2118d6aeb7c1be07f78a990a13d947a` |
| Signing certificate | `5a1e6fc2d3ee8c5a9569582f3cf8aa41c28548537c8b765762984ed38319a90a` |

In PowerShell, compare the resulting hash with the signed APK row.

```powershell
Get-FileHash -Algorithm SHA256 .\Depth-Extender-1.0.0-experimental.apk
```

On Linux, use `sha256sum -c Depth-Extender-1.0.0-experimental.apk.sha256` in the download directory. With Android Build Tools on PATH you can also inspect the signer using `apksigner verify --verbose --print-certs Depth-Extender-1.0.0-experimental.apk`. Stop if verification fails.

## Confirm the active editor

Use an authorized ADB session with a single verified target. With multiple transports, select the correct one with `adb -s SERIAL` in every command. Keep identifiers private.

```sh
adb shell am get-current-user
adb shell getprop ro.product.device
adb shell getprop ro.build.version.incremental
adb shell getprop ro.build.version.sdk
adb shell pm path --user 0 com.miui.aod
adb shell dumpsys package com.miui.aod
adb shell sha256sum /product/priv-app/MIUIAod/MIUIAod.apk
```

Check for owner 0, `moon`, `OS3.0.304.0.WNTIDXM` and SDK 36. Confirm the active path is exactly the one being hashed, with no splits. Compare both version fields and the [editor digest](compatibility.md#editor-identity). If an update has changed the active path or code, stop here.

## Install and enable

> [!NOTE]
> **No launcher icon is expected.** Depth Extender is a headless Vector module. The APK declares no launcher activity, so no icon appears on the home screen or in the app drawer. There is no standalone settings screen and nothing to launch manually. Verify installation in **Android Settings → Apps → Installed applications**, then enable the module and choose its scope in **Vector Manager**. [Where to find the module](faq.md)

1. With Vector 2.2 build 3080 already functioning, install the verified release for the owner. For a fresh installation use `adb install --user 0 Depth-Extender-1.0.0-experimental.apk`.
2. Confirm `adb shell pm list packages --user 0 dev.depth.extender` returns the package. Check other existing profiles using their actual user IDs. Keep the module exclusive to user 0.
3. In **Vector Manager → Modules → Depth Extender**, confirm the single target **`com.miui.aod` for owner 0**. If the UI requires a toggle before editing scope, keep the editor closed during setup. Leave Android Framework, System UI, Gallery, Themes, launcher, AI services and all other profiles outside the scope. Stop if the manager cannot express this scope.
4. Enable Depth Extender. Vector scopes by package. Inside that package the module requires exactly `com.miui.aod:keyguardeditor`.
5. Exit any open editor with **Cancel**. Check `adb shell pidof com.miui.aod:keyguardeditor` and allow the old process to end naturally. Open the lock screen editor through Settings and check for a new PID. Reopening the same PID can retain the old hook state. Avoid force-stopping shared system components.
6. Preview a known preset and then a new local still. Wait up to 30 seconds for the worker plus normal UI overhead. Look for foreground overlap and check the controls. Cancel and discard the preview. [Detailed test plan](testing.md)

## Rollback

1. Exit the editor. If it crashes repeatedly, stop reopening it and use Vector Manager to disable **Depth Extender only**.
2. If the manager is unavailable and the tested Vector daemon is healthy, an authorized root shell can query `/data/adb/lspd/cli --json modules ls` and run `/data/adb/lspd/cli --json modules disable dev.depth.extender`. Verify the disabled state. A package-manager disable alone may leave Vector's own activation state in place.
3. For removal, uninstall **Depth Extender** in owner app settings or run `adb shell pm uninstall --user 0 dev.depth.extender`. Verify `adb shell pm list packages --user 0 dev.depth.extender` returns no match. The original editor package is `com.miui.aod`. Leave it installed with its data intact.
4. Let the old editor process exit. A running process may retain hooks even after removal. Check a fresh session for normal preset behavior and absence of new activation messages. If Android is unreachable, use the device and root framework's documented recovery route. Safe mode can affect other modules. Emergency boot recovery was outside the trial.

See [troubleshooting](troubleshooting.md) for diagnostic messages and failure cases.
