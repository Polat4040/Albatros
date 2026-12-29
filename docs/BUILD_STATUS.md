# Albatros40 build status

Last verified: 2026-12-29

## Latest verified build
- Repository: Polat4040/Albatros
- Branch: main
- Latest verified workflow run: 52580288280
- Run URL: https://github.com/Polat4040/Albatros/actions/runs/52580288280
- Head commit: 1e574190a97d4a1359e7076fb241659b92bf037d
- Result: workflow completed successfully.
- Verified steps: JDK 17 setup, Gradle setup, all configured unit tests, debug APK build, APK structure/checksum verification, artifact upload
- The latest change extracts playlist URLs from both shared EXTRA_TEXT and EXTRA_SUBJECT and includes unit tests for body/subject fallback, punctuation cleanup, and FTP rejection.
- Artifact: Albatros40-debug-apk (ZIP containing the installable APK and checksum)
- Artifact ID: 18170745714
- Artifact archive size: 5,705,216 bytes
- Artifact archive SHA-256: bc589ec5f414db75e4493570585d887ae867edb24e238d10f991b54d78e8acf1
- Artifact expires: 2027-01-28T17:58:29Z
- Download: https://github.com/Polat4040/Albatros/actions/runs/52580288280

## Implemented foundation
- M3U/M3U8 parser and parser unit tests.
- Import local playlists using Android document picker.
- Import HTTP/HTTPS playlist URLs with response and 8 MB size checks.
- Follow at most five HTTP/HTTPS redirects; reject non-HTTP(S) redirect targets and HTTPS-to-HTTP downgrade redirects.
- Allow cleartext traffic for legacy HTTP playlist/stream providers; prefer HTTPS because HTTP traffic is unencrypted.
- Channel grouping, search, favourites, and radio-name/group filter.
- Media3 playback through a MediaSessionService.
- Queue metadata, next/previous media-session controls, shuffle and repeat.
- Persist shuffle/repeat preferences and favourites locally.
- Stop playback from the app UI.
- Remember the last selected/playing channel; update the remembered channel as playback moves through the queue. The app highlights the remembered channel on next launch but does not auto-play it.
- Resolve relative, root-relative, and protocol-relative stream URLs in remote playlists against the final URL after HTTP redirects.
- Refresh the last imported playlist from its saved file URI or internet URL with one tap.
- Ignore stale asynchronous playlist download results when a newer playlist has been selected.
- Read and parse local document-provider playlists on a background thread so slow providers do not block the UI; discard stale results after a newer import or Activity teardown.
- Keep the selected channel highlight synchronized with queue transitions; match the active queue item by media index and stream URL.
- Accept shared M3U/M3U8 playlists from other apps through ACTION_SEND and ACTION_SEND_MULTIPLE, including EXTRA_STREAM and ClipData URI sources.
- Open direct HTTP/HTTPS M3U/M3U8 links through ACTION_VIEW; also accept content/file ACTION_VIEW URIs.
- Combine multiple shared playlist files into one session-only playlist with a combined 8 MB size cap.
- Accept playlist links shared as text and safely follow only HTTP/HTTPS redirects without HTTPS downgrade.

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
