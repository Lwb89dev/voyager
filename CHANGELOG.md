# Changelog

All notable changes to Voyager are documented in this file.

## [1.0.0] - 2026-12-23

First stable **v1.0.0** native Kotlin and Jetpack Compose release (`versionCode 2008`), built on **Roadstr v1.6.0** (`2811ac9ceb8df2ffb141105bca46eb0e517109f6`).

### Changed
- **MIT License**: switched Voyager's licence from GPL v3 to the [MIT License](LICENSE) (matching Roadstr 1.6.0's MIT licence; third-party components keep their own licences) and updated Settings → Info → Licence to display `MIT`.
- **Strict Google-free verification**: audited all Gradle configurations, manifests, Kotlin sources, and built APKs for Google Play Services, Firebase, MLKit, Ads, Maps/Fonts/Speech APIs, and Google/Startpage search endpoints; hardened `tools/check_no_google.sh` to enforce zero Google Services across all APK layers and zero Google search URLs across DEX/manifest.
- **Version bump**: set `versionName = "1.0.0"` and `versionCode = 2008` (monotonic in-place upgrade over `2007` and legacy Flutter `0.2.4+6`).
- **Release runtime debug pass**: verified the R8-minified signed release APK live on Android API 34 emulator (0 crashes, 0 uncaught exceptions, `screenBrightness=-1.0`, verified `1.0.0 (2008)` and `MIT` in Settings).

## [1.6.0] - 2026-12-23

Native Kotlin and Jetpack Compose release, aligned to **Roadstr v1.6.0** (`2811ac9ceb8df2ffb141105bca46eb0e517109f6`).

### Highlights
- **Full native Kotlin / Jetpack Compose rewrite** replacing Flutter while preserving application ID (`com.voyager.voyager`), release signing, and upgrade continuity (`versionCode 2007`, upgrading from Flutter `0.2.4+6`).
- **Integrated Roadstr 1.6.0** via `:roadstr-integration` and 11 consolidated, reproducible patches (`0001`–`0011`):
  - Native MapLibre GL rendering with light/dark themes, solar `SunCalc` auto-dark switching, draw-phase compass rotation, altitude badge, and full-bleed portrait/landscape dashboard chrome.
  - OSRM, GraphHopper, OpenRouteService, and offline Valhalla routing, multi-stop planner, intermediate waypoints during active navigation, motorway U-turn prevention (`RerouteUTurnPolicy`), transit planning/guidance, and watch-map support (`service/watchmap`).
  - Community road reports over Nostr (Amber NIP-55/NIP-46 and optional local `nsec` with `FLAG_SECURE`), public reporter profiles, enriched zap/address history, Notifications inbox, and speed-limit validation.
  - On-device Kokoro neural TTS (including ONNX 1.23 mixed-precision runtime fix) + eSpeak-NG phonemizer, voice previews, and Roadstr offline STT.
- **Automotive dashboard & plugins**:
  - **Music**: Navidrome, Jellyfin, and local MediaStore library browsing (Artists/Albums/Songs with compilation handling and folder filters), dual retained server configs with live connection probes, Media3 playback with 3-second previous-track restart, Bluetooth/AVRCP/steering-wheel key routing, and 5-band hardware equalizer with presets.
  - **Podcasts**: iTunes directory search, bounded XXE-safe RSS/Atom parser, offline feed caching, shared Media3 playback with saved resume positions.
  - **Weather**: Open-Meteo with privacy-rounded coordinates, metric/imperial propagation, hazard banners, and stale-cache recovery.
  - **Phone**: Optional `InCallService` call overlay and memory-only notification/SMS previews (capped at 10, never written to disk) with ambient read-aloud.
  - **Display & safety**: Unmodified system screen brightness by default (`BRIGHTNESS_OVERRIDE_NONE`), solar night scrim, keep-awake toggle, and conservative GPS driving/parked heuristic.
  - **Localization & onboarding**: Full EN/IT UI parity (`232/232` app keys + `29/29` integration keys) and five-step Voyager onboarding with all 27 disclaimer translations.
- **Legacy migration (v3)**: Automatic, non-destructive import from Flutter `0.2.4` encrypted Hive/Keystore storage (preferences, both music server drafts, folder filters, EQ, podcast subscriptions/positions, favorites, search history, parking, and Nostr identity).
- **Upstream tracking & CI**: Added `tools/roadstr_upstream.py` (offline verification, 3-way rebase, source-set & native `.so` SHA-256 checks) and weekly GitHub Actions upstream monitoring (`.github/workflows/check-roadstr-upstream.yml`).

### Verification
- 158/158 JVM unit tests passing (`0` failures, `0` errors, `0` skips).
- All 11 Roadstr patches verified cleanly against Roadstr `v1.6.0` with all 9 bundled native asset SHA-256 checksums verified.
- Side-by-side portrait/landscape and EN/IT visual parity verified on API 34 emulators; physical-device-only checks remain documented in `docs/KNOWN_LIMITATIONS.md`.

## [0.2.4] - 2026-09-12

- Updated Flutter Voyager to Roadstr `0.5.7` with MapLibre as the default map engine and landscape HUD parity.

## [0.2.3] - 2026-09-01

- Updated Flutter Voyager to Roadstr `0.5.5`.

## [0.2.0] - 2026-08-21

- Added Podcasts, Equalizer, Navidrome/Jellyfin server management, weather hazards, and automotive dashboard polish.

## [0.1.0] - 2026-08-19

- Initial public Voyager automotive dashboard release built on Roadstr.
