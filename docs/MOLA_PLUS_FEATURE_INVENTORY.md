# Mola Plus APK inspection and feature inventory

## Inspected input

- File: `Mola-Plus (1).apk`
- Size: 79,530,471 bytes
- SHA-256: `f819ba9f0641e87aa7447b701f1f9b398399b49d7e71b1f4e7158f56ed1fff57`
- ZIP integrity: passed
- APK entries: 1,762
- DEX files: `classes.dex`, `classes2.dex`, `classes3.dex`
- Assets: 747
- Native libraries: 2 (arm64-v8a)
- App ID/package: `dev.akis.player`
- Version: `1.5` (versionCode `18`)
- Android SDK range: minSdk `30`, targetSdk `35`
- Build metadata: Android Gradle Plugin 8.7.3; Gradle 8.9; Kotlin 2.0.21; Java compatibility 17.

This is a compiled APK, not the original Android Studio source project. The inspection confirms the archive is readable; it does not establish that every online service or device-dependent feature currently works.

## Manifest components and permissions observed

The binary Android manifest was parsed. It declares the main activity `dev.akis.player.MainActivity`, plus app-specific car, playback, update, and full-screen components. Named app components include:

- Services: `NormalCarService`, `CarWait`, `FullScreenAppService`, `PlaybackService`.
- Receivers: `CarNear`, `UpdateInstaller$CompleteReceiver`, plus Android/library receivers.
- Providers: `CarStart`, app repair FileProvider, Shizuku provider, and AndroidX car connection provider.
- Additional activities include Google sign-in and Google Play Services support activities.

Important permission groups present include Internet/network state, foreground media playback, wake lock, microphone, fine/coarse location, Wi-Fi state/change, nearby Wi-Fi devices, media audio/video access, notifications, package installation requests, boot completion, Android Auto/Car App navigation/surface permissions, and Shizuku integration. This is a summary, not an instruction to copy every permission into the new app; each must be checked against the feature actually ported and current Android policy.

## Feature inventory from the APK's embedded release notes

The APK contains `assets/release_notes.json` with release notes for versions 4 through 18. The following capabilities are explicitly described there.

### Main app areas
- Live TV / IPTV, including user-added lists and Xtream lists.
- Music and radio playback.
- Web browsing and YouTube integration.
- A driving companion and voice assistant.
- Car-screen and full-screen car modes.
- Map and turn-by-turn navigation.

### Accounts, updates, and settings
- Google sign-in, including phone verification return flow.
- Background update checks and notification-based update/install flow.
- Update settings.
- Installer selection (including KingInstaller) and preservation of car-screen visibility during updates.
- Custom app accent color shared between phone and car screens.
- Miles/kilometers setting.

### TV / IPTV / video
- Separate opening/selection of user-added TV lists.
- Playlist controls for hiding channels or groups, shifting programme times, and setting logo URLs.
- Xtream category/group handling.
- YouTube player controls: quality, playback speed, audio language, subtitles, repeat, next video, and sleep timer.
- Turkish audio/dubbing preference when available.
- Swipe seeking for IPTV movies and YouTube.
- Video scaling modes (fit, zoom, fill).
- Floating/resizable player over the map.

### Audio, radio, and assistant
- Radio resumes the last station.
- Radio resumes after interruptions such as parking sensors or reverse gear.
- Turkish prerecorded assistant voice, with phone speech used for selected online responses.
- Conversational responses, jokes, mood and daily-topic interactions.
- Driving-event awareness for bumps, hard braking, sharp turns, and high speed, with configurable warnings.
- Non-repeating assistant phrases and time-of-day greetings.
- Suggestions based on user preference and time.
- Steering-wheel button mapping for assistant actions (off/next/previous; configurable press behavior).
- Voice input behavior adapted for phone vs. car.

### Maps and navigation
- Current-location display in the map.
- Address search with suggestions.
- Route calculation, including long-distance routes.
- Turn, exit, and lane guidance with spoken instructions.
- Alternative route selection with duration and distance.
- Route overview from the directions card.

### Included assets and integrations observed
- Turkish TV playlist: `assets/turkiye.m3u`
- Radio playlist: `assets/radio.m3u`
- MapLibre style: `assets/map_style.json`
- Assistant voice index and audio assets: `assets/voice/index.json` and `assets/voice/*.ogg`
- Channel logo assets: `assets/logos/`
- Embedded update-check URL references a GitHub repository path for `moris545454/mola-plus`; that repository endpoint returned 404 during this inspection, so it is not treated as an available source repository.
- Other embedded endpoint strings include Open-Meteo, Radio-Browser, SponsorBlock, and YouTube-related APIs.

## Migration rules for Albatros40

1. Mola Plus remains the base application.
2. Do not replace or rewrite a working Mola Plus feature.
3. Verify a missing or failing feature before using Albatros as a fallback.
4. Port only the specific missing/failing capability and its required dependencies.
5. Test the repaired feature and regression-test adjacent Mola Plus features.

## Current limitation / next technical requirement

This inspection gives us a grounded feature checklist and identifies important bundled assets, but a compiled APK does not provide maintainable Kotlin/Java source. Reliable feature-level integration and a new signed APK still require the original Mola Plus source project (and Albatros source for any fallback port), or a full reverse-engineering workflow with Android APK tooling and device testing. The current Albatros40 starter project has not yet been merged with these features.


## Additional uploaded archive inspection — 2026-12-30

The user supplied `sikistirilmis mola.zip` (34,042,881 bytes). Its five top-level entries are:

- `Mola-Plus (1).apk` — 79,530,471 bytes.
- `mola-plus-12.tar.gz` — 779,271 bytes.
- `mola-plus-18.tar.gz` — 779,270 bytes.
- `mola-plus-18.zip` — 780,143 bytes.
- `mola-update.json` — 304 bytes.

The uploaded APK SHA-256 is `f819ba9f0641e87aa7447b701f1f9b398399b49d7e71b1f4e7158f56ed1fff57`, matching the APK previously inventoried above. Its binary manifest was independently parsed and confirms package `dev.akis.player`, versionName `1.5`, versionCode `18`, minSdk `30`, and targetSdk `35`.

### What the archives actually contain

Both TAR.GZ archives contain only nine entries: a README, a GitHub Pages workflow, `index.html`, and two website image assets (`mark.webp` and `screenshot.png`). The ZIP archive `mola-plus-18.zip` contains the same website-only project structure. They do not contain `settings.gradle`, Gradle build files, Kotlin/Java source, Android resources, or an Android Studio project. The version-12 and version-18 website HTML files differ slightly, but both are promotional landing pages, not Android app source.

### Update metadata inconsistency

The supplied `mola-update.json` describes a different release identity: package `me.app.fermataX.auto.mola`, versionName `6.48`, versionCode `636`, minSdk `28`, and an APK size of 339,458,765 bytes with SHA-256 `4cf266eb29e0373a2e4c57487d8f530fb560d96ec4fab9e889804542d6a4c15e`. It names the asset `mola-asistan.apk`. These values do not match the uploaded APK (package `dev.akis.player`, version `1.5`, versionCode `18`, size 79,530,471 bytes, SHA-256 recorded above). Treat this JSON as unrelated or stale metadata until its provenance is confirmed; do not use it to identify or update the uploaded Mola Plus APK.

### Result

The upload confirms that we have the exact compiled Mola Plus 1.5 / versionCode 18 APK and website snapshots, but it does not supply maintainable Android application source. The existing feature inventory remains grounded in the APK's embedded release notes and resources. No app code has been merged into Albatros40 as a result of this archive inspection.
