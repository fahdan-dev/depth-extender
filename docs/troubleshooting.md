# Troubleshooting

> [!NOTE]
> **No launcher icon is expected.** Depth Extender is a headless Vector module. The APK declares no launcher activity, so no icon appears on the home screen or in the app drawer. There is no standalone settings screen and nothing to launch manually. Verify installation in **Android Settings → Apps → Installed applications**, then enable the module and choose its scope in **Vector Manager**.

If the module appears in Android Settings, the missing icon alone is no reason to reinstall it. If it is missing from Vector Manager, check that Settings and Vector are both showing the owner profile. Look for `dev.depth.extender` in the [owner installation check](installation.md#install-and-enable). [Frequently asked questions](faq.md)

## Diagnose a preview

Start with a fresh editor process and a new photo. With a verified ADB target, capture the module tag before opening the editor.

```sh
adb logcat -v threadtime -T 1 'DepthExtender:I' '*:S'
```

Stop with Ctrl+C. Keep only relevant lines and remove personal identifiers. The module logs no filenames, image content or request IDs. Other editor and framework tags can reveal private data.

| Observation | Interpretation and action |
|---|---|
| No module messages | Check owner installation, Vector state, process start, exact firmware and API. An unsupported process may exit the guard silently. |
| `APK and editor signatures verified` | The APK digest and reflected method contract passed and all four registrations returned. This is separate from cryptographic signing of the downloadable APK. |
| Digest, version or ABI mismatch | Stop the trial and compare all [profile fields](compatibility.md). Keep the checks intact. |
| `unconfirmed request skipped` | A preset, cached subject, unsupported path or missing correlation can keep stock behavior. This message is rate-limited. Try one uncached still through the editor. |
| Original six-second error despite a fresh photo | Check the exact request for an activation line. A skipped guard, cloned picker result or optimized-away method can prevent matching. Avoid broadening scope. |
| `foreground wait active 6000 -> 30000 ms` | Only this worker call received a longer maximum. Loading controls may remain unavailable. |
| `worker wait timeout` | The engine exceeded the worker's budget. The engine may continue running after the editor gives up. |
| `result superseded` or cancellation | A newer selection or cancellation invalidated the observed request. Retry with one photo and wait for completion. |
| Empty or rejected result | A bitmap, its rectangle, matching request or live view may be missing. The diagnostic cannot identify every rejection reason. |
| `validated foreground delivered to editor` but no visible overlap | Check the clock style and placement with a known working preset. The editor retained a bitmap, while the renderer still controls visible overlap. |
| “Clock is obscured” after delivery | The original placement check can suppress depth after successful segmentation. Try a different crop or subject position that leaves more of the clock visible. This warning occurred in the [follow-up trial](testing.md#follow-up-after-reopening). |
| Editor crash, ANR or persistent freeze | Stop testing and follow [rollback](installation.md#rollback). |

If the depth button is missing or built-in depth also fails, investigate the device's feature support first. This module only addresses the specific timed wait. For a report, include the verified configuration, trigger, duration and redacted outcome. [Contributing](../CONTRIBUTING.md)
