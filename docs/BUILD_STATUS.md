# Albatros40 build status

Last verified: 2026-12-29

## Latest verified build
- Repository: Polat4040/Albatros
- Branch: main
- Latest verified workflow run: 52562086029
- Run URL: https://github.com/Polat4040/Albatros/actions/runs/52562086029
- Head commit: 66a1dddd766f53f9c7184d5b79fdd3b32bd94bd3
- Result: workflow completed successfully.
- Verified steps: JDK 17 setup, Gradle setup, unit tests, debug APK build, APK structure/checksum verification, artifact upload
- Artifact: Albatros40-debug-apk (ZIP containing the installable APK and checksum)
- Artifact ID: 18161227857
- Artifact archive size: 5,166,469 bytes
- Artifact archive SHA-256: 70942b10c07854c3c035e321a1579dc01efee99ab57ef374db0540615065e6d4
- Artifact expires: 2027-01-28T16:19:50Z
- Download: https://github.com/Polat4040/Albatros/actions/runs/52562086029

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
