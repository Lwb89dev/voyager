# Roadstr native integration patches

These patches are applied by `tools/update_roadstr.sh` to the generated `.roadstr-native` mirror. They are not a second navigation implementation and must stay small enough to propose as general upstream modularization changes.

- `0001-reusable-native-library.patch`: exposes the existing Compose activity/runtime for embedding and moves the unchanged guidance holder into the shared Flutter-free source graph. Voyager's separate AAR build includes the production navigation services. Default upstream application behavior remains unchanged.
- `0002-voice-embedding.patch`: exposes the existing speech gateways to the host activity without introducing a second speech engine.
- `0003-brightness-embedding-policy.patch`: adds an optional host-provided maximum screen-brightness policy. Upstream remains at 1.0 by default; Voyager supplies 0.75 and applies it to the runtime and settings slider.
- `0004-host-navigation-commands.patch`: adds an optional one-slot host command bus. The shell runs stop, saved-place navigation, search, and nearby parking or charging through the existing journey coordinator and navigation session. With no command, upstream behavior is unchanged. Host speech uses the existing ambient voice queue so a navigation maneuver is not interrupted.
- `0005-host-chrome-clearance.patch`: tells the host when a Roadstr page owns the screen, so the host bar can step aside. Map sheets and guidance do not. With no listener, upstream behavior is unchanged.
- `0006-remove-google-fallbacks.patch`: removes the Google and Startpage (Google-proxied) browser search options from `NativeSettingsSearchEngine` (falling back to Qwant if previously stored) and restricts the search speech fallback to the open-source `app.offlinespeechtotext` package rather than launching the generic system recognizer.

- `0012-kokoro-graph-runtime.patch`: disables ONNX graph transformations for the mixed-precision Kokoro model, avoiding the ONNX 1.23 session-creation crash reproduced on the x86_64 emulator. Existing providers, asset verification and other voice models are unchanged. Female/Male preview state transitions passed after a cold start; ARM performance and audible output still need device verification.
- `0013-voyager-search-history-and-landscape-input.patch`: adds debounced Voyager place suggestions while typing, writes selected places to encrypted search history, and presents the planner and search panel in a usable split layout with the keyboard open in landscape. The patch also keeps the host controls clear of the keyboard and respects display cutouts.
- `0014-voyager-navigation-waypoints.patch`: sends a selected place from the active trip's Add stop search through the existing route gateway with the original destination and any pending intermediate stops. The active guidance and old route remain in place if a replacement route fails. Reached stops are retired in route order.

Rebase against the exact pin in `roadstr-integration/upstream.properties`. Never skip a failed hunk or edit the generated mirror as a substitute for updating the patch.
