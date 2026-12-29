# How the timeout extension works

The tested editor calls `Future.get(6000, TimeUnit.MILLISECONDS)` on a worker. Its private method accepts a Future and a **request ID**. The deadline is a literal inside the method. On an exception the editor logs the failure and creates an empty `SegmentInfo` using that same ID.

A timed get can expire while the submitted computation continues. In the baseline traces the editor disabled depth and the engine later returned a bitmap. The worker had already returned an empty result. The editor had no pending wait to consume the later bitmap.

## Four interception points

All names below start with `com.miui.keyguard.editor.`. [Editor.java](../app/src/main/java/dev/depth/extender/Editor.java) resolves them with the editor's class loader. [DepthModule.java](../app/src/main/java/dev/depth/extender/DepthModule.java) registers them using protective interception.

| Target and signature | When it runs | Module behavior |
|---|---|---|
| `edit.base.WallpaperEditor.processWallpaperInfo(Intent, WeakReference) → WallpaperTypeInfo` | Picker returns | Invalidates any older selection. Observes the original result and remembers a qualifying still using a weak reference. |
| `utils.segment.ImageSegmentHandler$$ExternalSyntheticLambda2.<init>(Future, long)` | Main looper, after the original supplier constructor | Reads the current consumer pair and associates a specific Future and ID with the exact selection and a live callback. |
| `utils.segment.ImageSegmentHandler.segment$lambda$1(Future, long) → SegmentInfo` | Background waiter | Substitutes a delegating Future for a single matched call. The second argument passes through unchanged. |
| `utils.segment.ImageSegmentHandler.segment$lambda$4(SegmentInfo) → void` | After original delivery | Observes whether the editor retained that same bitmap-bearing result after its own checks. |

Both private helpers are static and final. In the verified `classes.dex`, the wait method's code item begins at `0x54f7c8`. The 6,000 literal is at `0x54f7dc` and the timed call at `0x54f7e0`. The [offline structural tool](../tools/verify.py) checks these details against a local copy of the exact build.

## Identifying a still

A new `content` URI must yield the same `WallpaperTypeInfo` later seen in the callback. The module never resolves that URI or opens the photo. Its checks require a live bitmap, type `image`, matting mode 1, subject support, video type 0 and a dormant or absent motion descriptor. The missing frame-count sentinel is -1. Inputs carrying a mask, depth bitmap, extra path, explicit source, AI-generation flag or direct-generation flag are excluded.

The staging path must match the owner AOD cache pattern in [Policy.java](../app/src/main/java/dev/depth/extender/Policy.java). The filename begins with `wallpaper.` followed by 32 lowercase hexadecimal characters and an optional `jpg`, `jpeg`, `png` or `webp` extension. These checks recognize the workflow. A different picker can supply the same workflow. The editor's internal wallpaper enum alone proved unreliable.

The consumer must be the expected editor lambda with a non-initial `WallpaperChangedCallBack`, a live template reference and a cache lookup containing a nonempty key and no result. The original editor uses a time-based ID. [Correlation.java](../app/src/main/java/dev/depth/extender/Correlation.java) additionally requires object identity for the task, consumer pair and selected info. A generation counter invalidates earlier selections. The handoff is synchronized and single-use.

## Waiting and delivery

[WaitFuture.java](../app/src/main/java/dev/depth/extender/WaitFuture.java) checks only its first timed get. For an exact 6,000 ms call, it rechecks eligibility and delegates to the same task with a 30,000 ms maximum. Other units and durations pass through. No extra inference, delay, result replay or global Java hook is involved. The existing executor and main-thread callback remain responsible for work and delivery.

The delegate forwards cancellation, interruption, exceptions and completion. A timeout does not itself cancel the task. A selection change during an already-running get can leave that worker occupied until completion or timeout. The original consumer still checks the ID and validates the bitmap and rectangle. The module never injects a result or overrides a rejection. Up to eight weak delivery observations track whether the same result became `subjectInfo`. A delivery log confirms editor acceptance. Visual overlap needs a preview check.

## Guard order and failure behavior

1. Verify the API, SDK, device, incremental build, UID, process, first package and single-APK path. UID 1000 is shared, so it cannot identify the editor on its own.
2. A one-time background thread checks file metadata, hashes the APK and resolves the full reflection contract. Only successful registration of all four hooks arms the feature. Partial registration triggers best-effort cleanup. An early request can keep its original deadline.
3. On the worker, verify the application, foreground owner, package version, splits, source information and task identity again. The digest is cached for the process lifetime. The module rechecks size and modification time on use.
4. Unsupported conditions skip a request or disarm the feature. Inlining or class-loader changes can prevent a hook from running. The module neither rewrites the APK nor modifies engine authorization, system properties or device features.

See [compatibility](compatibility.md) and [troubleshooting](troubleshooting.md).
