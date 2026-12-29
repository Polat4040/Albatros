# Albatros40

Albatros40 is an Android application foundation for playlist-based TV and radio playback.

## Build and install the debug APK

The GitHub Actions workflow builds a debug APK automatically when changes are pushed to `main`.

1. Open the [latest Android APK Build run](https://github.com/Polat4040/Albatros/actions).
2. Select the latest successful run.
3. Download the `Albatros40-debug-apk` artifact.
4. Extract the ZIP and install `app-debug.apk` on a compatible Android device.

The artifact is a debug build, not a production-signed release. Android may require allowing installation from the app used to open the downloaded APK.

## Current functionality

- Import local M3U/M3U8 playlists with the Android document picker.
- Import HTTP/HTTPS playlist URLs with redirect validation and an 8 MB size limit.
- Browse channel groups, search channels with relevance-ranked results, and filter favourites or radio-labelled entries.
- Play supported streams through AndroidX Media3.
- Use the playback queue with next/previous, shuffle, repeat, and stop controls.
- Save favourites and shuffle/repeat preferences locally.
- Remember the last playing channel and highlight it when the playlist is restored.

The CI workflow runs parser unit tests, builds the debug APK, verifies its structure, and uploads the artifact. These checks do not replace installation and playback testing on a physical Android device.

## Xiaomi, Samsung, and Huawei background playback

The app includes an in-app manufacturer-aware help screen for Xiaomi/Redmi/POCO (MIUI/HyperOS), Samsung (One UI), and Huawei/HONOR (EMUI and supported HarmonyOS Android-compatibility environments). It explains the vendor battery/autostart settings that may be needed for screen-off playback. The app also uses an Android media playback foreground service and Media3 network wake mode while playback is active.

Vendor menus vary by device and OS version. These steps reduce background-kill risk but cannot guarantee uninterrupted playback on every firmware. Huawei devices without Google Mobile Services can run the Android playback foundation, but Google-dependent features and HarmonyOS versions without Android app compatibility need separate integration and testing.

## Android Auto

Albatros40 exposes its active M3U/M3U8 catalogue through a Media3 media-library session for Android Auto. After importing a playlist in the phone app, the car media browser can browse **Tüm Kanallar**, **Favoriler**, **Son Çalınanlar**, **Radyo**, and category folders, search by channel name/category/TVG ID, select a station, and use the shared playback session for play/pause and track navigation. The same foreground media playback service is used on the phone and in the car.

Android Auto availability and the exact browse presentation depend on the Android Auto/head-unit version and its compatibility policy. The project CI can compile and validate the APK, but a real phone connected to an Android Auto head unit is still required for end-to-end verification. This is a media app surface, not a projection of the phone's full touchscreen UI.

## Mola Plus migration status

Mola Plus is intended to remain the base app. Existing working features must be preserved; Albatros implementations are fallback sources only for features confirmed missing or broken in Mola Plus.

The current Albatros40 repository is an independently developed playback foundation, **not a feature-complete Mola Plus replacement**. YouTube, web browser, voice assistant, maps/navigation, EPG, provider authentication, and several advanced playback features have not yet been ported.

See [the migration plan](docs/MIGRATION_PLAN.md) and [the verified build status](docs/BUILD_STATUS.md) before integrating app functionality.

## Project structure

- `app/` — Android application module
- `.github/workflows/android.yml` — automated APK build
- `docs/MIGRATION_PLAN.md` — feature migration and verification rules
- `docs/BUILD_STATUS.md` — latest verified build and known limitations

## Important

Do not commit signing keys, passwords, API secrets, or private user data. Configure release signing with GitHub Actions secrets only when a production release is ready.
