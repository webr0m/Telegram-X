# Optional navigation and personal News: emulator evidence

Base: `7a93ec6ea16da14a215ba6399bf3109730a946c2`.
Feature source: `bc3fbdc1c295eca74aa6b696eb6f63fcfe2aaabd`.

The before APK was built with product sources exactly matching upstream main.
The after APK was built from the feature working tree before committing it;
`validation.json` records the final source and APK hashes. No APK is published
as a release by this evidence branch.

## Before and after

Android 16 x86_64 emulator, same account/theme and root screen. The external test
harness temporarily hides chat content and the Profile avatar before capture.
These are privacy-masked screenshots of the running app, not a populated chat
list or an assertion that the blank profile image is the production default.
No chat names, messages, account portraits, or account identifiers are published.

| Upstream main | Bar enabled |
| --- | --- |
| ![Before](before.png) | ![After](after.png) |

[Long-press menu recording](menu.mp4) (5.4 seconds, same privacy fixture).
This demonstrates the running menu, not a port of Telegram's full animation or
refraction engine. [Navigation settings](navigation-settings.png) and
[News sources](news-sources.png) show the production editors. The source editor
uses one temporary public BBC RSS source with followed channels disabled.

## Checks

- Lollipop, Marshmallow, Nop, Qrs, Latest Java compilation passed.
- Latest Debug x86_64 APK assembled for both baseline and feature sources.
- `:app:testLatestDebugUnitTest` completed as **NO-SOURCE**: this is not a passing
  unit-test suite.
- [85 external framework-instrumentation checks](homebar-validation.txt): all
  eight destinations, root identity/back-stack size, nested settings visibility,
  settings switch, keyboard insets, menu, preserved tab views on theme refresh,
  account-isolated sources, live HTTPS RSS, disabled RSS removal, explicitly
  disabled followed-channel exclusion, XML/URL/date/size validation.
- [11,901 model assertions](model-test.log), including 2,000 edit sequences:
  bounds, uniqueness, replacement swaps, invalid/fork-only destinations,
  immutable previous state, and persisted normalization.
- No fatal errors in the filtered Android runtime buffers for these runs.
- New Java lines fit 100 columns; XML/JSON parse; original tab artwork matches
  its credited Telegram source byte for byte; `git diff --check` passed.

[Instrumentation source](HomeNavigationInstrumentation.java) and
[model source](BottomNavigationConfigTest.java) are external harnesses, not
test-only changes in application sources. Temporary preferences/sources were
restored after each run.

## Build and coverage limits

JDK 25, Gradle 9.9.3, Android SDK/build tools 37, NDK 30.0.16248370. Local-only
Git metadata adaptation and renderer packaging changes are excluded from the
feature commit. The APK uses current pinned TDLib/OpenSSL prebuilts and current
app/LevelDB JNI sources, but reuses a cached calls JNI library. Java-only checks
for the four older flavors exclude native dependency tasks. These are not full
native/calls builds, call tests, or APK builds for those four flavors.

API 16/Legacy and older Android runtimes, full accessibility, payment/calls,
exhaustive theme/RTL configurations and long-running performance/memory tests
are not validated here. News is a personal channel/RSS/Atom timeline, without
Telegram's recommended-feed service. The glass effect is adapted bitmap blur.
This remains a draft design proposal pending maintainer direction on core UI
scope, not a claim of complete contribution-guide compliance or merge readiness.
