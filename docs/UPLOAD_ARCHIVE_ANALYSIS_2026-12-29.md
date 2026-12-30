# Uploaded APK and archive inspection — 2026-12-29

## Files successfully opened

Both user uploads were present in the working runtime and were read successfully.

| Upload | Size | SHA-256 |
|---|---:|---|
| `Albatros sikismis data.zip` | 80,070,306 bytes | `951b36d73d38d946699a3e6644e6cc0003b0c74f1142b3005bb4eeb8f842ca09` |
| `sikistirilmis mola.zip` | 34,042,881 bytes | `a376f589dbabde63f70a718f68ca95349fe560297f088760cb3b5ab9c7f977dc` |

## Albatros archive

- ZIP contains one file: `Albatros.apk`.
- APK size: 159,781,894 bytes.
- APK SHA-256: `55add192b6194e298e28cc105a21443ef57271bc058fe7fe2ea3660a89fe01a2`.
- 1,616 APK archive entries.
- 12 DEX files (`classes.dex` through `classes12.dex`).
- VLC native libraries are present for `arm64-v8a`, `armeabi-v7a`, and `x86_64`.

## Mola Plus archive

- ZIP contains `Mola-Plus (1).apk`, `mola-plus-12.tar.gz`, `mola-plus-18.tar.gz`, `mola-plus-18.zip`, and `mola-update.json`.
- APK size: 79,530,471 bytes.
- APK SHA-256: `f819ba9f0641e87aa7447b701f1f9b398399b49d7e71b1f4e7158f56ed1fff57`.
- 1,762 APK archive entries.
- 3 DEX files.
- Native libraries include `libj2v8.so` and `libmaplibre.so` for `arm64-v8a`.
- The APK is an archive that can be inspected, but its source code is not included as a Gradle project.

## What the two Mola Plus release archives contain

Both `mola-plus-12.tar.gz` and `mola-plus-18.tar.gz` contain only a small static promotional website:
- `.github/workflows/pages.yml`
- `README.md`
- `assets/mark.webp`
- `assets/screenshot.png`
- `index.html`

The accompanying `mola-plus-18.zip` has the same 9-entry website structure. These archives do **not** contain Android Kotlin/Java source, Gradle build files, or a full Android project. They are not the app source code.

## Update metadata caution

The bundled `mola-update.json` reports:
- packageId: `me.app.fermataX.auto.mola`
- versionName: `6.48`
- versionCode: `636`
- apkAsset: `mola-asistan.apk`

This metadata does not match the previously inspected Mola Plus APK identity (`dev.akis.player`, version 1.5 / versionCode 18). Do not use this JSON as the authoritative identity or update configuration for the uploaded APK without resolving the mismatch.

## Current integration status and blocker

- The uploads are now accessible and their archives have been extracted for inspection.
- No original Android source project was found in the uploaded ZIP contents.
- The current runtime has Java but does not have JADX, Apktool, AAPT, Gradle, or Androguard installed. Package installation was attempted but network/DNS access was unavailable.
- The Albatros40 repository's current Android app remains the starter application. A successful CI APK build does not mean either app has been integrated.
- Do not publish either uploaded APK into this public repository. Treat them as user-provided binaries.
- Next engineering step: obtain a compatible APK reverse-engineering toolchain (JADX/Apktool plus Android build tools), inspect both manifests and DEX class/resource references, then create a feature-by-feature port plan. Rebuilding the original applications by simply merging APK archives is not valid.
