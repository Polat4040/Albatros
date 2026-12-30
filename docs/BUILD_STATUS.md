# Albatros40 build status

## Latest verified build — 2026-12-30
- Workflow run: #454
- Run URL: https://github.com/Polat4040/Albatros/actions/runs/52723490029
- Source commit: 7fd13a3502920477ff469e132a2cce37ac3dda77
- Result: SUCCESS — unit tests, debug APK build, APK structure/checksum verification, and artifact upload all completed.
- Artifact: `Albatros40-debug-apk`
- Artifact ID: 18229582410
- Artifact archive size: 6,681,644 bytes
- Artifact SHA-256: `65fa6a5786527d34b9c1a7280d87ffdc1b53ee7ed2593815bd947fd1c14c012a`
- Artifact expires: 2027-01-29
- Download: https://api.github.com/repos/Polat4040/Albatros/actions/artifacts/18229582410/zip
- Changes: this build contains the source changes at the listed commit; this workflow run itself verifies the existing unit-test suite, APK compilation, APK structure/checksum, and artifact upload. It does not represent a new Mola Plus feature migration.
- Verification boundary: CI does not replace physical-device testing of TTS, audio focus, navigation launch, or Android Auto behavior.

## Latest verified build — 2026-12-30
- Workflow run: #453
- Run URL: https://github.com/Polat4040/Albatros/actions/runs/52723053277
- Source commit: 8f94d292fc90b81f653cf312c577b5d6444825df
- Result: SUCCESS — unit tests, debug APK build, APK structure/checksum verification, and artifact upload all completed.
- Artifact: `Albatros40-debug-apk`
- Artifact ID: 18228732102
- Artifact archive size: 6,681,646 bytes
- Artifact SHA-256: `dd4d2495cde3a98b25d8142c828a076a3ed2e6241df958208c04559986303496`
- Artifact expires: 2027-01-29
- Download: https://api.github.com/repos/Polat4040/Albatros/actions/artifacts/18228732102/zip
- Changes: guarded driving-speech audio-focus release against delayed callbacks from older `QUEUE_FLUSH` utterances by tracking unique active utterance IDs.
- Verification boundary: CI verifies unit tests, compilation, APK structure/checksum, and artifact upload. Turkish voice availability, audio-focus interaction, and foreground/background behavior still require physical-device testing.

## Latest verified build — 2026-12-30
- Workflow run: #451
- Run URL: https://github.com/Polat4040/Albatros/actions/runs/52722554032
- Source commit: 31975ee9c72af5242bfb2a09275c728fb81c85ee
- Result: SUCCESS — unit tests, debug APK build, APK structure/checksum verification, and artifact upload all completed.
- Artifact: `Albatros40-debug-apk`
- Artifact ID: 18228639410
- Artifact archive size: 6,681,357 bytes
- Artifact SHA-256: `f8501e2de7746c3b10c0b2b20753b4115da4f9174631cc7cf2dd5ee7ca2901bf`
- Artifact expires: 2027-01-29
- Download: https://api.github.com/repos/Polat4040/Albatros/actions/artifacts/18228639410/zip
- Changes: strengthened navigation destination tests for the 200-character boundary and query/fragment delimiter encoding; the full navigation test suite passed.
- Verification boundary: CI verifies unit tests, compilation, APK structure/checksum, and artifact upload. Google Maps launch and route handling still require physical-device testing.

## Latest verified build — 2026-12-30
- Workflow run: #446
- Run URL: https://github.com/Polat4040/Albatros/actions/runs/52721288138
- Source commit: 6c38bf7688d253a5a26075c9a940e50d6887b511
- Result: SUCCESS.
- Completed steps: JDK 17 setup, stable debug signing-key restore, Gradle setup, unit tests, debug APK build, APK structure/checksum verification, and artifact upload.
- Artifact: `Albatros40-debug-apk`
- Artifact ID: 18227728088
- Artifact archive size: 6,679,149 bytes
- Artifact SHA-256: `6bfcbbf3c7b438f18f058a80079dce29a912894d7fcd14fb0bce46fc7c06bba5`
- Artifact expires: 2027-01-29
- Download: https://github.com/Polat4040/Albatros/actions/runs/52721288138
- Changes: per-event driving-assistant cooldown policy and regression tests; different safety events are not blocked by another event's cooldown.
- Verification boundary: CI confirms unit tests, compilation, APK structure/checksum, and artifact upload. Turkish voice availability, audio-focus interaction, and foreground/background behavior still require physical-device testing.

## Previous verified build — 2026-12-30
- Workflow run: #441
- Run URL: https://github.com/Polat4040/Albatros/actions/runs/52720861094
- Source commit: 8e2ac3d0bfbc7f9201ea780925731171d1b95678
- Result: SUCCESS.
- Completed steps: JDK 17 setup, stable debug signing-key restore, Gradle setup, unit tests, debug APK build, APK structure/checksum verification, and artifact upload.
- Artifact: `Albatros40-debug-apk`
- Artifact ID: 18228467317
- Artifact archive size: 6,678,981 bytes
- Artifact SHA-256: `4f82c40128c4374516703f022ee02a673f9a08f1ff0c113117f4542c0e44cb64`
- Artifact expires: 2027-01-29
- Download: https://github.com/Polat4040/Albatros/actions/runs/52720861094
- Changes: added a pure driving-assistant event/cooldown policy with unit tests; added a Turkish Android TextToSpeech adapter with navigation-guidance audio attributes and transient audio-focus handling; connected speed-threshold, cleared-threshold, and GPS-provider-disabled events to spoken prompts; declared TTS service visibility in the manifest.
- Verification boundary: CI confirms unit tests, compilation, APK structure/checksum, and artifact upload. Turkish voice availability, audio-focus interaction, and foreground/background behavior still require physical-device testing.


## Latest verified build — 2026-12-30
- Workflow run: #422
- Run URL: https://github.com/Polat4040/Albatros/actions/runs/52717193233
- Commit: 5107088de4cd32a56a2724f8fb82ce295d763824 (build-status documentation update)
- Result: SUCCESS.
- Completed steps: JDK 17 setup, stable debug signing-key restore, Gradle setup, unit tests, debug APK build, APK structure/checksum verification, and artifact upload.
- Artifact: `Albatros40-debug-apk`
- Artifact ID: 18226388104
- Artifact archive size: 6,671,976 bytes
- Artifact archive SHA-256: `c951b170dcb4dd56b5ab9874f933b47908a01602deaf0d3fdc43ce0cee467393`
- Artifact expires: 2027-01-29
- Download: https://github.com/Polat4040/Albatros/actions/runs/52717193233

- Repository: Polat4040/Albatros
- Workflow run: #421
- Run URL: https://github.com/Polat4040/Albatros/actions/runs/52716685446
- Commit: 13785f21f2e924e1f2101dfc3d07fd9312157360 (build-status documentation update)
- Result: SUCCESS.
- Completed steps: JDK 17 setup, stable debug signing-key restore, Gradle setup, unit tests, debug APK build, APK structure/checksum verification, and artifact upload.
- Artifact: `Albatros40-debug-apk`
- Artifact ID: 18226269160
- Artifact archive size: 6,671,975 bytes
- Artifact archive SHA-256: `4ca01ca59c1c486949db630a5d59e980fc944baadc272b21c6642e7d4d914c74`
- Artifact expires: 2027-01-29
- Download: https://github.com/Polat4040/Albatros/actions/runs/52716685446

- Repository: Polat4040/Albatros
- Workflow run: #420
- Run URL: https://github.com/Polat4040/Albatros/actions/runs/52716346368
- Commit: b4094389cd1567319e27cbb0b2adaa39273bf96d (controls ScrollView layout-parameter correction)
- Result: SUCCESS.
- Completed steps: JDK 17 setup, stable debug signing-key restore, Gradle setup, unit tests, debug APK build, APK structure/checksum verification, and artifact upload.
- Artifact: `Albatros40-debug-apk`
- Artifact ID: 18225827786
- Artifact archive size: 6,671,979 bytes
- Artifact archive SHA-256: `e3fff473d656b497aead0cbd7dd219466970baccad84cb3226a28288336e5b3d`
- Artifact expires: 2027-01-29
- Download: https://github.com/Polat4040/Albatros/actions/runs/52716346368

- Repository: Polat4040/Albatros
- Workflow run: #417
- Run URL: https://github.com/Polat4040/Albatros/actions/runs/52712913097
- Commit: 91f2b53390483c60d4ae6cd43055c813a38d0364 (documentation-only source audit)
- Result: SUCCESS.
- Completed steps: JDK 17 setup, stable debug signing-key restore, Gradle setup, unit tests, debug APK build, APK structure/checksum verification, and artifact upload.
- App version: see APK manifest; this documentation-only run did not change app version.
- Artifact: `Albatros40-debug-apk` (installable debug APK ZIP)
- Artifact ID: 18225052680
- Artifact archive size: 6,671,772 bytes
- Artifact archive SHA-256: `afd4f1b9bf1b46e6eb1cf312cd1e1fe4ff3357c0ac7092fe8d29fa25daf835ed`
- Artifact expires: 2027-01-29
- Download: https://github.com/Polat4040/Albatros/actions/runs/52712913097

## Previous verified build — 2026-12-30
- Workflow run: #413
- Run URL: https://github.com/Polat4040/Albatros/actions/runs/52653748196
- Source commit: 56700709fedb7e91489120d4655a6ab872145c4c
- Result: unit tests, debug APK build, APK structure/checksum verification, and artifact upload all succeeded.
- Artifact ID: 18200771338
- Artifact archive size: 6,671,777 bytes
- Artifact archive SHA-256: `90bd23c8753ba8d3b7f309f057b915b2d371bfb594bf25d99fefc716de577611`
- Artifact expires: 2027-01-29

### Changes included in source commit 5670070
- Channel list virtualization with RecyclerView.
- Safe cleanup of recycled channel-logo image requests.
- Shared channel-row type constants and correctly scoped RecyclerView holder.
- Incremental refresh of only the previously selected and newly selected channel rows.
- Synchronization of the selected-row highlight baseline after a full list refresh.

## Previous verified build
- Last previously documented verification: 2026-12-29
- Workflow run: #361
- Run URL: https://github.com/Polat4040/Albatros/actions/runs/52632766191
- Commit: 87a44bd754c84b500e8d39a820aafbbd8de9f32b
- Result: unit tests, debug APK build, APK structure/checksum verification, and artifact upload succeeded.
- App version: 1.1.3 (versionCode 14).
- Artifact: Albatros40-debug-apk (ZIP containing the installable APK and checksum)
- Artifact ID: 18192376080
- Artifact archive size: 5,748,123 bytes
- Artifact archive SHA-256: `95d88619d21e62141e43fde199582b5fb8bea5cd9b644494c9ac8ffc3a72a1b9`
- Download: https://github.com/Polat4040/Albatros/actions/runs/52632766191

## Previous verified build
- Workflow run: #354
- Run URL: https://github.com/Polat4040/Albatros/actions/runs/52631323848
- Commit: 38a4358f23e432ffa5e0ca9a94ce72bfb812d87a
- App version: 1.1.2 (versionCode 13).
- Artifact ID: 18191755775
- Artifact archive size: 5,746,836 bytes
- Artifact archive SHA-256: `cd23eed4c68ba23e1cc2b2d303168bf31ca1df3413928c392c3cf566a02d9e83`

## Previous verified build
- Workflow run: #351
- Run URL: https://github.com/Polat4040/Albatros/actions/runs/52630466435
- Commit: 6f2ab786ba479c6dfbc201ee074a6c77f9a78637
- App version: 1.1.2 (versionCode 13).
- Artifact ID: 18190998055
- Artifact archive size: 5,746,682 bytes
- Artifact archive SHA-256: `87f3d007f9f479e128003e559a9936e00ed3d97195d88a324fccd6abf73b963a`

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
- Channel catalogue is rendered with RecyclerView to virtualize rows; recycled logo requests are cleared, and selection changes refresh only the affected rows when possible.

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

## Additional source audit — 2026-12-30
- Reviewed the current Android Auto catalogue helpers and their unit tests: group normalization, stale group rejection, favourites, recent-history identity matching, search ranking, and overflow-safe pagination have explicit coverage.
- Reviewed shared-playlist URL extraction and redirect validation: only HTTP(S) URLs with a valid host/port and no embedded credentials are accepted; HTTPS-to-HTTP redirects are rejected; unmatched closing punctuation is removed without stripping balanced URL parentheses.
- Checked the repository for TODO/FIXME markers; no matches were returned by GitHub code search.
- Reviewed the CI workflow: pushes to main automatically run unit tests, assemble the debug APK, verify APK structure, generate a SHA-256 checksum, and upload the APK artifact.
- The source audit itself was read-only; no application behavior or version number was changed.
- Repository: Polat4040/Albatros
- Workflow run: #417
- Run URL: https://github.com/Polat4040/Albatros/actions/runs/52712913097
- Commit: 91f2b53390483c60d4ae6cd43055c813a38d0364 (documentation-only source audit)
- Result: SUCCESS.
- Completed steps: JDK 17 setup, stable debug signing-key restore, Gradle setup, unit tests, debug APK build, APK structure/checksum verification, and artifact upload.
- App version: see APK manifest; this documentation-only run did not change app version.
- Artifact: `Albatros40-debug-apk` (installable debug APK ZIP)
- Artifact ID: 18225052680
- Artifact archive size: 6,671,772 bytes
- Artifact archive SHA-256: `afd4f1b9bf1b46e6eb1cf312cd1e1fe4ff3357c0ac7092fe8d29fa25daf835ed`
- Artifact expires: 2027-01-29
- Download: https://github.com/Polat4040/Albatros/actions/runs/52712913097

## Previous verified build — 2026-12-30
- Workflow run: #413
- Run URL: https://github.com/Polat4040/Albatros/actions/runs/52653748196
- Source commit: 56700709fedb7e91489120d4655a6ab872145c4c
- Result: unit tests, debug APK build, APK structure/checksum verification, and artifact upload all succeeded.
- Artifact ID: 18200771338
- Artifact archive size: 6,671,777 bytes
- Artifact archive SHA-256: `90bd23c8753ba8d3b7f309f057b915b2d371bfb594bf25d99fefc716de577611`
- Artifact expires: 2027-01-29

### Changes included in source commit 5670070
- Channel list virtualization with RecyclerView.
- Safe cleanup of recycled channel-logo image requests.
- Shared channel-row type constants and correctly scoped RecyclerView holder.
- Incremental refresh of only the previously selected and newly selected channel rows.
- Synchronization of the selected-row highlight baseline after a full list refresh.

## Previous verified build
- Last previously documented verification: 2026-12-29
- Workflow run: #361
- Run URL: https://github.com/Polat4040/Albatros/actions/runs/52632766191
- Commit: 87a44bd754c84b500e8d39a820aafbbd8de9f32b
- Result: unit tests, debug APK build, APK structure/checksum verification, and artifact upload succeeded.
- App version: 1.1.3 (versionCode 14).
- Artifact: Albatros40-debug-apk (ZIP containing the installable APK and checksum)
- Artifact ID: 18192376080
- Artifact archive size: 5,748,123 bytes
- Artifact archive SHA-256: `95d88619d21e62141e43fde199582b5fb8bea5cd9b644494c9ac8ffc3a72a1b9`
- Download: https://github.com/Polat4040/Albatros/actions/runs/52632766191

## Previous verified build
- Workflow run: #354
- Run URL: https://github.com/Polat4040/Albatros/actions/runs/52631323848
- Commit: 38a4358f23e432ffa5e0ca9a94ce72bfb812d87a
- App version: 1.1.2 (versionCode 13).
- Artifact ID: 18191755775
- Artifact archive size: 5,746,836 bytes
- Artifact archive SHA-256: `cd23eed4c68ba23e1cc2b2d303168bf31ca1df3413928c392c3cf566a02d9e83`

## Previous verified build
- Workflow run: #351
- Run URL: https://github.com/Polat4040/Albatros/actions/runs/52630466435
- Commit: 6f2ab786ba479c6dfbc201ee074a6c77f9a78637
- App version: 1.1.2 (versionCode 13).
- Artifact ID: 18190998055
- Artifact archive size: 5,746,682 bytes
- Artifact archive SHA-256: `87f3d007f9f479e128003e559a9936e00ed3d97195d88a324fccd6abf73b963a`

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
- Channel catalogue is rendered with RecyclerView to virtualize rows; recycled logo requests are cleared, and selection changes refresh only the affected rows when possible.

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

## Additional source audit — 2026-12-30
- Reviewed the current Android Auto catalogue helpers and their unit tests: group normalization, stale group rejection, favourites, recent-history identity matching, search ranking, and overflow-safe pagination have explicit coverage.
- Reviewed shared-playlist URL extraction and redirect validation: only HTTP(S) URLs with a valid host/port and no embedded credentials are accepted; HTTPS-to-HTTP redirects are rejected; unmatched closing punctuation is removed without stripping balanced URL parentheses.
- Checked the repository for TODO/FIXME markers; no matches were returned by GitHub code search.
- Reviewed the CI workflow: pushes to main automatically run unit tests, assemble the debug APK, verify APK structure, generate a SHA-256 checksum, and upload the APK artifact.
- The source audit itself was read-only; no application behavior or version number was changed.

## Navigation handoff implementation — 2026-12-30
- Source commit: 66e8f5057c2662d403740de4da407385730cef42
- Added a destination field and an explicit "ROTAYI HARİTADA AÇ" action in the main screen.
- Destinations are trimmed, limited to 200 characters, reject control characters, and are URL-encoded before opening Google Maps driving directions.
- No location permission is requested by this handoff and no background location tracking is added; route calculation is delegated to the map app/browser after the user taps the action.
- Added unit tests for blank input, trimming/encoding, Unicode, control characters, and length limits.
- CI verification is pending.

## Build #449 — navigation handoff verified
- Workflow: https://github.com/Polat4040/Albatros/actions/runs/52722155956
- Source commit: 0c7f0745912bb919fba456d51c586b9d446a2e0a
- Result: SUCCESS — unit tests, debug APK build, APK structure/checksum verification, and artifact upload all completed.
- Artifact ID: 18229231753
- Artifact name: Albatros40-debug-apk
- Artifact size: 6,681,353 bytes
- Artifact digest: sha256:321fe13b0197c796ac4297fae638cf4973414d27990a99808229958d3a56fbf8
- Artifact expires: 2027-01-29
- Navigation handoff: destination validation and Google Maps driving-directions URL generation; no background location collection.
- Device-level testing of launching an installed maps app remains outstanding.
