# Albatros media and radio module inventory — 2026-12-29

This report compares class-definition namespaces and packaged native libraries from the uploaded Albatros and Mola Plus APKs. It is a static inventory, not a decompilation or runtime test.

## Albatros application namespaces

The DEX class-definition inventory contains 3,173 classes under `me.aap.fermata`. The largest relevant areas include:

| Namespace | Class definitions |
|---|---:|
| `addon.tv` | 472 |
| `media.lib` | 294 |
| `media.service` | 256 |
| `addon.web` | 305 |
| `addon.podcast` | 249 |
| `media.engine` | 96 |
| `addon.radio` | 71 |
| `media.audio` | 44 |
| `engine.exoplayer` | 24 |
| `engine.vlc` | 22 |
| `vfs.m3u` | 21 |
| `media.net` | 22 |

Counts include generated, synthetic, and resource classes. They are package-level inventory counts, not counts of independent features.

## Albatros native playback libraries

The uploaded Albatros APK packages VLC JNI/native libraries for three ABIs:
- `arm64-v8a`: `libvlc.so`, `libvlcjni.so`, `libc++_shared.so`
- `armeabi-v7a`: same three libraries
- `x86_64`: same three libraries

This confirms VLC binaries are packaged. It does not prove which streams/codecs work on a particular device or that the libraries can be dropped into another app without adapting their Java/Kotlin bindings, manifest, resources, and native loading configuration.

## Mola Plus playback-related evidence

The uploaded Mola Plus APK packages:
- `libj2v8.so` for `arm64-v8a`
- `libmaplibre.so` for `arm64-v8a`

The Mola Plus DEX inventory has 760 classes under `dev.akis.player`, but many class names are obfuscated. This makes reliable name-only mapping of its playback implementation impractical with the currently available tools.

The Mola Plus packaged release notes describe IPTV, radio, YouTube, and playback controls, including radio resumption after interruptions. Those notes are developer-authored descriptions, not independent runtime verification.

## Recommended Albatros40 architecture

Keep Mola Plus as the product baseline and make playback engine choice an internal implementation detail:

1. Define a neutral media-source model for M3U entries, Xtream categories, radio streams, and local media.
2. Keep playlist parsing and category/group management independent from the playback engine.
3. Put playback behind a small engine interface (prepare, play, pause, seek where supported, stop, current state, error reporting).
4. Evaluate VLC as an optional engine only after its bindings, ABI coverage, licensing obligations, and Android lifecycle integration are understood. Do not copy native libraries alone.
5. Preserve the existing Mola Plus player path until an alternative passes device-level regression tests.
6. Implement radio interruption recovery as a session/state policy, not as logic tied to a single screen.
7. Test network loss, stream reconnect, audio focus, Bluetooth/headset changes, car reverse/parking-sensor interruptions, background playback, and process recreation.

## Verification limits and next blocker

The current environment has no JADX, Apktool, AAPT, Android SDK, or Gradle installation, and no source project was found in the uploaded archives. Therefore this inventory cannot establish method-level compatibility or safely produce a feature port.

A genuine port requires the original Mola Plus Android source/Gradle project or a legally and technically complete reverse-engineering toolchain, followed by source-level adaptation and device testing. Merging APK ZIP contents or copying DEX/native files is not a valid integration method.
