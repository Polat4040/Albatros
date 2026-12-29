# Albatros40

Albatros40 is the Android app project maintained in this repository.

## Build an APK

The GitHub Actions workflow builds a debug APK automatically when changes are pushed to `main`.

1. Open the **Actions** tab.
2. Select **Android APK Build**.
3. Open the latest successful run.
4. Download the `Albatros40-debug-apk` artifact.
5. Extract the ZIP to get `app-debug.apk`.

You can also start a build manually with **Run workflow**.

## Current project status

- Android Gradle project and GitHub Actions build workflow are configured.
- The current launcher screen is a starter placeholder.
- The Mola Plus feature set has **not yet been integrated**.
- Mola Plus is intended to remain the base app. Existing working features should be preserved; Albatros implementations are fallback sources only for features that are missing or failing.

See [the migration plan](docs/MIGRATION_PLAN.md) before integrating app functionality.

## Project structure

- `app/` — Android application module
- `.github/workflows/android.yml` — automated APK build
- `docs/MIGRATION_PLAN.md` — feature migration and verification rules

## Important

Do not commit signing keys, passwords, API secrets, or private user data. Release signing should be configured with GitHub Actions secrets when a production release is ready.
