# Albatros40 playback foundation

The playlist screen now uses AndroidX Media3 ExoPlayer. Selecting a parsed playlist entry sends its URI to the player, and the embedded PlayerView exposes standard play/pause and seek controls where supported.

## Included playback modules

- Media3 ExoPlayer core for progressive media.
- Media3 HLS module for HLS streams commonly referenced by M3U playlists.
- Media3 RTSP module for RTSP sources.
- Media3 UI PlayerView for video rendering and transport controls.

## Current limitations

- This is a first playback integration, not feature parity with Mola Plus or the Albatros/Fermata APK.
- RTMP, raw UDP/RTP and other protocol-specific sources are not guaranteed; Media3 needs matching protocol modules or a different engine.
- Provider-specific headers, cookies, DRM, Xtream/Stalker authentication, EPG, subtitles/audio track selection, background playback and Android Auto integration are not implemented here.
- A playlist parsing success does not guarantee that its stream URL is reachable or supported.
- Playback has not yet been validated against a representative set of real streams on physical Android devices.

## Lifecycle

Playback pauses when the Activity leaves the foreground and the player is released when the Activity is destroyed. Background audio service support is a separate future task.
