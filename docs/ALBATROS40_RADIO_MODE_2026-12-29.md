# Albatros40 radio mode and channel selection

- Radio mode filters the currently loaded playlist to entries whose group or channel label contains Radyo, Radio, or a standalone FM marker.
- The radio mode can be switched on and off without changing the imported playlist.
- The existing favorites filter composes with radio mode.
- Empty-state messages distinguish no favorites from no radio matches.
- Selected-channel highlighting is restored when the list is re-rendered after a search/filter change.

This is a playlist-label heuristic, not a dedicated radio provider or a guarantee that every radio stream is identified. Audio playback uses the same Media3 player as other entries.
