# Albatros40 M3U parser foundation — 2026-12-29

## What was added

The repository now contains an engine-independent M3U/M3U8 metadata parser at:

`app/src/main/java/com/polat/albatros40/media/M3uParser.kt`

The parser currently:
- Reads extended-info (`#EXTINF`) entries.
- Extracts channel/programme title and numeric duration when non-negative.
- Extracts `tvg-id`, `tvg-logo`, and `group-title` attributes.
- Recognizes `#EXTGRP` as a group override for the next entry.
- Ignores comments and incomplete entries.
- Accepts HTTP(S), RTSP, RTMP, UDP, RTP and file URI schemes.
- Handles a UTF-8 BOM and titles containing commas outside quoted metadata.
- Retains parsed attributes in a map for future compatibility.

Four JVM unit tests were added for metadata parsing, group override, invalid/incomplete entries, BOM handling and multiple entries.

## CI update

The Android Actions workflow now runs `gradle :app:testDebugUnitTest` before assembling the debug APK. The workflow result must be checked before claiming the tests pass.

## Scope and limitations

This is a new Albatros40 foundation module, not a port of Mola Plus or Albatros parser code. It does not:
- Download playlists or resolve redirects.
- Parse every vendor-specific M3U extension.
- Fetch logos, EPG data or Xtream/Stalker categories.
- Validate stream availability or codec support.
- Start playback or select VLC/ExoPlayer.

The parser is not yet connected to an app screen or playback service. Mola Plus remains the intended product baseline; the existing placeholder screen is not yet the integrated application. The uploaded Mola Plus APK does not contain a maintainable Gradle source project, so behavior parity cannot be claimed.

## Next steps

1. Confirm CI compiles and runs the unit tests.
2. Add fixture-based coverage from legally reusable M3U examples.
3. Add playlist import and persistence behind a repository interface.
4. Connect parsed entries to a channel list UI.
5. Connect selection to the existing playback abstraction only after its source/runtime contract is available.
6. Verify playback and regression behavior on physical Android devices.
