# PR #1122: review verification

Source: `f6542f921806293e719771bf39723edeb771970b`, based on official `7a93ec6e`. Date: 2026-12-03.
Application APKs were built from the working tree before committing; final
source-file hashes and APK/library hashes are recorded in [validation.json](validation.json).

## Results

| Runtime | Application flavor | Compatibility assertions |
| --- | --- | ---: |
| Android 4.1 / API 16, x86 | Legacy | 1,629 |
| Android 9 / API 28, x86_64 | Nop | 1,628 |
| Android 16 / API 36, x86_64 | Latest | 1,628 |

Each run covers 80 production-widget combinations: light/dark, LTR/RTL,
glass/solid, 2–6 shortcuts and 320/600 dp widths. Assertions check actual
physical placement and reading order, 48 dp targets, actionable full labels,
button roles and selected state. Each runtime also performs 900 rebuilds,
30 menu cycles and retained-heap checks after draining animation callbacks.
These are production-component fixtures; API 16 and 28 have no signed-in account.

All three runtimes fetched and parsed live HTTPS BBC RSS and queried the
calls protocol. Modern flavors returned native engine versions; Legacy
correctly reported calls unavailable, as specified by upstream configuration.
These queries do not start voice calls.

The authenticated API 36 run passed 85 functional checks across all eight
destinations, source editing/disable/exclusion, live RSS, keyboard insets and
navigation settings. A separate 135-transition run retained the same Main
controller and a bounded stack. The model suite passed 11,901 assertions,
including 2,000 edit sequences. Settings and sources were restored by the harness.

Legacy, Lollipop, Marshmallow, Nop, Qrs and Latest Java compilation passed.
Legacy x86, Nop x86_64 and Latest x86_64 APKs assembled with app JNI, LevelDB
and the applicable calls JNI targets built from current pinned sources.
TDLib/OpenSSL use the official repository's pinned LFS prebuilts. No calls
library was copied from an older APK. All 33 dependency commits were verified.
Windows checkout differences were restricted to unused long-path test assets
and text materializations of two OpenSSL symlinks, verified against their Git blobs.
APK signatures and alignment passed. `testLatestDebugUnitTest` was **NO-SOURCE**.

`NewApi` lint with AGP 9.5.3, minSdk 16, all eleven PR Java files and original
compiled dependency models found **0 errors**, with 2 pre-existing
`UnknownIssueId` warnings in unchanged Gradle configuration. The full-project
Gradle lint attempt was stopped during prolonged source-path collection on
Windows; this scoped result is not a full-project lint pass. Relative model
paths and an explicit empty generated-source directory avoid that traversal
in the focused check. Local build/lint adapters are excluded from the PR.

## Corrections and performance

- Reuse paths, rectangles, highlights and snapshot canvases during drawing.
- Software rounded clipping on API 16–17, where hardware clipping is unavailable.
- Native layout direction from API 17, with manual mirroring only on API 16;
  this prevents double mirroring and preserves accessibility reading order.
- Explicit button roles for navigation tabs.

The strengthened RTL test failed against the intermediate pre-fix APK and
passed on the final APKs. In a warmed API 36 microbenchmark of 2,000 production
`HomeNavigationBar.onDraw` calls, Java allocations fell from **14,000 to 0**.
This measures the drawing method, not whole-app frame rate. Timing varied under
host load; no CPU/frame-rate improvement is claimed. Heap deltas for the bounded
soaks are included in the raw reports; background account caches affect API 36.

## UI evidence

The [before screenshot](https://raw.githubusercontent.com/webr0m/Telegram-X/56eed1b7e1889c95fb8293fa1755e7132ef284d5/docs/home-navigation-news-evidence/before.png)
remains the unchanged official-main baseline. [After](after.png),
[navigation settings](navigation-settings.png), [News sources](news-sources.png)
and the [menu recording](menu.mp4) were recaptured on the final feature build.
Chat content and Profile portrait are hidden temporarily by the external
harness; no account names, message text, portraits or account identifiers are published.

## Reproduction and boundaries

Exact [compatibility harness](CompatInstrumentation.java),
[functional/stress harness](HomeNavigationInstrumentation.java), model test,
raw reports and hashes are attached. JDK 25, Gradle 9.9.3, SDK/build tools 37,
NDK 30.0.16248370 for modern flavors and 23.2.8568313 for Legacy.
There were no fatal errors in the filtered buffers of successful runs.

Coverage is bounded: authenticated end-to-end navigation was exercised on API 36;
older runtimes use component fixtures. Real voice calls, ARM runtime/assembly,
release/R8 and manual TalkBack testing are not claimed. The renderer/menu soak
does not substitute for prolonged field testing. The optional core-navigation
design still needs maintainer review under the contribution guide.
