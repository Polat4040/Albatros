# Albatros40 background playback foundation

- Playback ownership moved from the Activity into a Media3 MediaSessionService.
- The Activity connects through a MediaController and attaches that controller to PlayerView.
- Activity onStop no longer pauses playback, allowing supported audio streams to continue when the app is backgrounded.
- MediaSessionService provides system media notification and lock-screen media controls through Media3.
- Added Android foreground-service and media-playback service declarations and the Media3 session dependency.

Limitations:
- This foundation requires a real-device test for notification behavior, Bluetooth/headset controls, process recreation and Android-version-specific foreground service behavior.
- It does not yet add a persistent queue, custom station artwork, Android Auto browsing catalog, or guarantee every playlist protocol is supported.
- This change is not a port of Mola Plus source code.
