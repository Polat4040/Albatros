# Albatros40 build status

Last verified: 2026-12-29

## Latest verified build
- Repository: Polat4040/Albatros
- Workflow run: #339
- Run URL: https://github.com/Polat4040/Albatros/actions/runs/52627368470
- Commit: 489d1010ae84c64b31fc1b888e7d57fc7f150dec
- Result: unit tests, debug APK build, APK structure/checksum verification, and artifact upload succeeded.
- App version: 1.0.6 (versionCode 7).
- M3U URL validation: network stream URLs with ports outside 0–65535 and file URIs with explicit ports are rejected; regression tests cover the maximum valid port and invalid HTTP/RTSP/file URI ports.
- Playlist import reliability: failed or empty single-file, remote URL, and multi-file imports preserve the currently displayed playlist and selected channel. Saved refresh sources are changed only after at least one valid channel is imported.
- Android Auto: channel identity encoding uses length-prefixed fields before SHA-256 hashing to prevent separator collisions. Browsing, favourites, recents, radio, groups, and search use normalized category metadata.
- Artifact: Albatros40-debug-apk (ZIP containing the installable APK and checksum)
- Artifact ID: 18190206504
- Artifact archive size: 5,744,898 bytes
- Artifact archive SHA-256: `d5b496e9afce6e42d00e20998b34de262327d029fa0bb19d8aacd97c2cd1315f`
- Download: https://github.com/Polat4040/Albatros/actions/runs/52627368470


## Next candidate build
- App version: 1.0.7 (versionCode 8).
- Tightens M3U network-stream port validation: an omitted port or a port from 1 through 65535 is accepted; port 0 and out-of-range ports are rejected. File URIs continue to reject explicit ports.
- Regression tests include zero, maximum valid, and out-of-range ports.
- This change is awaiting CI verification; do not treat it as a verified release until the workflow succeeds.


## Next candidate build
- App version: 1.0.8 (versionCode 9).
- Remote playlist URLs and URLs received through Android sharing now reject port 0 and ports outside 1–65535 while allowing omitted ports.
- Regression tests cover invalid ports and confirm shared-link extraction skips invalid candidates and selects the next valid HTTP(S) URL.
- This change is awaiting CI verification; do not treat it as a verified release until the workflow succeeds.

## Verification boundary
CI verifies compilation, configured unit tests, APK structure/checksum, and artifact upload. It does not prove runtime behavior on a physical Android device. Android Auto search, browsing, and playback still require end-to-end testing with a compatible phone and car/head unit.

## Implemented foundation
- M3U/M3U8 parser and parser unit tests, including malformed authority/port checks.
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
- Preserve the active playlist and saved refresh source when local, remote, or multi-file imports contain no readable channel entries.
- Keep the selected channel highlight synchronized with queue transitions; match the active queue item by media index and stream URL.
- Accept shared M3U/M3U8 playlists from other apps through ACTION_SEND and ACTION_SEND_MULTIPLE, including EXTRA_STREAM and ClipData URI sources.
- Open direct HTTP/HTTPS M3U/M3U8 links through ACTION_VIEW; also accept content/file ACTION_VIEW URIs.
- Combine multiple shared playlist files into one session-only playlist with a combined 8 MB size cap.
- Accept playlist links shared as text and safely follow only HTTP/HTTPS redirects without HTTPS downgrade.
- Optional foreground GPS speed warning for Android Auto/phone use, with user acknowledgement, notification/location permission checks, stale-reading rejection, and speed-accuracy filtering.
- Favourites manager, recent-play history, playlist statistics, M3U export for all/favourites/visible channels, selected-channel sharing, sleep timer, duplicate filtering, sorting, compact view, and collapsible groups.
- Android Auto browsable media-library catalogue with all channels, favourites, recent channels, radio, categories, pagination, and search.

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
