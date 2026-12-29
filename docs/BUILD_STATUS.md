# Albatros40 build status

Last verified: 2026-12-29

## Latest verified build
- Repository: Polat4040/Albatros
- Workflow run: #307
- Run URL: https://github.com/Polat4040/Albatros/actions/runs/52617608898
- Commit: 8a57ff4bb06abd5cdf214126ad873aa11e569da1
- Result: unit tests, debug APK build, APK structure/checksum verification, and artifact upload all succeeded.
- Added Android Auto media-library search across channel name, category, and TVG ID, with paginated results and search-result count notifications.
- Added pure catalogue search tests for case-insensitive name/category/TVG ID matching and blank-query handling.
- Artifact: Albatros40-debug-apk (ZIP containing the installable APK and checksum)
- Artifact ID: 18184483091
- Artifact archive size: 5,743,790 bytes
- Artifact archive SHA-256: ae2fd4f7962ce524db00c92aa1a2643b5d360927cacf5bf5109ff7bd24722b1a
- Artifact expires: 2027-01-28T21:29:10Z
- Download: https://github.com/Polat4040/Albatros/actions/runs/52617608898
- App version in the next documented build: 1.0.3 (versionCode 4).

## Verification boundary
CI verifies compilation, configured unit tests, APK structure/checksum, and artifact upload. It does not prove runtime behavior on a physical Android device. Android Auto search, browsing, and playback still require end-to-end testing with a compatible phone and car/head unit.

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
- Optional foreground GPS speed warning for Android Auto/phone use, with notification/location permission checks, stale-reading rejection, and speed-accuracy filtering.

## Known limitations
- CI verifies compilation, configured unit tests, APK structure/checksum, and artifact upload. It does not prove runtime behavior on a physical Android device.
- No physical Android device test has been performed.
- This is an independently developed Albatros40 foundation, not a feature-complete Mola Plus replacement.
- Mola Plus YouTube, web browser, voice assistant, navigation/maps, EPG, provider authentication, subtitles/audio track selection, and other features are not yet ported.
- Playlist parsing does not guarantee that a stream is reachable or supported by Media3; provider-specific authentication/DRM and some protocols remain unsupported.
- GPS accuracy metadata is optional on older Android/provider combinations; when unavailable, the validator can only check speed presence, finiteness, non-negativity, and reading age.

## Mola Plus migration rule
- Mola Plus remains the primary/base application.
- Preserve working Mola Plus features.
- Use Albatros only to replace a feature confirmed missing or broken in Mola Plus.
- Do not merge APK/DEX files. Implement migrations as normal Android source modules and verify them individually.

## Source/tooling blocker
The supplied archives contain compiled APKs and assets, not an original Gradle/Kotlin/Java Android Studio source project. A safe feature migration needs the original source project or a suitable APK decompilation and Android build toolchain. A successful starter-project CI build must not be described as proof of Mola Plus parity.
