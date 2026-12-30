# DEX class inventory comparison — 2026-12-29

Static DEX class-definition table parsing was performed on the uploaded APKs. This is a structural inventory, not decompiled source and not proof of runtime behavior.

## Class-definition namespaces

| APK | DEX files | Total class definitions | Main app namespace |
|---|---:|---:|---|
| Mola Plus | 3 | 19,877 | `dev.akis.player` (760 definitions) |
| Albatros | 12 | 32,596 | `me.aap.fermata` (3,173 definitions) |

The per-DEX class-definition counts were:
- Mola Plus: classes.dex 8,134; classes2.dex 8,798; classes3.dex 2,945.
- Albatros: combined 32,596 unique definitions across 12 DEX files.

The app namespace counts include generated/synthetic and resource classes; they are not counts of handwritten source files.

## Identified native/runtime libraries

Mola Plus:
- `libj2v8.so` and `libmaplibre.so` under `arm64-v8a`.
- DEX class namespaces include `dev.akis.player`, Media3, Google libraries, and Liskovsoft YouTube integration.

Albatros:
- VLC native stack: `libvlc.so`, `libvlcjni.so`, and `libc++_shared.so` for arm64-v8a, armeabi-v7a, and x86_64.
- Main class namespace `me.aap.fermata`, with add-on packages including web and radio.
- DEX class namespaces include Media3 and Fermata application/add-on code.

## Engineering consequence

The two APKs are structurally different applications with different package namespaces and native/runtime dependencies. Combining their APK ZIP contents or copying DEX files is not a valid integration method. It would create package/resource collisions, manifest conflicts, and native dependency issues.

Recommended route:
1. Treat Mola Plus as the product/feature baseline per the project requirement.
2. Recover its original Gradle source project or obtain permission and a maintainable source distribution from its developer.
3. For Albatros-only capabilities, identify the precise modules and dependency versions from decompilation before any port.
4. Implement feature ports as normal Android modules in Albatros40; do not merge compiled DEX or binary manifests.
5. Keep user-supplied APKs and extracted proprietary assets out of the public Git repository.

## Tooling limitation

The current environment has Java but no JADX, Apktool, AAPT, or Android SDK command-line tools. The DEX header/class-definition tables can be inspected with a small parser, but full class decompilation and binary AndroidManifest decoding require the missing tools. No source-level port has been completed.

## Additional module-level findings from exact DEX class-definition parsing

The DEX class-definition tables were parsed directly (descriptor string table -> type table -> class_defs). This gives exact defined-class counts, unlike raw string matching.

Albatros namespace breakdown (class definitions, including generated/synthetic/resource classes):
- `ui/fragment`: 343
- `media/lib`: 294
- `ui/view`: 272
- `media/service`: 256
- `addon/web/yt`: 186
- `addon/tv/xtream`: 156
- `addon/tv/stalker`: 148
- `addon`: 130
- `addon/web`: 115
- `ui/activity`: 109
- `addon/podcast`: 105
- `addon/tv/m3u`: 101
- `media/engine`: 96
- `addon/radio`: 71
- `addon/tv`: 67
- `ui/smarttop`: 65
- `ui/voice`: 27
- `engine/exoplayer`: 24
- `engine/vlc`: 22
- `vfs/m3u`: 21

Mola Plus has 760 class definitions in `dev.akis.player`; their class names are heavily obfuscated (for example `A0`, `A1`, `A2`). This prevents reliable feature-to-class mapping from names alone. A full decompiler and resource/manifest analysis is needed.

This package distribution shows Albatros has substantial identifiable add-on modules (M3U/Xtream/Stalker TV, radio, podcast, web/YouTube, voice, VLC/ExoPlayer). It is a useful candidate feature inventory, but does not establish that each feature can be transplanted independently or that it is currently working.
