# Flutter / Kotlin parity implementation

Reference: Flutter `04a5d66` (`lib/`), native starting commit `3fa9927`. The December 14 audit records the initial gaps. Work resumed December 16 at the user's request to implement parity, not merely audit it.

## Work in progress

- [x] Two independent API 34 Pixel 6 emulator states prepared from the synthetic audit data (ports 5556 Flutter, 5558 Kotlin).
- [x] Replace JVM-only XML security switches with a guarded SAX-to-DOM parser: reject all DTDs/entities before resolution, bound depth/elements/text, support UTF-16 and mixed title text. JVM tests and APK build pass; Android feed playback verification next.
- [ ] Shared typography, controls, page headers and palette matching Flutter; light theme only for ambient settings pages.
- [ ] Dashboard floating map/chrome layout and permission-based phone visibility.
- [ ] Music settings: two retained server configurations, connection probes, folder selection/filtering, equalizer UI.
- [ ] Music library artists/albums/songs and matching player/subpages.
- [ ] Weather units, emoji, geometry and global preference propagation.
- [ ] Voyager onboarding/disclaimer matching all five Flutter steps.
- [ ] Native Roadstr map/HUD/route/search/profile/settings embedding parity, maintained as reproducible patches.
- [ ] Legacy preferences/profile/voice paths migration coverage.
- [ ] Matched emulator functional flows, denied/offline states, portrait/landscape screenshot comparisons and final APKs.

## Local verification setup

`build/parity/` contains the December 14 Flutter checkout/APKs, synthetic Navidrome/RSS fixtures and AVDs. `build/parity-20261216/` contains the current build/emulator logs. Flutter emulator is `voyager-parity34` at `emulator-5556`; Kotlin is the separate cloned `voyager-native34` at `emulator-5558`. Both use API 34, 1080x2400, 420 dpi, GPU host. Run with local `ANDROID_AVD_HOME=build/parity/avd` and `ANDROID_USER_HOME=build/parity/android-user`. Fixture server `python3 build/parity/fixture_server.py` listens on host loopback port 8766. No personal data is used.

Build native from `android/` using `./gradlew --max-workers=4 -Dorg.gradle.jvmargs=-Xmx3G -Pkotlin.daemon.jvmargs=-Xmx2G :app:testDebugUnitTest :app:assembleDebug`. Do not run `tools/update_roadstr.sh`: it contains destructive reset/cleanup; maintain new upstream UI changes as an additional patch and apply it to the existing managed mirror without discarding other files.

No new dependencies, global configuration changes or remote commits/pushes are part of the current implementation request. Preserve the baseline; do not make reference screenshots match by changing Flutter behavior or replacing native screens with Flutter.

## Implementation checkpoint (December 16, ongoing)

Implemented, with native JVM tests/build passing at the latest checkpoint:
- Shared Voyager page/app bar/row primitives, EN/IT reference labels, dark/light settings palette and global units.
- Music Artists/Albums/Songs browsing, artist albums and album tracks; track selection starts the album queue at that track. Starred/favorite albums precede recent albums.
- Both server configurations retained in the encrypted store, legacy JSON supported, real connection probes, credential-safe error labels and configuration `toString` redaction. Three codec tests.
- Settings now expose server editors, folder selection and MediaStore filtering, live hardware EQ bands/presets, voice download cards, map/theme/units/speedometer/cursor/altitude and display preferences.
- First-launch five-page Voyager onboarding, brand asset and all 27 original disclaimer translations; optional permission controls and versioned acceptance.
- Full-bleed map with separately reserved control inset; phone hidden unless optional telephony/SMS access is granted. System bar contrast belongs to Voyager.
- New SMS listener requires the system signature broadcast permission, keeps only bounded RAM previews and never overlays the map for messages. Still needs emulator SMS proof.
- Native map glass colors, compact home bar, search entry and floating navigation HUD skin; still needs matched route/landscape verification and spacing refinements.
- Live preference adoption preserves the existing settings runtime owner and panel revision; hidden account summaries remain redacted. Two regression tests.
- Favorites settings bridge uses the map's actual favorite/editor/import/export/Nostr owners; new settings cards need functional and visual proof.
- Opaque pages now intercept touches in blank areas and suppress covered dashboard accessibility semantics.

Important pending work: reconcile migration (both music drafts, folders, UI preferences, favorites/profile/assets), unsupported x86 native STT versus the reference Vosk download card, voice previews, support/info actions, search/route/place/profile/menu parity, exact layouts, and full final verification. Do not claim 1:1 yet.

Local evidence is in `build/parity-20261216/evidence`. `library-pair.jpg`, `settings-pair.jpg`, `onboarding-pair.jpg`, `map-pair.jpg` show intermediate comparisons, not final certification. Flutter left/Kotlin right. Screenshots must be taken after settling; `drive.shot` captures before hierarchy wait and can catch a loader. Existing Kotlin AVD currently has first-launch state temporarily set false; original `live_onboarding.xml` is backed up inside the test app at `files/parity_onboarding_backup.xml`. Do not wipe AVD data. Restore it after first-launch testing or complete the synthetic disclaimer flow.

Regenerate patches 0007/0008 from the copies under `build/parity-20261216/upstream-before` after further upstream edits. Include NativeSettingsPresentation.kt in 0007 (new adoptExternal method); this was added after the most recent patch generation. Source integration helpers are versioned in `roadstr-integration/src/main/kotlin/app/roadstr/feature/home`.

## Later checkpoint: identity and planner

The earlier pending-work list is historical; the following supersedes its identity/Vosk/voice-preview entries. This remains an implementation in progress, not a 1:1 certification.

- Vosk English was actually downloaded, checksum-verified and installed on the Kotlin x86_64 emulator. The installed-model card is separate from Roadstr's arm-only recognizer. Kokoro previews now use the actual native voice owner without changing saved gender; audible output and a full model download still need verification.
- Legacy migration v2 ran on the synthetic AVD and preserved the original Hive SHA-256. It now retains both music drafts, folders, favorite state and mapped display/map preferences. V3 adds Amber/nsec identity import through the encrypted native identity owner; an already initialized native identity store, including a logged-out one, takes precedence. Profile migration uses only the five exact legacy secure-storage keys and checks that private/public keys match. No personal key was read by tools.
- Voyager explicitly enables local NIP-19 login; standalone Roadstr's default remains external signers only. Account keys use randomized Android Keystore AES-256-GCM and are available only behind signing/NIP-44 operations. Tests cover wrong authors, tampering, account changes/logout and redaction.
- Real Android checks passed for nsec warning/acknowledgement, password field and rejection of empty input. A known public synthetic scalar was then entered with emulator connectivity confirmed as `none`: login succeeded, persisted across process restart and logout cleared the identity. Networking was restored only after logout. No fixture identity was published or sent to relays.
- Logged-out profile was compared again and refined: 66 dp Roadstr toolbar, centered avatar, original Amber/nsec options, source typography/gradients and light status-bar contrast. `profile-refined-pair.jpg` is the latest logged-out comparison. The ready profile now also has the centered avatar/key card and a disconnect confirmation; its final visual check is pending. Report rows and remote metadata still need matched evidence.
- ZTL/arrival banners and the hidden search entry no longer paint over full-screen Roadstr pages. Host settings/plugin pages retain ownership of status-bar contrast while covering the map.
- Search submission now selects the first result and dismisses the keyboard. Voyager ordinary search uses the source Nominatim/ranking policy rather than merged Photon/transit results. Ordinary search Enter still needs a fresh post-change Android check.
- The home Navigate action now opens the multi-stop planner. Chosen suggestions retain coordinates by stop ID across reordering. The source planner was inspected further: destination autofocus, 500 ms/3-character autocomplete, hollow destination marker, five-stop limit, and discarded unchosen intermediate fields are covered. Without GPS, the native host observes the actual MapLibre camera centre for the source fallback; a stale vehicle coordinate is not used as a panned-map centre.
- Android planner suggestions matched for `Colosseum Rome` (first result `Colosseo, Roma`). A source route from explicit `Roma Termini` to that destination calculated successfully. The source alternatives widget unconditionally returns a compact light driving bar; the native host now uses that form instead of the large route-choice sheet. Its final Android screenshot check and navigation start/stop remain pending.
- Latest completed native run before the last two planner tests: 128 passing JVM tests and all debug APK ABIs built. The next run includes tests for no-GPS map-centre routing and discarded empty/unchosen via fields.
- Patches 0007–0011 were regenerated and byte-compared after applying to project-local pristine pre-edit copies. Regenerate again after subsequent upstream edits. `build/parity-20261216/patch-groups.json` records the groups, including the MapLibre callback addition in 0010.

Current emulator state: Flutter has an explicit Termini→Colosseo route preview; Kotlin's last installed APK predates the compact alternatives/ready-profile refinements. Both AVDs remain synthetic; do not wipe either or address the attached physical device. The native onboarding/disclaimer flow has been completed normally, so the earlier temporary-first-launch note no longer applies. New changes have not been committed or pushed.

Remaining significant work includes fresh route/HUD/landscape comparisons, source keyboard/viewport behavior, music queue/playback/EQ/folder flows, podcast playback/error states, Kokoro preview/download proof, emulator phone/SMS behavior, ready/public profiles/report rows, menu/subpages, remaining legacy map/history/asset hints, and a final screen-by-screen review. Some reference screenshots show the Flutter map viewport clipping while the keyboard is open; preserve this as observed evidence and investigate before claiming keyboard parity.

## Side-by-side emulator parity pass (December 16, continuation)

Verified directly side-by-side on `voyager-parity34` (`emulator-5556`, Flutter) and `voyager-native34` (`emulator-5558`, Kotlin) with the local synthetic fixture server (`10.0.2.2:8766`) and Rome GPS fix (`12.4964, 41.9028`), while preserving upstream Roadstr 1.2.3 features (including Roadstr's full native settings screen behind the map `≡` menu button):

- **Fixed opaque screen scroll blocking (`VoyagerScreenInput.kt`, `VoyagerPage.kt`, `AutomotiveDashboard.kt`, `VoyagerOnboardingScreen.kt`, `VoyagerProfile.kt`, `VoyagerNotifications.kt`)**: replaced ancestor `PointerEventPass.Final` consumption (which cancelled `LazyColumn` / `verticalScroll` drags below touch slop) with a background sibling `VoyagerInputBarrier`. Verified full smooth scrolling across all of Settings (`Saved Places`, `Sync favorites`, `DISPLAY`, `INFO`, `Support Voyager`) and Light Theme toggle.
- **System bar contrast (`MainActivity.kt`, `NativeRoadstrShell.kt`)**: deterministic status-bar contrast across light/dark map themes, dark Voyager panes, Light Settings, Notifications, Profile, and portrait↔landscape rotation.
- **Map chrome, HUD, route preview, ZTL, and landscape layouts (`NativeHomeChrome.kt`, `NativeNavigationHud.kt`, `NativeRoadstrShell.kt`, `VoyagerNavigationExitDialog.kt`)**:
  - Matched `Ready to go?` brand chevron direction (`^` collapsed / `v` expanded), filled `Navigate` arrow, expanded drawer divider, `Activity` bell icon, amber `Events` warning circle, and thin tinted icon borders.
  - Prevented the landscape search bar from painting over the expanded `Ready to go?` drawer.
  - Restored right-side map controls (Compass, Recenter, Report) during Place Info and Route Preview.
  - Fixed active navigation HUD: rounded-square purple maneuver icon, filled speaker mute button, `Minimal` speedometer default seeded atomically in `VoyagerPreferences.kt`, side-by-side `Continue navigation` / `Yes, exit` confirmation dialog, and landscape right-edge controls stacked cleanly below the top-right Voice Mute button without overlap.
  - Repositioned `NativeZtlWarningBanner` so it never paints over Search/History, the top maneuver instruction card in landscape, the speed-limit sign, or right-edge map controls.
- **Notifications parity (`VoyagerNotifications.kt`, `NativeActivityInboxPanel.kt`)**: matched Flutter's full-screen `← Notifications` page with gradient background, centered glowing avatar ring, and centered copy while keeping Roadstr's upstream signed-in activity list.
- **Voyager panes & settings polish (`PodcastPlugin.kt`, `PodcastScreen.kt`, `PhoneScreen.kt`, `MusicServerScreen.kt`, `MusicFolderScreen.kt`, `MusicEqualizerScreen.kt`, `AutomotiveSettingsScreen.kt`)**:
  - Podcasts tab is immediately active in the bottom bar (matching Flutter's `DrivingPolicy.ALLOWED`).
  - Matched `+ Add a podcast` stadium pill button, `Test connection` accent button, folder row spacing, `Version x.y.z (code)` formatting, and Phone SMS card `.statusBarsPadding()`.
  - Matched Equalizer both in its empty state (`GraphicEq` icon + caption) and active state (thin vertical tracks, round lilac thumbs, integer dB labels, clean kHz formatting, `Hip-Hop / Rap` preset label, and matching switch colors).
- **Upstream Roadstr patch hygiene**: backed up pristine `NativeActivityInboxPanel.kt`, updated `patch-groups.json`, regenerated `patches/roadstr-native/0007`–`0011`, and verified all 5 patches apply cleanly and match all 26 modified mirror files byte-for-byte.

Remaining hardware/real-device verification items (not certifiable on headless emulators): audible Kokoro TTS output and full neural voice download, real microphone speech recognition, live telephony/Bluetooth AVRCP controls, signed production-key upgrade migration, and live Nostr relay/Amber signing.
