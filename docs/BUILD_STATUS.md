# Albatros40 build status

Last verified: 2026-12-29

## Latest verified build
- Repository: Polat4040/Albatros
- Latest verified workflow run: 52610544333 (run #282)
- Run URL: https://github.com/Polat4040/Albatros/actions/runs/52610544333
- Head commit: a0b773d7534fc220ac85b65392aba50b950d6976
- Commit: Test Android Auto catalogue pagination
- Result: unit tests, debug APK build, APK structure/checksum verification, and artifact upload all succeeded.
- Android Auto catalogue pagination is delegated to a pure helper with bounds and overflow handling; tests cover normal pages, negative page values, non-positive page size, out-of-range pages, and very large offsets.
- The playback service now uses the shared catalogue group-normalization helper.
- Artifact: Albatros40-debug-apk (ZIP containing the installable APK and checksum)
- Artifact ID: 18183170698
- Artifact archive size: 5,736,000 bytes
- Artifact archive SHA-256: 2f2c710ae0d7e55d8e0a6eae97029571e600e1cf62fec540f8cbb586b2d379a9
- Artifact expires: 2027-01-28T20:48:18Z
- Download: https://github.com/Polat4040/Albatros/actions/runs/52610544333

## Latest verified build
- Repository: Polat4040/Albatros
- Latest verified workflow run: 52607534218 (run #275)
- Run URL: https://github.com/Polat4040/Albatros/actions/runs/52607534218
- Head commit: d8ed04f101b0dd388bcb65f1e68ba864648bb39b
- Commit: Remove duplicate Activity onDestroy override
- Result: unit tests, debug APK build, APK structure/checksum verification, and artifact upload all succeeded.
- Activity teardown removes pending retry/timer callbacks, cancels automatic retry, detaches the player listener, clears the PlayerView reference, and releases only the Activity's MediaController future. The playback service is intended to remain independent.
- Artifact: Albatros40-debug-apk (ZIP containing the installable APK and checksum)
- Artifact ID: 18179589956
- Artifact archive size: 5,735,991 bytes
- Artifact archive SHA-256: 56f41f89b842e5eb26c14a9b816acb3c1a4fe859e9b2bd6129edff71a6074989
- Artifact expires: 2027-01-28T20:31:27Z
- Download: https://github.com/Polat4040/Albatros/actions/runs/52607534218

- Repository: Polat4040/Albatros
- Branch: main
- Latest verified workflow run: 52605965462 (run #268)
- Run URL: https://github.com/Polat4040/Albatros/actions/runs/52605965462
- Head commit: b26c8b15a957abe47cf356c034a49b5c66dfb22d
- Commit: Correct invalid repeat-mode cycling expectation
- Result: unit tests, debug APK build, APK structure/checksum verification, and artifact upload succeeded.
- Repeat mode is now handled by a small pure helper: OFF → ALL → ONE → OFF; invalid stored modes normalize to OFF, and labels are tested.
- The speed-warning path rejects missing, non-finite, negative, stale, and (when provided by Android) insufficiently accurate GPS speed readings. Speed accuracy must be finite and at most 5 m/s; reading age must be 0–10 seconds.
- The speed trigger also rejects non-finite and negative values and retains the 100 km/h warning / 95 km/h reset hysteresis.
- App version remains 1.0.2 (versionCode 3).
- Artifact: Albatros40-debug-apk (ZIP containing the installable APK and checksum)
- Artifact ID: 18181505907
- Artifact archive size: 5,734,940 bytes
- Artifact archive SHA-256: 1fd1bdf6c376e2252e17b7efc655a93553a369830b1f29c702cf5e3a31471417
- Artifact expires: 2027-01-28T20:22:36Z
- Download: https://github.com/Polat4040/Albatros/actions/runs/52605965462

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
