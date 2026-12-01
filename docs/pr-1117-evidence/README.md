# Folder icon colors — PR #1117

Before/after UI evidence for [TGX-Android/Telegram-X#1117](https://github.com/TGX-Android/Telegram-X/pull/1117).

- Before: upstream base `5d6e6fd0`.
- After: `6a1dd0d4cc9b71cf0c7d525b0d49d71eaa76f601` on `pr/chat-folder-icon-color`.
- Both runs use the same x86_64 Android 16 emulator, account, theme and existing folder colors. No folder color was changed to produce the comparison.
- Screenshots are cropped, without resizing or other pixel changes, to the icon picker and folder tab strip. Conversation content, account details and device identifiers are excluded.

| Surface | Before | After |
| --- | --- | --- |
| Icon picker | ![Before picker](before-picker.png) | ![After picker](after-picker.png) |
| Folder tab strip | ![Before tabs](before-tabs.png) | ![After tabs](after-tabs.png) |

The after picker has an opaque surface and places the no-color/seven-accent row above the bottom system navigation inset. The tab strip displays the same stored folder colors that the before build ignores.

## Build scope

The PR's Latest Debug Java compilation passed. Both comparison APKs assembled successfully with the upstream-base and PR Java/UI sources respectively. Native code was not rebuilt for this visual comparison: seven native libraries were reused from the existing JNI `240.0.0` / LevelDB `6.0.0` bundle, with dependency libraries provided by their AARs. All eleven packaged native libraries are byte-identical between the two comparison APKs.

The isolated worktree needed local build-only setup for Git metadata lookup, the available Gradle wrapper and reused native outputs. These local build adjustments are excluded from the PR. Existing deprecation and dependency D8 warnings were present; this is not a warning-free or full-flavor/native validation claim.

The comparison covers visual rendering and opening/dismissing the picker. It does not cover changing colors on the server, Premium/disabled-folder-tag rejection, older Android versions or the folder settings/editor preview tint, which is outside this PR.


## Bottom placement — follow-up review

Captured on 2026-12-01 with **Settings > Chat Folders > Appearance > Display folders at the top** unchecked. The same folder is active in both builds; its stored colors and the theme are unchanged. The Android gesture navigation area is included below the tabs to show their bottom placement.

| Bottom appearance | Before (`5d6e6fd0`) | After (`6a1dd0d4`) |
| --- | --- | --- |
| Icon with label on active folder | ![Before bottom active label](bottom/before-bottom-active-label.png) | ![After bottom active label](bottom/after-bottom-active-label.png) |
| Icon only | ![Before bottom icons](bottom/before-bottom-icons.png) | ![After bottom icons](bottom/after-bottom-icons.png) |

These are additional visual checks using the same comparison APKs described above; no new source change or rebuild is claimed. The emulator's original application version and top-placement/active-label preference were restored after the check.
