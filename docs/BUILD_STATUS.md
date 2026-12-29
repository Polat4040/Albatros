# Albatros40 build status

Last verified: 2026-12-29

## Latest verified build
- Repository: Polat4040/Albatros
- Workflow run: #357
- Run URL: https://github.com/Polat4040/Albatros/actions/runs/52632245010
- Commit: 7b4f7aaddc7c67248e44ddafd715a42fb2bb45fb
- Result: unit tests, debug APK build, APK structure/checksum verification, and artifact upload succeeded.
- App version: 1.1.3 (versionCode 14).
- Playback resumption now resolves the last played channel using its saved stable media ID and stream URL, with a unique URL/title fallback for legacy records. Ambiguous or stale records are rejected rather than selecting the wrong channel. Resumption is handled only when Android/Media3 explicitly requests it; service creation alone does not trigger autoplay.
- Artifact: Albatros40-debug-apk (ZIP containing the installable APK and checksum)
- Artifact ID: 18190024875
- Artifact archive size: 5,747,940 bytes
- Artifact archive SHA-256: `75dbd2221cb75454c20436225052ab61a8f99144534db164c005fe8e68285138`
- Download: https://github.com/Polat4040/Albatros/actions/runs/52632245010

## Previous verified build
- Workflow run: #354
- Run URL: https://github.com/Polat4040/Albatros/actions/runs/52631323848
- Commit: 38a4358f23e432ffa5e0ca9a94ce72bfb812d87a
- App version: 1.1.2 (versionCode 13).
- Artifact ID: 18191755775
- Artifact archive size: 5,746,836 bytes
- Artifact archive SHA-256: `cd23eed4c68ba23e1cc2b2d303168bf31ca1df3413928c392c3cf566a02d9e83`
- Download: https://github.com/Polat4040/Albatros/actions/runs/52631323848

## Previous verified build
- Workflow run: #351
- Run URL: https://github.com/Polat4040/Albatros/actions/runs/52630466435
- Commit: 6f2ab786ba479c6dfbc201ee074a6c77f9a78637
- App version: 1.1.2 (versionCode 13).
- Artifact ID: 18190998055
- Artifact archive size: 5,746,682 bytes
- Artifact archive SHA-256: `87f3d007f9f479e128003e559a9936e00ed3d97195d88a324fccd6abf73b963a`
- Download: https://github.com/Polat4040/Albatros/actions/runs/52630466435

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
