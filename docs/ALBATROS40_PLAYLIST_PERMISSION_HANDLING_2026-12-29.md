# Playlist permission handling

Date: 2026-12-29

Android document providers do not all grant persistable URI access. The playlist picker now stores the selected URI only after Android confirms that a persistable read grant can be taken. If the provider supplies no read grant or rejects persistence, the file is still loaded for the current session, but the app does not save a URI that is likely to fail on the next launch.

This avoids falsely claiming that every selected playlist can be restored. The channel list remains a metadata/import screen; stream playback is not yet implemented.
