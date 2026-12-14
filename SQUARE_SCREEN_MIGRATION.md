# Square-screen fork migration

Baseline: `Hungbocluaqua/hermex-android-port-hermes`, tag `android-v1.1.3`, commit `984fdbddf0a33775b960e71f71e9bf248fd30c70`. Existing fork: `pterodyne/hermex-android`, commit `1ffb942`. Keep the existing public default branch and release assets unchanged while validating this checkout.

## Baseline verification

From `android/`, run `ANDROID_HOME="$HOME/android-sdk" bash ./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain`. The unmodified baseline built and passed 535 JVM tests; the resulting APK passed a ZIP integrity check. This does not validate the target WebUI or device behavior.

## Migration gates

1. Exercise Steer, approval display and explicit response, and reconnect on the target WebUI with a disposable session. Verify that a pending approval can appear when reconnecting; never auto-approve to make a test pass.
2. Port the compact menu, profile picker, reading-mode composer, and theme/accessibility settings in separate patches. Test on a square viewport with touch and keyboard focus. Keep the newer client's network and chat state handling.
3. Compare server registry, secure storage, preferences, and Room database before reusing `com.hermex.android`. Preserving the package ID and signing key is necessary but not enough to migrate data. Exercise an actual upgrade from the existing signed preview with non-sensitive data before advertising an in-place update.
4. Keep Desktop pin/title/model discrepancies out of this migration's success criteria: validate their WebUI responses independently.

Use `upstream/master` for update comparisons without automatically moving the baseline. Preserve upstream attribution and keep pushes to upstream disabled. Do not replace the existing public release until the migration gates are verified.

## Preview 3 upgrade checkpoint

Build a disposable upgrade candidate with `bash ./gradlew -PhermexSquareUpgradeTest=true :app:assembleDebug` from `android/`. This opt-in build uses `com.hermex.android` and version code 34; release variants are disabled. Ordinary builds retain the upstream package ID.

On the near-square emulator, the exact published `v1.0.0-square-preview.3` APK passed its published checksum and matched the upgrade candidate's signing certificate. After installing Preview 3 and seeding fictional appearance settings in its old DataStore, `adb install -r` accepted the candidate, retained the Android UID, and cold-launched. The new store contained the imported palette, font, size and CRT setting. No production account data was used; server configuration, credentials, cached chats, and live WebUI flows were not exercised by this check.

The legacy server handoff was checked separately with a loopback fixture and no credentials. The Connect page opened with the saved legacy address, Test detected that authentication was disabled, and explicit Connect opened Sessions. After a force-stop and cold launch, the app reopened the fixture's session list without onboarding. Existing cookies and headers are not transferred; this test does not verify an authenticated WebUI or stream reconnection.

## Fork change disposition

Compared old fork `60b056f..1ffb942` to the port based on `984fdbdd`. This is a behavioral port, not a cherry-pick of the legacy Android architecture.

| Old fork change | Disposition on the migration branch |
| --- | --- |
| Bottom toolbar experiment (`24fe812`) | Superseded by the compact menu and floating controls from `4a7be5e`; do not restore both navigation systems. |
| Compact menu, profile picker, New Chat (`4a7be5e`, `d2c68bb`) | Port in `f9263d7`, `b19df55`, `2dab358`. Profile switching uses the upstream handler and refreshed the fixture session list on the emulator. |
| Scroll-driven reading mode (`4a7be5e` through Preview 1) | Port in `2b82ced`. One instrumented drag/fling verified hide and automatic return; early tap and draft retention across an observed hide still need a combined test. |
| Palettes, CRT, type, fullscreen (`01d869b`, `518ded5`, `3f76411`) | Port in `d4857d7`, `0b15c2e`, `ef7276e`, `3b2232b`, `f98bebd`. Terminal Amber sessions controls and scanlines were checked on a near-square emulator, not all variants or chat surfaces. |
| Launcher portrait and removed in-app logo tint (`d2c68bb`) | Default launcher port in `64af806`; removed remaining logo tint preview in `f98bebd`. Upstream alternate icons and independent avatar accent remain. |
| Transcript snapshot fix (`d2c68bb`) | Port in `c5a35c0`, retaining upstream row rendering and keys. No claim that the old device crash was reproduced. |
| Legacy Steer (`1ffb942`) | Not transplanted. Upstream Steer, approval delivery and replay remain in place until a separately scoped steering implementation replaces them. |
| Preview release documentation and screenshots (`9e4c3f5`, `41177db`) | Keep the public history intact. Old screenshots are evidence of the old build, not this branch. Update release-facing materials only for a verified replacement. |

Release gate: verify an authenticated connection and explicit approval/reconnect behavior against a disposable WebUI session. The upgrade helper carries appearance and suggests one server address; it does not promise cookie, custom-header, secondary-server, or offline-cache transfer. Treat these as documented limitations, not completed migrations.
