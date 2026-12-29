# Albatros playback class inventory — 2026-12-29

This report records named class definitions and diagnostic strings found in the uploaded Albatros APK's DEX files. It is a static class/string inventory, not method decompilation or a runtime test.

## Confirmed named playback components

The APK contains the following named classes under `me.aap.fermata`:

### Media engine abstraction and lifecycle
- `media.engine.MediaEngine`
- `media.engine.MediaEngineBase`
- `media.engine.MediaEngineManager`
- `media.engine.MediaEngineProvider`
- `media.engine.MediaPlayerEngine`
- `media.engine.MediaPlayerEngineProvider`
- `media.engine.EngineSelection`
- `media.engine.StreamEngine`
- `media.engine.EnginePrepareWatchdog`
- `media.engine.PlaybackFailureException`

### Playback service and state coordination
- `media.service.PlaybackEngineLease`
- `media.service.PlaybackEngineLeaseController`
- `media.service.PlaybackForegroundCoordinator`
- `media.service.PlaybackOwnership`
- `media.service.PlaybackProgressCoordinator`
- `media.service.PlaybackStopTimer`
- `media.service.PlaybackTransportDispatcher`
- `media.service.RemotePlaybackLifecycleController`
- `media.service.StreamRetryPolicy`
- `media.service.VideoOutputCoordinator`

### Playback engines
- `engine.vlc.VlcEngine`
- `engine.vlc.VlcEngineProvider`
- `engine.exoplayer.ExoPlayerEngine`
- `engine.exoplayer.ExoPlayerEngineProvider`

### Playlist and M3U
- `media.lib.DefaultPlaylist`
- `media.lib.DefaultPlaylists`
- `media.lib.M3uItem`
- `media.lib.M3uGroupItem`
- `media.lib.M3uTrackItem`
- `media.lib.MediaLib$Playlist`
- `media.lib.MediaLib$Playlists`
- `vfs.m3u.M3uContentValidator`
- `vfs.m3u.M3uFetchResult`
- `vfs.m3u.M3uFile`
- `vfs.m3u.M3uFileSystem`
- `vfs.m3u.M3uFileSystemProvider`

### TV M3U, EPG and Xtream-related surface
- `addon.tv.M3uSourceHandler`
- `addon.tv.XtreamSourceHandler`
- `addon.tv.TvSourceRepository`
- `addon.tv.m3u.TvM3uFile`
- `addon.tv.m3u.TvM3uGroupItem`
- `addon.tv.m3u.TvM3uItem`
- `addon.tv.m3u.XmlTvParser`
- `addon.tv.m3u.XmlTvDatabase`
- `addon.tv.m3u.XmlTvLoader`

### Radio
- `addon.radio.RadioAddon`
- `addon.radio.RadioBrowserApi`
- `addon.radio.RadioBrowserStation`
- `addon.radio.RadioItem`
- `addon.radio.RadioPlayableItem`
- `addon.radio.RadioRefreshCoordinator`
- `addon.radio.RadioSource`
- `addon.radio.RadioSourceStore`
- `addon.radio.RadioStationItem`

## Diagnostic strings

The DEX string inventory includes messages such as:
- `Downloaded file does not contain playable M3U entries`
- `Invalid M3U response body`
- `Failed to parse m3u file`
- `Audio focus request failed`
- `ExoPlayer not found`
- `Failed to install ExoPlayer`
- `Failed to install VlcPlayer`

These strings support the existence of M3U validation/loading paths, audio-focus handling, and optional engine installation/error paths. They do not reveal the full control flow or prove that every path works in the uploaded build.

## Consequences for Albatros40 planning

The strongest architectural discovery so far is that Albatros is not simply a VLC player wrapper. Its named classes indicate an engine-provider/selection layer, playback lifecycle coordination, playlist and M3U models, separate TV and radio add-ons, and XMLTV/EPG components.

Recommended porting sequence, subject to source access:
1. Preserve Mola Plus's current working player and user experience as the baseline.
2. Define Albatros40-owned neutral interfaces for playlist sources, playback engines, playback state, and audio-focus events.
3. Port or reimplement M3U parsing/grouping and validation before attempting engine replacement.
4. Evaluate engine selection and lifecycle handling independently from UI.
5. Add radio as a distinct source/playable-item flow, then verify interruption recovery and background playback.
6. Treat XMLTV/EPG, Xtream and Stalker as separate integrations; do not imply they are included merely because Albatros contains classes for them.
7. Run device regression tests before changing the default playback engine.

## Limits

Class names and string literals are stronger evidence than package counts, but they still do not provide method bodies, exact API contracts, dependency versions, or runtime behavior. The uploaded Mola Plus archive still does not contain a complete Gradle Android source project. No DEX files or native libraries should be merged directly into the Albatros40 app.
