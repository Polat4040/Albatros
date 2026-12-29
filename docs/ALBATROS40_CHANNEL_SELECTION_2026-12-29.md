# Albatros40 channel selection foundation

Date: 2026-12-29

## Implemented
- Imported M3U/M3U8 channel rows are now clickable and keyboard/accessibility focusable.
- Selecting a row highlights it and displays the selected channel name in the status area.
- Selection is reset when a different playlist is loaded.

## Deliberate limitation
This is a channel-selection UI foundation only. It does not open a stream, start audio/video, or claim playback. A playback engine and lifecycle/error handling still need to be integrated and tested.

## Validation
- The preceding commit containing playlist URI persistence passed the GitHub Actions unit-test, debug-APK build, APK-structure verification, and artifact-upload steps (run 35).
- The channel-selection commit is newer and must receive its own CI result before it is considered build-verified.
