# Albatros40 feature migration plan

## Source-of-truth rule

1. Mola Plus is the base application.
2. Keep every Mola Plus feature that works correctly.
3. Identify missing or failing features before changing code.
4. Use the corresponding Albatros implementation only to repair or fill a verified gap.
5. Test each transferred feature and check that unrelated working behavior still works.

## Available inputs and verified findings

- Mola Plus compiled APK inspection is recorded in [MOLA_PLUS_FEATURE_INVENTORY.md](MOLA_PLUS_FEATURE_INVENTORY.md).
- APK archive integrity passed; the inventory records 1,762 entries, 3 DEX files, 747 assets, package `dev.akis.player`, version 1.5 / versionCode 18, minSdk 30, and targetSdk 35.
- The embedded release notes describe IPTV/live TV, music/radio, YouTube/web, maps/navigation, driving assistant, car mode, sign-in, and update functions.
- The current `Polat4040/Albatros` repository has evolved beyond its initial starter screen: it now contains an independently developed M3U/M3U8 import, channel browsing, favourites, radio filtering, and Media3 playback foundation. This is not yet a Mola Plus source migration.
- The APK's embedded update-check reference points to `moris545454/mola-plus`; the corresponding GitHub repository endpoint returned 404 during the follow-up check.
- Additional public GitHub search leads `yazilimvar-design/mola-plus` and `nakkohen34-hash/mola-plus` were checked. Their README files point back to the same `moris545454/mola-plus` releases and promotional site. Searches within those repositories did not surface Android source files or the `dev.akis.player` package. They are not verified source-code mirrors.
- Further GitHub code searches for `dev.akis.player`, `assets/turkiye.m3u`, `CarNear` with `dev.akis`, and `moris545454/mola-plus` returned no matching files. A repository search for "Mola Plus Android IPTV" also returned no repository result.
- The connected GitHub account currently exposes only the `main` branch of `Polat4040/Albatros`.
- A public repository search for `Albatrosates` and `Polat980` returned no matching repositories; this does not prove that a private, renamed, or deleted repository never existed.
- Neither original Android Studio source project is present in the current build workspace. The Albatros compiled APK is also not available in the workspace.
- The current environment has Java but no `jadx`, `apktool`, `aapt`, or local Gradle executable. Therefore full APK decompilation, resource extraction, and reliable repackaging cannot currently be performed here.

## Voice and navigation gap assessment — 2026-12-30

- Mola Plus APK metadata inventory records 610 indexed Turkish voice assets (about 94 minutes total); the inventory explicitly warns that metadata does not establish runtime selection logic or reachable behavior. The audio and scripts are not copied into Albatros40.
- Albatros40 now has a first, independently authored driving-speech layer: pure driving-event/prompt policy, unit tests, Turkish Android TextToSpeech adapter, transient navigation-guidance audio focus, and integration with speed-threshold, threshold-cleared, and GPS-provider-disabled events in the foreground speed-monitor service.
- Repeated prompts are rate-limited per event, while a different safety event is allowed immediately; this prevents a recent GPS message from suppressing a speed warning.
- Workflow #441 verified the initial TTS integration: unit tests, debug APK build, APK structure/checksum verification, and artifact upload all succeeded. See [BUILD_STATUS.md](BUILD_STATUS.md).
- Remaining voice verification: test availability of a Turkish TTS voice, speech output, audio focus with music playback, and service foreground/background/shutdown behavior on physical Android devices. CI compilation is not proof of actual audible speech.
- Navigation remains a separate gap: no map or turn-by-turn route-guidance source module was found in the current repository tree. Do not copy Mola Plus map assets or endpoint assumptions without checking licensing, provider terms, privacy, and current API behavior.
- Safe next implementation sequence: (1) finish regression tests for per-event cooldown behavior, (2) verify TTS and audio-focus behavior on devices, (3) add a separate map/route provider only after selecting a licensed provider and documenting privacy/API constraints. Use newly authored text and system TTS initially; do not redistribute Mola Plus recordings.

## Integration checklist

- [x] Inspect Mola Plus APK archive integrity, DEX count, asset inventory, build metadata, and embedded release notes.
- [x] Record package name, version, SDK range, manifest component families, and important permission groups.
- [x] Inventory feature claims from the APK's embedded release notes.
- [x] Check the embedded Mola Plus GitHub source reference; it returned 404 and is not an available source.
- [x] Search public GitHub for the old Albatros/Mola Plus repository names and inspect the two README-only Mola Plus leads.
- [x] Run additional exact GitHub code/repository searches and inspect available branches.
- [x] Inspect the Albatros40 repository tree and document the current independent playback foundation.
- [ ] Obtain maintainable Mola Plus source, or make the original APK and a full reverse-engineering toolchain available together.
- [ ] Obtain Albatros source/APK to compare only against verified Mola Plus gaps.
- [ ] Verify migrated feature behavior on a device before changing code.
- [ ] Port only a verified missing/failing feature and its required dependencies.
- [ ] Preserve working Mola Plus behavior and regression-test adjacent features.
- [ ] Build the integrated APK.
- [ ] Install and test the integrated APK on a device.
- [ ] Record test results, signing details, and known limitations.

## Safe integration policy

Do not copy the entire Mola Plus manifest, permissions, native libraries, or assets blindly. Each item must be traced to a feature and checked for Android SDK compatibility, licensing, privacy, and runtime requirements. Do not label the starter APK as an integrated release.

## Build output

The GitHub Actions workflow builds the current Albatros40 source and uploads a ZIP artifact named `Albatros40-debug-apk`. The ZIP contains the installable debug APK. The current build includes the M3U/Media3 foundation described in `BUILD_STATUS.md`; it is not the merged Mola Plus application.

## Honest status

The Mola Plus feature inventory is complete at the APK-metadata/release-note level. Albatros40 now has a separately implemented playlist/playback foundation, but feature-by-feature Mola Plus migration and parity are not complete. The blocker remains the absence of accessible Mola Plus source or a complete decompilation/build toolchain, plus device-level verification—not the GitHub Actions build pipeline.


## Follow-up upload inspection (2026-12-30)

The newly uploaded `sikistirilmis mola.zip` was opened and all five entries inspected. The APK is byte-for-byte the same release already inventoried (SHA-256 `f819ba9f0641e87aa7447b701f1f9b398399b49d7e71b1f4e7158f56ed1fff57`): package `dev.akis.player`, version 1.5 / versionCode 18, minSdk 30, targetSdk 35. The three accompanying source-looking archives contain only the Mola+ promotional website (README, Pages workflow, HTML, logo, screenshot), not an Android Gradle/Kotlin/Java project. The included `mola-update.json` identifies a different package/version/artifact and does not match the APK; it is not used as APK metadata. Detailed evidence is recorded in [MOLA_PLUS_FEATURE_INVENTORY.md](MOLA_PLUS_FEATURE_INVENTORY.md).

This resolves the ambiguity about the uploaded archive contents, but does not remove the Android source/toolchain blocker. No app code was changed and no new APK was built from this upload.


## External Android Auto browser research — 2026-12-30

- Reviewed the public `kododake/AABrowser` repository that the user identified as a related Mola/Android Auto development lead.
- Its README describes a dedicated Android Auto WebView browser with tabs, bookmarks, a customizable start page, desktop/mobile user-agent switching, scaling, fullscreen video, and Widevine L3 playback. The README states Android 15+ and explicitly positions use for passengers or while safely parked; it warns the driver not to use it while driving.
- The repository is licensed GPL-3.0. Its source must not be copied into this project casually: any derivative distribution would need to comply with GPL-3.0 obligations. For now, use the public feature descriptions as research input and implement any needed browser capability independently unless the project intentionally adopts GPL-3.0 with the required compliance work.
- The reviewed manifest registers the app as a car launcher/navigation-category activity and accepts HTTP/HTTPS VIEW intents. This is a separate browser application architecture, not a drop-in Mola Plus module.
- `kododake/AAAnything` was identified in the AABrowser README as a separate app-projection/patching tool. Its source/license terms were not established in this review; do not copy or merge its code.
- This review does not establish that either repository is the source of the supplied Mola Plus APK, nor does it recover Mola Plus's missing Android source.
- Integration decision: do not merge AABrowser/AAAnything wholesale into Mola. First compare the actual Mola Plus browser/car-mode behavior against its release-note inventory, then implement only confirmed gaps in the Mola source project when it becomes available. The current Albatros40 starter project remains a separate build and must not be represented as the Mola Plus app.
