# Test methods and results

**Scope** · [One Redmi 13 profile](compatibility.md) · prerelease `1.0.0-experimental` · preview only

The question was whether the editor could use a foreground that arrived after its six-second deadline. We kept the existing engine and clock style, tested a known preset, then selected custom stills with visible foreground subjects. We correlated handler events, service output, worker timings, editor callbacks and visual checks. All published times are relative durations.

## Baseline with the original wait

The baseline measures elapsed time from the editor's hierarchy-processing event to the background result. It includes work around the timed wait. Every row produced a foreground after the original editor had abandoned the request.

| Request | Hierarchy to result | Time after timeout |
|---|---:|---:|
| Earlier photo 1 | 15.004 s | 8.952 s |
| Earlier photo 2 | 14.889 s | 8.844 s |
| Repeat series 1 | 17.081 s | 11.024 s |
| Repeat series 2 | 13.438 s | 7.358 s |
| Repeat series 3 | 10.620 s | 4.514 s |
| Repeat series 4 | 12.544 s | 6.489 s |

For the four repeat runs the interval from handler start to timeout was 6.008, 6.021, 6.009 and 6.003 seconds. Scheduling and logging introduce small differences from the 6,000 ms literal.

## With the extension

The module times the delegated worker get using a monotonic clock. These values exclude picker handling and later UI work. The service separately reported the processing durations in the third column.

| Trial | Worker wait | Service duration | Editor and visual outcome |
|---|---:|---:|---|
| Built-in control | Bypassed | — | Existing foreground and clock overlap worked. Controls responded. |
| Previously failing photo | 13.902 s | 8.942 s | Accepted. Tester confirmed overlap and responsive controls. |
| Uncached photo | 9.146 s | 8.128 s | Accepted with an initialized model. Tester confirmed overlap and responsive controls. |
| Third photo | 9.351 s | 8.378 s | Accepted. The editor later logged `AVOID OPEN`. Visible overlap was unconfirmed. |
| Subsequent selection | Cache hit | — | Correct next photo displayed after the first had completed. |

**Three of three new custom requests reached the original validated callback.** Each wait exceeded six seconds. The module changes how long the editor waits. Different timing origins, inputs and model state preclude a speed comparison between the tables.

The editor kept the picker closed during an attempted switch about 2.1 seconds into processing. A later switch worked. Live cancellation and stale-result races remain open test cases. A configuration error numbered 10109 preceded successful results, so that line alone cannot diagnose this symptom.

## Follow-up after reopening

The initial series left reopening untested. In a later session a fresh editor process initialized both modules, and the built-in preview worked again. Two additional requests reached the original validated callback.

| Selection | Worker wait | Service duration | What the editor displayed |
|---|---:|---:|---|
| Different still | 8.970 s | 7.946 s | After delivery the editor logged `AVOID OPEN` and displayed "Clock is obscured. Can't use depth effect." |
| Previously working photo | 8.945 s | 8.026 s | Visible foreground overlap returned after switching. |

The first result distinguishes successful segmentation from permission to cover the clock. The editor retained its normal placement checks. The exact occlusion threshold was not measured. The same log marker appeared on the third original photo, without a confirmed visual result. Another attempt to open the picker about two seconds into processing remained blocked. We discarded the preview without saving.

## Stability and isolation

- The fresh editor loaded both Vector modules under observation and reported successful registration. No experimental crash or ANR was observed. A few editor helper, field and view exceptions appeared during startup. Their relationship to the module is unknown.
- Maximum sampled resident memory across the three new custom requests was about 654 MiB for the editor and 579 MiB for HyperAI. These are process totals. The trial cannot attribute incremental memory use to the module. The last cumulative frame snapshot reported 60 janky frames out of 1,268.
- The editor APK digest matched before and after activation. The trial made no system APK changes. The package and Vector scope were owner-only. Second Space was excluded. Other recorded Vector scopes matched their baseline.
- Saving, reboot persistence, a real 30-second overrun, long-term stability and emergency recovery under failure remain untested.

## Reproduce a preview trial

1. Verify the [profile](compatibility.md), plan recovery and follow [installation](installation.md). Use a clock and a preset that normally overlap.
2. Start with the preset. Check both overlap and controls. Select a previously failing still and a fresh local still separately. Keep placement comparable.
3. For each, record the worker wait, accepted or rejected outcome and what appears over the clock. A cache hit can skip inference. Separate service time from UI elapsed time.
4. If stable, try changing the photo during processing. Record whether the picker allows it. Stop on instability. Cancel without saving.
5. Share only sanitized durations, outcomes and the relevant module messages. Exclude photos, private paths, identifiers and unfiltered logs.

## Desktop evidence

The existing suite has 22 JVM tests covering policy, correlation, timing and flow fixtures. A separate wall-clock harness schedules real Java futures with simulated completion times.

| Simulated completion | Original desktop observation |
|---:|---|
| 3 s | Same object after 3.047 s |
| 6 s | Same object after 6.006 s |
| 12 s | Same object after 12.007 s |
| 17 s | Same object after 17.004 s |
| 25 s | Same object after 25.003 s |
| 35 s | Timeout after 30.004 s. Underlying task finished later. |

The fixture covers cancellation, interrupted waits, unrelated durations, execution errors, stale IDs and compatibility failures. Android scheduling, ART interception and visual placement require a device. [Run the tests](build.md)
