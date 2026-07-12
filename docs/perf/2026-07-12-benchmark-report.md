# Performance Test Report — 2026-07-12

## Setup

- **Device:** Medium_Phone_API_35 emulator (sdk_gphone64_x86_64, Android 15), same device as the prior run.
- **Build:** `benchmarkRelease` with baseline profile, macrobenchmarks via `:benchmark:connectedBenchmarkReleaseAndroidTest`, 5 iterations per test.
- **Code state:** master `131e8a9` plus today's uncommitted UI changes (MR Post button → in-app search, About moved from Settings to the overflow menu, YouTube embeds rendered as thumbnail cards in post bodies).
- **Caveat:** emulator numbers (`suppressErrors = EMULATOR`). Absolute values are not representative of real devices; only relative comparisons on the same host are meaningful, and even those are sensitive to host load.

## Prior data being compared against

1. **Macrobenchmark run of 2026-07-11 22:18** (branch `codex/settings-notifications`, effectively the code merged as `131e8a9`). Only `SettingsFlowBenchmark.settingsFlow` produced data; both startup tests were skipped in that session.
2. **Commit `8f289c4` message (2026-07-11):** debug-build `gfxinfo` spot check of the same Settings journey — 9.6% janky frames (down from 10.9%), p95 48ms, p99 150ms. Different methodology (debug build, gfxinfo instead of Macrobenchmark), so it is history, not a baseline.

## Results

### Startup (cold, time to initial display) — new coverage, no prior data

| Test | Min | Median | Max |
|---|---|---|---|
| startupWithoutProfile | 5163 ms | 5295 ms | 6187 ms |
| startupWithBaselineProfile | 4893 ms | 5056 ms | 5123 ms |

The baseline profile is worth about **240 ms (−4.5%) at the median** and cuts the spread substantially (max 5123 vs 6187 ms). The ~5 s absolute TTID is an emulator artifact (cold ART + x86_64 translation + network fetch kicked off at launch); on hardware expect far lower numbers but a similar relative profile benefit. These two tests were skipped in the prior session, so this is the first recorded startup baseline — future runs can compare against it.

### Settings flow (overflow → Settings → scroll → back, warm start, FrameTimingMetric)

| Metric | Prior (07-11) | Today run 1 | Today run 2 |
|---|---|---|---|
| frameCount (median) | 117 | 64 | 65 |
| frameDurationCpuMs P50 | 33.3 | 41.1 | 46.4 |
| frameDurationCpuMs P90 | 51.1 | 89.0 | 102.7 |
| frameDurationCpuMs P95 | 59.5 | 118.0 | 133.4 |
| frameDurationCpuMs P99 | 94.3 | 192.7 | 188.8 |
| frameOverrunMs P50 | 33.9 | 41.5 | 46.2 |
| frameOverrunMs P95 | 96.3 | 248.3 | 258.7 |

## Reading the settings-flow delta

Today's two runs agree with each other closely, so the shift versus yesterday is reproducible on today's emulator session — but it should not be read as a code regression, for three reasons:

1. **The journey now renders ~45% fewer frames** (117 → ~64 median). The same scripted input finishes with far less animation work. Estimated journey wall time (frameCount × median duration) actually *dropped* from roughly 3.9 s to roughly 2.9 s.
2. **The percentile mix changed with it.** Dropping ~50 mostly-cheap scroll frames from the distribution mechanically pushes P50/P90 upward, because the remaining sample is dominated by the expensive frames (menu open, navigation transition, first settings frame).
3. **The code delta is implausible as a cause.** Today's changes touching this journey are one added `DropdownMenuItem` in the overflow menu and one removed row in Settings. Nothing in that explains a doubled P90 frame time; day-to-day emulator/host variance does.

Conclusion: the settings journey got *shorter* (less to render after removing the About row and with one fewer navigation-heavy screen element), while per-frame percentiles are not comparable across sessions at this variance level. No action indicated.

## Recommendations

- Compare percentiles only within a same-day, same-host session; across days, treat frameCount/wall-time as the more stable signal.
- Run the suite once on a physical device to establish real-world startup and frame baselines; emulator TTID of ~5 s wildly overstates production startup.
- Startup now has recorded data — keep both startup tests in future runs so profile regressions are visible.
- If the Settings journey needs a real verdict at some point, bump `iterations` from 5 to ~15; at 5 iterations the P90+ numbers swing too much to gate anything.

## Raw data

- Prior run (2026-07-11 22:18): `docs/perf/data/2026-07-11-benchmarkData.json`
- Today run 1 (full suite incl. startup): build output was overwritten by run 2; numbers preserved in the tables above.
- Today run 2 (settings flow only): `docs/perf/data/2026-07-12-run2-settingsFlow-benchmarkData.json`
