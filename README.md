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
- Browse channel groups, search channels, and filter favourites or radio-labelled entries.
- Play supported streams through AndroidX Media3.
- Use the playback queue with next/previous, shuffle, repeat, and stop controls.
- Save favourites and shuffle/repeat preferences locally.
- Remember the last playing channel and highlight it when the playlist is restored.

The CI workflow runs parser unit tests, builds the debug APK, verifies its structure, and uploads the artifact. These checks do not replace installation and playback testing on a physical Android device.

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
