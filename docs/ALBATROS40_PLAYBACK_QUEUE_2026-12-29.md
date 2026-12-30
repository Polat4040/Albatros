# Albatros40 playlist playback queue

Selecting a channel now loads the imported playlist into the Media3 player as an ordered media queue and starts at the selected channel. Media3's standard previous/next controls can navigate adjacent playlist entries, and the media session can expose these actions to supported system notification and lock-screen surfaces.

The queue uses the currently imported playlist order, not the current search/favorites/radio filter. Playback of individual stream URLs still depends on protocol, server access and device support. Queue persistence across process death is not implemented.
