# Steering-wheel voice assistant integration

## User experience
- Add an "ARAÇ BAĞLANTISI / DİREKSİYON TUŞU" entry in Albatros settings.
- The feature is opt-in with a persistent ON/OFF switch.
- Bluetooth pairing is performed in Android system settings; do not silently pair devices or request broad Bluetooth permissions without need.
- Show the connected/selected car media device when Android exposes it, and provide a "Tuşu test et" step.
- Only mark the shortcut configured after a real supported media-button event is observed. Bluetooth pairing alone is not proof.

## Event handling architecture
- Handle supported steering-wheel media-button events in the existing AlbatrosPlaybackService Media3 MediaLibrarySession callback, so handling does not depend on MainActivity being foreground.
- Support a configurable long-press gesture on a documented media key (initial candidate: KEYCODE_MEDIA_PLAY_PAUSE); preserve short press and normal play/pause behavior.
- Track ACTION_DOWN/ACTION_UP and a bounded hold threshold with a main-thread Handler. Cancel on session loss, duplicate down, service teardown, or feature disable.
- Ignore unrelated key codes, text input, headset call keys, and volume keys.
- Debounce repeated events and ensure one activation per physical hold.
- Persist opt-in state and verified key mapping in app preferences.
- Route activation into the existing Turkish voice-command flow; do not create a second parser.

## Safety and Android constraints
- Head-unit implementations vary. Some expose steering-wheel buttons as media-session events; others consume them internally and never forward them to the phone. Bluetooth A2DP pairing alone does not guarantee button events.
- Android speech recognition may display system UI and may be restricted when launched from a background service. Use an Android-supported visible interaction path and do not bypass platform restrictions.
- Never automatically launch a distracting speech-recognition screen while the vehicle is moving. Provide a parked setup/test flow and follow Android Auto/head-unit safety restrictions.
- Do not claim universal compatibility. Show "Bu araçtan desteklenen tuş sinyali alınamadı" if no event arrives during the test.
- Do not install HERE WeGo or another external navigation app as part of this feature.

## Acceptance tests
1. Feature is OFF by default and remains OFF after fresh install.
2. Enabling requires explicit user action.
3. Bluetooth pairing without a media-button event does not mark the steering control configured.
4. A supported long press triggers exactly one assistant activation in an allowed visible/safe state.
5. A short press retains the original play/pause action.
6. Disabling immediately cancels pending holds and prevents activation.
7. Unsupported keys and repeated ACTION_DOWN events do not cause duplicate activations.
8. Service teardown cancels pending callbacks.
9. UI communicates unsupported vehicle/head-unit behavior clearly.
