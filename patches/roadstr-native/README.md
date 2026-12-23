# Roadstr native integration patches

These patches are applied by `tools/update_roadstr.sh` to the generated `.roadstr-native` mirror. They keep Voyager's integration cleanly layered over the pinned upstream Roadstr commit in `roadstr-integration/upstream.properties` instead of forking routing, rendering, or guidance.

## Upstream-ready embedding & privacy primitives (`0001`–`0006`)

- `0001-reusable-native-library.patch`: exposes the existing Compose activity/runtime for embedding and moves the unchanged guidance holder into the shared Flutter-free source graph. Default upstream application behavior remains unchanged.
- `0002-voice-embedding.patch`: exposes the existing speech gateways to the host activity without introducing a second speech engine.
- `0003-brightness-embedding-policy.patch`: adds an optional host-provided maximum screen-brightness policy. Upstream remains at 1.0 by default; Voyager supplies 0.75 for the optional Roadstr slider and defaults `min_brightness` to `0.0` (system brightness untouched).
- `0004-host-navigation-commands.patch`: adds an optional one-slot host command bus so the host can drive stop, saved-place navigation, search, and nearby parking/charging through the existing journey coordinator and navigation session.
- `0005-host-chrome-clearance.patch`: tells the host when a full-screen Roadstr page owns the screen, so the host bar can step aside cleanly.
- `0006-remove-google-fallbacks.patch`: removes Google and Startpage browser search options from `NativeSettingsSearchEngine` (falling back to Qwant if previously stored) and restricts search speech fallback to the open-source `app.offlinespeechtotext` package.

## Disjoint Voyager integration & parity layers (`0007`–`0011`)

Consolidated by subsystem with disjoint file sets so `git rebase` onto newer Roadstr releases avoids cascading conflicts:

- `0007-voyager-voice-preview-and-kokoro-runtime.patch`: exposes safe voice previews without mutating saved gender and disables ONNX graph optimization for mixed-precision `model_q8f16.onnx` (avoiding the ONNX 1.23 `OrtSession.createSession` SIGSEGV).
- `0008-voyager-search-planner-and-waypoints.patch`: aligns search ranking/autocomplete/history, multi-stop route planner (including landscape split layout and map-centre fallback), place details title priority, and active-navigation intermediate waypoints.
- `0009-voyager-identity-profile-and-reports.patch`: enables optional local NIP-19 (`nsec`) login alongside Amber, visibility-aware public reporter profiles with enriched zap/address history, Notifications inbox styling, and Voyager-skin road-event/Nostr modal sheets & dialogs.
- `0010-voyager-map-chrome-hud-and-sheets.patch`: applies Voyager skin to map glass visuals, compact home chrome & saved-place bookmark pills, theme-tinted compass, active navigation HUD & ZTL clearance, and modal Parking / map long-press sheets.
- `0011-voyager-shell-and-host-integration.patch`: wires host live preferences (`adoptExternal`), full-bleed map/dark-tile & solar `SunCalc` auto-dark switching, host favorites bridge, ZTL overlay clearance, and Voyager modal dialog hooks into `NativeRoadstrShell` and `NativeRoadTestActivity`.

## Tracking and upgrading upstream Roadstr

- Verify all patches & native asset SHA-256 checksums offline against the pinned commit:
  `python3 tools/roadstr_upstream.py verify`
- Check if a newer Roadstr release tag exists and dry-run patches + checksums without touching `.roadstr-native`:
  `python3 tools/roadstr_upstream.py check`
- Rebase the patch series onto a new release tag using Git 3-way merge and export refreshed patches + `upstream.properties`:
  `python3 tools/roadstr_upstream.py rebase --target v1.2.4 --export`
- GitHub Actions (`.github/workflows/check-roadstr-upstream.yml`) also runs this check weekly (and on manual dispatch), compiles + tests clean candidates automatically, and opens/updates a single tracking issue when a new Roadstr release is published.

Rebase against the exact pin in `roadstr-integration/upstream.properties`. Never skip a failed hunk or edit the generated mirror as a substitute for updating the patch.
