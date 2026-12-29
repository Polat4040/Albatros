# Albatros40 M3U import screen — 2026-12-29

## Implemented

The main activity now has a basic playlist-import screen:
- Opens Android's system document picker with `ACTION_OPEN_DOCUMENT`.
- Reads the selected file as UTF-8 through the Storage Access Framework.
- Passes its text to the engine-independent `M3uParser`.
- Displays the number of parsed entries.
- Groups channel rows by `group-title` / `#EXTGRP`, with an "Diğer" fallback.
- Shows parse/read errors without crashing the activity.

No broad storage permission is requested; the user selects the individual file through Android's document picker.

## Explicitly not implemented yet

- No stream playback is started when a row is tapped.
- No M3U URL/network import or playlist refresh.
- No saved playlist library or persistent channel favourites.
- No EPG, logo image loading, Xtream/Stalker, or parental controls.
- No VLC/ExoPlayer integration.
- This is not yet a Mola Plus feature migration and does not replace the Mola Plus app.

## CI evidence

The parser-foundation revision completed the GitHub Actions workflow successfully, including:
- `Run unit tests`
- `Build debug APK`
- `Verify APK structure and create checksum`
- `Upload installable APK`

That run validates the parser tests and starter app build at its commit. The newer UI-import revision has its own workflow run and must be checked separately before declaring that exact revision built successfully.

## Next steps

1. Confirm the UI-import revision builds successfully.
2. Add parser fixtures for additional playlist dialects.
3. Add a persistent playlist repository and safe file re-open behavior.
4. Add channel selection and playback behind an engine interface.
5. Test real M3U files and stream playback on Android devices.
