# Emulator parity audit — 2026-12-14

**Verdict: the Kotlin port does not have 1:1 functional or visual parity with Flutter.** Passing JVM tests did not detect several failures in the installed application. This audit includes fixes needed to reach the Voyager dashboard and import the comparison data; it does not mark the remaining port complete.

## Builds and conditions

- Flutter baseline: `04a5d669514b39cf5bce943bd51cafe3cad415f6`, Voyager `0.2.4+6`, Roadstr Flutter `0.5.7`. Built from a Git archive in `build/parity/flutter/`, using the existing patched `.roadstr/` source. The working Flutter tree was not changed.
- Kotlin baseline: `0717ca6`, Voyager `0.3.0`, plus the fixes described below. Roadstr Native remains the repository's pinned `1.2.3` source.
- Flutter SDK `3.47.9`, JDK 21, Gradle `9.1.0`, AGP `9.0.1`. The installed Flutter `3.50.1` rejects this Gradle/AGP pair, so the existing compatible SDK was used. SDK constraints adjusted five packages in the isolated Flutter lockfile: intl, matcher, meta, test_api and vector_math. The repository lockfile and dependency declarations are unchanged.
- Main comparison: dedicated Pixel 6 emulator, Android 14/API 34, x86_64, 1080 × 2400 at 420 dpi, rotated to 2400 × 1080, `en-US`. GPS was injected at 12.4964, 41.9028. Initial Android 16/API 36 runs were interrupted by emulator exits; those interruptions are not attributed to either app.
- Synthetic fixtures: two albums, three 45-second MP3s, one RSS subscription with two episodes, and a local Navidrome-compatible server at `http://10.0.2.2:8766`. No personal library, account or real call was used. Emulated audio output was disabled; player state and media requests establish playback, not audible quality.
- Both APKs use the same application ID, so the comparison installed them sequentially. The native upgrade was installed over the Flutter app without uninstalling it.
- APKs are **debug builds**. This does not verify a production-signed upgrade.

## Failures corrected during the audit

1. **The installed Kotlin application showed Roadstr alone.** Completing onboarding and restarting still left no Voyager bar or music/podcast/weather destinations. `MainActivity` now owns the root composition through `StartupGate` and calls private `VoyagerContent`, avoiding the inherited Compose default-argument content bridge. The dashboard destinations were then reached on the emulator.
2. **Flutter secure-storage decoding used the wrong configuration source.** Algorithm markers now follow the plugin's namespaced configuration, legacy global configuration and historical data-store fallback. The Base64 reader accepts the ASCII whitespace present in Android/XML storage, while still rejecting other invalid characters and unsupported algorithms.
3. **Native credential writes failed against Android Keystore.** Encryption supplied its own IV to a key that requires randomized encryption. The provider now generates the IV. New protected values use version 2 with a 128-bit GCM tag; version 1 with its original 96-bit tag remains readable. Tests cover legacy reads, fresh IVs, tampering, wrong keys, unsupported versions and truncated values.

Protected-value version 2 is a forward format change: older native APKs that only understand version 1 cannot read new writes. The updated reader retains version-1 compatibility; production rollback planning must account for the new format.

The corrected import reached its unsupported-data report and recovered the active Navidrome backend, podcast subscription and equalizer settings. Voyager's migration verifies the saved values by reopening them. The original encrypted Hive file's SHA-256 stayed unchanged. The import still reports these unported fields:

- `hive:voyager_chrome_collapsed`
- `hive:voyager_kokoro_model_path`
- `hive:voyager_vosk_model_path`
- `roadstr:profile_pending`

## Comparison results

| Area | Installed Flutter behavior | Installed Kotlin behavior / gap | Result |
| --- | --- | --- | --- |
| Onboarding | Voyager branding; five pages including music and voice setup | Roadstr branding; four pages centered on Nostr/navigation setup | Different UI and setup flow |
| Navigation | Colosseo search, route preview and active guidance reached; 4 min / 1.3 mi | Same destination calculated at 4 min / 2.1 km; start and stop reached, but HUD is radically different and a speed-limit badge overlaps the next-maneuver text in landscape | Core flow exercised; UI, units and instruction language differ |
| Rotation / bar | Portrait/landscape and collapse/restore reached | Active navigation survives rotation; collapse/restore works, but reserved map height and control layouts differ | Functional smoke passed; visual mismatch |
| Dashboard | Floating icon bar over the full map; six visible controls in this configuration | Extra Phone destination; Hide partly outside the portrait viewport; map is reduced above the reserved bar area | Different geometry and availability |
| Music connection | Navidrome/Jellyfin configuration and connection test are reachable in Settings | Imported Navidrome works, but Voyager Settings has no server editor or connection test | Missing user configuration flow |
| Music library | Artists, Albums and Songs tabs | Album list with search; no corresponding artist/song browsing tabs | Missing browsing modes |
| Music playback | Fixture track plays; shared session transitions to podcast playback | Fixture album plays through Media3; play/pause and shared media session are reachable | Core playback exercised; UI differs |
| Music player | Rounded artwork, original typography, progress and control geometry | Different artwork clipping, spacing, button shapes and progress rendering | Visually different with the same track/artwork |
| Equalizer | Reachable screen with enable switch, five bands and genre presets; Jazz selected for migration | Settings imports successfully, but Voyager exposes no equalizer editor | Missing UI/function access |
| Music folders | Folder selection is reachable from onboarding and Settings | No corresponding Voyager settings entry; legacy folder filters remain unported | Missing selection/filter flow |
| Podcast subscriptions | Add-by-URL works; fixture subscription lists two episodes | Subscription imports, but opening the same feed shows “Podcast feed could not be loaded” / “No episodes” | Functional regression on the emulator |
| Podcast playback | Fixture episode reaches PLAYING in the media session, then pauses | Blocked by feed loading in this scenario | Not at parity |
| Weather | Roma, weather emoji, Fahrenheit and mph in the default en-US configuration | Vector icon, Celsius and km/h, different layout; cached/refresh-unavailable state observed | Different units, visuals and refresh result |
| Night dimming | Dashboard remained bright in this test | Imported enabled preference dims the native dashboard after the GPS update | Different observed behavior; controlled comparisons also disable native dimming |
| Voyager Settings | Music, voice/model setup, map/navigation, favorites/sync, display, information/privacy/support sections | Display, phone preview access and information; several Roadstr settings may be reachable separately through its menu | Major missing sections and changed access paths |
| Themes / units | Voyager light theme and shared imperial-units controls are exposed | Voyager theme is hardcoded dark; weather formats Celsius/km/h; no equivalent Voyager controls | Not at parity |
| Calls / messages | Optional phone/SMS permission flow | Hardware-based phone availability and notification-listener consent/access flow | Different permission and message design; live calls not verified |
| Migration | Original encrypted preferences, subscriptions and EQ fixture | Supported fields recover after fixes; four categories above remain explicitly unported | Partial migration |

Both apps reached the same Colosseo destination and comparable route length. Native navigation was stopped through its exit confirmation. Map/search/navigation and rotation evidence is recorded with the local screenshots below. A successful route calculation is not a road test. Live guidance, rerouting and screen-off operation are not certified by these screenshots.

## Evidence and validation

Selected comparison overviews are versioned in `docs/migration/screenshots/`. Full generated builds, raw captures and emulator state remain locally under `build/parity/` (gitignored):

- `apks/`: Flutter and Kotlin universal APKs, x86_64 APKs used on the emulator, and the original Kotlin APK that lacked the dashboard. `manifest.json` records sizes, ABIs, SHA-256 and Flutter-engine presence.
- [Portrait comparison](screenshots/parity-controlled-overview.jpg), [landscape comparison](screenshots/parity-landscape-overview.jpg), and [default portrait states](screenshots/parity-portrait-overview.jpg).
- `evidence/`: original PNG screenshots, selected UI hierarchy XMLs and side-by-side overview images. `parity-portrait-overview.jpg` shows default observed states; `parity-controlled-overview.jpg` compares settings/library/feed screens with native dimming disabled where applicable, and `parity-landscape-overview.jpg` compares navigation, collapsed controls and settings. Dimming is not treated as a color-palette measurement.
- `flutter-tests.log`: **136 Flutter tests passed**, with the SDK used to build the baseline.
- `native-fixed-build.log`: **98 native JVM tests passed**, no failures/errors/skips; debug APK assembly passed. Fourteen tests added during this audit cover legacy configuration/Base64 and the protected-value format.
- `flutter-podcast-media-session.txt`, `native-music-media-session.txt`: synthetic playback reached PLAYING. The local fixture log records media/feed requests without authentication query strings.
- Final rebuilt APK cold-start smoke passed: dashboard destinations, the imported two-album music backend and the imported podcast subscription remained available after reinstall/restart.
- `legacy-hive-before.sha256`, `legacy-hive-after.sha256`: unchanged source data during the native import.

Android indexed the local media fixtures, but the initial Flutter local-library scan reported an empty library in this run. The matched playback/UI comparison therefore used the synthetic Navidrome backend. Local permission/rescan behavior still needs its own device matrix. Podcast-directory search, downloaded voices and real microphone recognition were not certified.

The fixture server can be restarted with `python3 build/parity/fixture_server.py`; its data and the dedicated emulator live under `build/parity/`. The audit keeps APKs, raw evidence and emulator state locally; the selected comparison overviews are included with this report.

These are sampled functional and visual checks, not a pixel-golden suite or a complete device certification. Map tiles, current weather, clocks and playback positions are dynamic. No percentage of visual parity is claimed.

## Remaining release blockers

1. Resolve the native podcast feed failure against the same valid fixture before claiming podcast parity.
2. Restore the missing music server, folder, EQ, voice/model, theme/unit and favorites/settings flows.
3. Match dashboard map bounds, bar contents, onboarding, typography, artwork, buttons and orientation layouts to Flutter; resolve the overlapping landscape navigation controls.
4. Complete and test the unported legacy fields/profile, then verify an upgrade signed with the production key on a real device.
5. Run denied-permission, process/background, offline, route-progress, speech, Bluetooth/AVRCP and real telephony checks. JVM tests and emulator screenshots do not establish these results.
