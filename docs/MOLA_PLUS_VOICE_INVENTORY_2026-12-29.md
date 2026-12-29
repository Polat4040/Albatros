# Mola Plus voice and release-note inventory — 2026-12-29

This report summarizes metadata read directly from the uploaded Mola Plus APK. It does not copy audio or redistribute voice scripts.

## Release notes

The APK contains `assets/release_notes.json` with 15 entries, versions 4 through 18. The notes describe a progression of features including:
- TV, music, radio, web, driving companion and voice assistant;
- Google sign-in and background update/install handling;
- playlist controls, Xtream categories and YouTube playback controls;
- radio resume after interruptions;
- Turkish prerecorded assistant speech and driving-event responses;
- map search, route calculation, spoken guidance, alternative routes and a floating player.

These are developer-authored release-note claims embedded in the APK. They are not independent runtime test results.

## Voice asset metadata

The APK contains `assets/voice/index.json`:
- 610 voice metadata entries;
- 610 unique IDs;
- 610 matching `.ogg` audio files in the extracted APK;
- no missing audio files among the indexed entries;
- 5,641 seconds (about 94 minutes) total duration when summing the index's per-entry `sec` values.

The metadata groups entries under numeric section values 0–18. Section 17 contains 91 entries and includes driving-event labels such as speed, braking, bumps and cornering. Other labels cover greetings, conversation, mood, jokes, playback responses, navigation and user interaction. This is a metadata classification, not a confirmed implementation map for the runtime code.

## Porting implications

1. The voice system is more than a single text-to-speech call: the APK bundles a sizable indexed prerecorded audio library.
2. Before recreating it, inspect the code paths that select IDs, handle language/audio focus, and decide when to speak. The index alone does not reveal those rules.
3. Do not copy the bundled audio or scripts into the public repository. Treat them as user-provided third-party app assets; establish redistribution rights before any reuse.
4. A clean implementation can first define an independent voice-response interface and test it with newly authored/licensed audio, then connect it to driving and media events.

## Verification limits

This inventory confirms the presence and internal consistency of the packaged metadata/audio files. It does not prove that every response is reachable, that sensor-triggered behavior works on a device, or that the voice engine can be transplanted independently. Source-level decompilation and device testing remain necessary.
