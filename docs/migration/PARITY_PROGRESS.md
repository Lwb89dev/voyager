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


## Emulator parity pass (December 20)

Continued from committed `59f0edd` using the unchanged Flutter reference `04a5d66` and two independent API 34 Pixel 6 AVDs: Flutter `emulator-5556`, Kotlin `emulator-5558`. All music, RSS and account inputs in this pass are synthetic. New screenshots, fixture controls, results and build logs are local under `build/parity-20261220/`; no physical device was addressed.

Implemented and checked on the emulators:

- **Previous transport:** after more than three seconds, Previous restarts the current track; at or before three seconds it moves to the previous queue item. Before the fix Kotlin always moved to the previous item. The matched run restarted Track Two at about 6.5 seconds on both apps, then returned to Track One on the next press. Two JVM tests cover the exact 3000/3001 ms boundary and dispatched player commands.
- **Music artwork/progress/typography:** a controlled cover-art HTTP 404 now displays the same Album placeholder in portrait and compact landscape layouts; Kotlin previously left an empty image. Aligned title/artist line heights and straight progress-segment ends. Normal image loading retains the existing Coil dependency.
- **Landscape safe areas:** the dashboard footer and common Voyager toolbar account for the display cutout. The podcast root applies the same top/horizontal safe area as Flutter. Verified actual 2400x1080 screenshots rather than resizing a portrait capture.
- **Podcasts:** matched the empty-state copy and feed-input hint in English and Italian, Add pill/icon sizing, Search button width, and text/progress geometry. The feed field now uses the reference IME Done action, hides the keyboard on submission and reserves the keyboard inset for results; real keyboard submission returned to the subscriptions on both apps. Both apps played Episode One, advanced to Episode Two, kept podcast metadata out of the Music pane, and cleared the queue/UI on Stop. Unsubscribe reached the empty state. A controlled HTTP 503 kept Add open without subscribing; retry after restoring the feed subscribed and loaded both episodes.
- **Local album identity:** a selected folder containing two artists on the same MediaStore album ID produced one compilation in Flutter but two albums in Kotlin. Kotlin now retains MediaStore album IDs, keeps both tracks in their original album order, lists guest artists and sorts the Songs tab by title. Two JVM tests cover compilation membership, case-insensitive artist deduplication, song ordering and separate records with the same title/artist. Actual emulator checks also confirmed a two-item queue, Next reaching the guest track, guest artists appearing in Artists, alphabetical Songs and exclusion of the unselected folder. Choosing both folders showed both albums; deleting Keep retained only Other after refresh (Flutter required a restart).
- **Roadstr pages:** the Profile/Notifications headers now account for the horizontal display cutout. The Voyager window style is reapplied on configuration changes so light map/profile pages retain the reference black navigation bar after rotation. Profile and Notifications share the reference ambient background glows; Notifications use the reference empty-state size/centering and a straight-alpha avatar gradient.
- **Settings landscape:** the root Settings body reserves the same display-cutout safe area as Flutter. Navigation-row values use the reference loose half-width flex allocation instead of being pushed to the far right.
- **Folder presentation:** aligned the selected-folder chip, disabled Added color and path alignment/truncation. Hardware Back closes the selector, matching Flutter; the Up control navigates within shared storage. The folder body now uses the reference's status-bar-only inset; other Voyager pages retain their existing content insets.

Latest native validation: **134 JVM tests passed, zero failures/errors/skips; `:app:assembleDebug` passed** for all configured debug APK outputs. The installed x86_64 APK includes this pass. Relevant local evidence includes `music-transport-results.json`, `podcast-playback-results.json`, `podcast-subscription-results.json`, `local-music-results.json`, `music-folder-results.json`, `cover-error-after-pair.jpg`, `podcast-landscape-after-pair.jpg`, `podcast-episodes-landscape-after-pair.jpg`, `podcast-empty-after-pair.jpg` and `local-albums-after-pair.jpg`, `music-folder-final-pair.jpg`, `folder-back-results.json` and `podcast-keyboard-results.json`. Paired images put Flutter on the left and Kotlin on the right; progress positions and system status indicators are not synchronized.

This is not a 1:1 certification. Observed reference differences remain: Flutter's playback page closes only after its awaited play call returns (for example on pause), its bottom bar is visibly clipped at the right edge in the current portrait reference, and its feed-add error includes the raw HTTP exception/URL whereas Kotlin keeps a sanitized message. Native cached-feed/resume behavior and Roadstr 1.2.3 features remain intact. Flutter needed a restart to adopt the changed server configuration and a healthy library's new folder selection during the local-library test; Kotlin adopted it when Save returned. Headless emulator playback verifies media state and queues, not audible output. The earlier real-device/voice/relay and remaining screen-by-screen checks still apply. No new dependencies, commits or pushes were made in this pass. The later neural-runtime fix below is persisted as patch 0012.


### Voice and locale continuation (December 20)

- Resumed both synthetic AVDs after their processes stopped; no data was wiped. Current emulator processes use ports 5556/5558 and the same project-local AVD homes. The local fixture server is running again on 8766; fault controls remain `{}`.
- Reproduced a real Flutter Vosk download failure: the English archive downloads, then flattening the extracted model fails while renaming `am` with `FileSystemException` / errno 39. The reference code uses the last URI path segment of a directory, which is empty for its trailing slash. The unchanged Flutter downloader is **not** counted as successful.
- For **UI state comparison only**, seeded the complete English and Italian models into the Flutter AVD's model directories from the existing public archives in `build/parity-20261216/public-models/`. Both archives were checked against the pinned SHA-256 values before producing validated, path-restricted TAR fixtures. No existing model directory was overwritten, and no Flutter configuration or reference source was changed. `vosk-source-ui-fixture.json` explicitly distinguishes this setup from a successful downloader run.
- On Kotlin, switched to Italian, disabled only the emulator's Wi-Fi/mobile data, verified download failure and Retry, restored both networks, then retried normally. The Italian model downloaded and installed successfully through the app; English remains installed. Evidence: `vosk-native-retry-results.json`, `vosk-installed-italian-pair.jpg`, `vosk-source-download-results.json`.
- Aligned voice-card failure text, italic unsupported-language notice, clipped progress geometry and rounded percentage. Vosk network progress now follows the reference through 95% while retaining checksum verification and the existing archive limits. Generic native errors remain sanitized.
- Checked unsupported language with temporary app locale `fr-FR`: both apps offer no Vosk download and show the same italic notice. Italian `Next`, `Unsubscribe`, and `Play something` labels were aligned to the reference (`Avanti`, `Disiscriviti`, `Metti qualcosa`).
- Matched Settings choice menus: the field reserves the longest option width and its popup expands 16 dp at the start / 24 dp at the end, aligning the selected row to the field. Settings switch outlines and normal-weight choice text were aligned to the reference defaults. The selected-option/reopen/rotation emulator checks are recorded below.
- Original app locale overrides are restored to empty (`[]`) on both AVDs, and both emulator networks are enabled. All new code remains uncommitted.


### Neural voice runtime checkpoint (December 20)

- Settings choice-field emulator checks passed on both apps: selected Light Bitcoin, reopened at the current choice, restored Light Nostr, and verified rotation dismisses the menu. `settings-choice-results.json` and the selected-row screenshots record the test. The field reserves the longest option and the popup follows the reference expansion/alignment; no setting was left changed by this test.
- Italian podcast unsubscribe/empty/add/feed resubscription and keyboard Done checks passed on both. Original app locale overrides are restored to empty (`[]`), and both emulator networks are enabled.
- Both apps completed a real Kokoro catalogue download through their Settings buttons and displayed Female/Male preview controls. These neural assets were **not** seeded. Native default button borders/content/padding were refined against the installed-state reference capture; the original Vosk fixture distinction still applies.
- The first Flutter Female preview crashed the app with native SIGSEGV in `libonnxruntime.so` during `OrtSession.createSession`. The same preview also crashed Kotlin with the identical library BuildId / top frame. Source and native ONNX runtime are both 1.23.0. Those initial previews failed; the native fix and successful follow-up are recorded below. Headless audio remains unverified.
- A controlled Kotlin experiment using CPU without XNNPACK still crashed at the same top frame, so XNNPACK alone is not established as the cause. That experimental provider change was superseded. Keeping the original providers while disabling graph optimization only for `model_q8f16.onnx` resolved the crash on this x86_64 AVD. Both Female/Male previews returned to Ready; a separate cold-start run observed both buttons disabled during synthesis/playback and enabled again afterward. Evidence: `preview-no-opt-cold.log` and `kokoro-preview-results.json`. This verifies the lifecycle without a native crash, not audible output or ARM performance.
- For reference-app usability, the task-downloaded Flutter ONNX model was moved, not deleted, to `app_flutter/kokoro/model_q8f16.onnx.parity-crash-backup`. Its real successful-download and installed UI captures remain available. No source/configuration changes were made to Flutter. Restore the original filename only when deliberately testing the reference ONNX crash.
- Persisted the runtime change as `patches/roadstr-native/0012-kokoro-graph-runtime.patch`. Applied it to a project-local fixture containing the exact pre-edit runtime and verified the patched file matches the managed mirror byte-for-byte. Existing patches were not rewritten; no destructive upstream preparation script was run. Model checksums, TLS verification, archive limits, and dependency versions are unchanged.

### Final build and music comparison (December 20)

- Matched the library tab divider to the reference's opaque white, pixel-snapped 1 dp line. Raw screenshots on both AVDs now show three white physical pixel rows at 420 dpi, replacing the native gray/partially transparent edge. Artists/Albums/Songs and portrait/landscape were checked again with the installed final APK. Evidence: `library-final-results.json` and `library-final-*-pair.jpg` (Flutter left, Kotlin right).
- Final `:app:testDebugUnitTest :app:assembleDebug` completed successfully: **134 tests, zero failures/errors/skips**, all debug ABI outputs built. The x86_64 APK is installed on emulator 5558. `git diff --check`, the patch reverse-check and byte-for-byte managed-mirror comparison passed. Logs and aggregate counts are in `build-final.log` and `evidence/final-build-results.json`.
- Both AVDs are back in portrait, app locale overrides are empty, and fixture faults are `{}`. No commit/push was performed. Full 1:1 certification remains open, including the reference bugs, remaining screen review and device-only behavior noted above.
