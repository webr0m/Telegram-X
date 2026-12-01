# Rebase verification: PR #1117

Base: `7a93ec6ea16da14a215ba6399bf3109730a946c2`. Head: `186f268ff59538a717a36013baeeefdfaaf67e86`.

Five Java variants compiled: Lollipop, Marshmallow, Nop, Qrs, Latest. Latest Debug x86_64 APK assembled on the rebased sources and updated dependency pins. `:app:testLatestDebugUnitTest` completed as `NO-SOURCE` (there is no app unit-test suite). Gradle 9.9.3, JDK 25, Android NDK 30.0.16248370. Local Git metadata adapter and native-target packaging adjustments are excluded from the PR.

## Android renderer fixtures

Android 16 x86_64, fresh emulator without an account. External framework instrumentation instantiates the production `ViewPagerTopView` and draws it onto Android Canvas. These are synthetic renderer fixtures, not screenshots of an authenticated chat list.

![Native widget fixtures](pr1117-renderer.png)

Four paths (icon+label+counter, icon+counter, icon+label, icon alone), two placements (top/bottom), three consecutive states (green, violet, reset) = 24 renders. The 64 assertions verify colored pixels, removal of the previous tint, fallback pixels inside the icon's bounding box, color-only item changes, and unchanged shared bitmap pixels. [Assertion results](pr1117-renderer.txt); [instrumentation source](RendererInstrumentation.java); [build/run scripts](run-renderer.py).

The app JNI and LevelDB libraries were built from current sources; current TDLib/OpenSSL prebuilts were used. Only the calls JNI library was reused from a cached local APK to keep this renderer check bounded. This is not a full native/calls validation. The test APK and application APK are not published as releases.

No new authenticated end-to-end test of picker editing, Premium/tag rejection, or server-side edits is claimed. The before/after UI screenshots in the parent directory remain the historical `5d6e6fd0` / `6a1dd0d4` comparison and have not been recaptured on this head. Older Android runtime variants are not tested here.
