# Albatros40 build status

Last verified: 2026-12-29

## Latest verified build
- Repository: Polat4040/Albatros
- Branch: main
- Latest verified workflow run: 52563046968
- Run URL: https://github.com/Polat4040/Albatros/actions/runs/52563046968
- Head commit: d997067acac7b6b127104873ccafe1b59ee44333
- Result: workflow completed successfully.
- Verified steps: JDK 17 setup, Gradle setup, all configured unit tests, debug APK build, APK structure/checksum verification, artifact upload
- Parser regression tests include quoted attributes with embedded commas/escaped quotes and one-entry-only EXTGRP scoping.
- Artifact: Albatros40-debug-apk (ZIP containing the installable APK and checksum)
- Artifact ID: 18163041899
- Artifact archive size: 5,166,472 bytes
- Artifact archive SHA-256: 46dd5ac6cc672efbf632a5ceb89799cfb21979b20be0640510cc880bf2cecb96
- Artifact expires: 2027-01-28T16:24:57Z
- Download: https://github.com/Polat4040/Albatros/actions/runs/52563046968

## Implemented foundation
- M3U/M3U8 parser and parser unit tests.
- Import local playlists using Android document picker.
- Import HTTP/HTTPS playlist URLs with response and 8 MB size checks.
- Follow at most five HTTP/HTTPS redirects; reject non-HTTP(S) redirect targets and HTTPS-to-HTTP downgrade redirects.
- Channel grouping, search, favourites, and radio-name/group filter.
- Media3 playback through a MediaSessionService.
- Queue metadata, next/previous media-session controls, shuffle and repeat.
- Persist shuffle/repeat preferences and favourites locally.
- Stop playback from the app UI.
- Remember the last selected/playing channel; update the remembered channel as playback moves through the queue. The app highlights the remembered channel on next launch but does not auto-play it.
- Resolve relative, root-relative, and protocol-relative stream URLs in remote playlists against the final URL after HTTP redirects.
- Refresh the last imported playlist from its saved file URI or internet URL with one tap.
- Ignore stale asynchronous playlist download results when a newer playlist has been selected.
- Keep the selected channel highlight synchronized with queue transitions; match the active queue item by media index and stream URL.

## Known limitations
- CI verifies compilation, configured unit tests, APK structure/checksum, and artifact upload. It does not prove runtime behavior on a physical Android device.
- No physical Android device test has been performed.
- This is an independently developed Albatros40 foundation, not a feature-complete Mola Plus replacement.
- Mola Plus YouTube, web browser, voice assistant, navigation/maps, EPG, provider authentication, subtitles/audio track selection, and other features are not yet ported.
- Playlist parsing does not guarantee that a stream is reachable or supported by Media3; provider-specific authentication/DRM and some protocols remain unsupported.

## Mola Plus migration rule
- Mola Plus remains the primary/base application.
- Preserve working Mola Plus features.
- Use Albatros only to replace a feature confirmed missing or broken in Mola Plus.
- Do not merge APK/DEX files. Implement migrations as normal Android source modules and verify them individually.

## Source/tooling blocker
The supplied archives contain compiled APKs and assets, not an original Gradle/Kotlin/Java Android Studio source project. A safe feature migration needs the original source project or a suitable APK decompilation and Android build toolchain. A successful starter-project CI build must not be described as proof of Mola Plus parity.
