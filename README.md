# Voyager

**An automotive dashboard for Android, built on [Roadstr](https://github.com/roadstrapp/roadstr-app).**
Navigation, music, podcasts, weather, voice guidance and phone — one screen a
driver can read at a glance, in a phone mounted on a dashboard. No account, no
telemetry, no proprietary dependencies.

[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Platform: Android](https://img.shields.io/badge/platform-Android-3DDC84.svg)](#requirements)
[![Built with Kotlin](https://img.shields.io/badge/built%20with-Kotlin%20%2F%20Compose-7F52FF.svg)](docs/BUILDING.md)
[![Roadstr 1.6.0](https://img.shields.io/badge/Roadstr-v1.6.0-6D28D9.svg)](roadstr-integration/upstream.properties)

---

## Native Kotlin app (v1.0.0)

Voyager `v1.0.0` is a native **Kotlin and Jetpack Compose** Android application
built on **Roadstr v1.6.0**. Roadstr is compiled directly from a pinned upstream
commit via `:roadstr-integration` and 11 small, reproducible patches — never
forked into a second navigation stack. See [CHANGELOG.md](CHANGELOG.md) for the
full release notes and [docs/BUILDING.md](docs/BUILDING.md) for build details.

> The legacy Flutter `0.2.4` tree under `lib/` is preserved only as reference
> for the non-destructive Hive data migration; `android/` builds the native app.

## What Voyager is

Voyager is a **car-mode dashboard**, not another navigation app. It embeds
[Roadstr](https://github.com/roadstrapp/roadstr-app) — a free, OpenStreetMap-based
turn-by-turn navigator — and puts everything else you'd otherwise reach for
your phone for (music, podcasts, weather, spoken guidance, incoming calls and
message previews) into the same full-screen, glanceable surface. One floating
control bar, large touch targets everywhere, and everything that doesn't need
your attention right now stays out of the way until you ask for it.

## What to expect using it

- **One dashboard, every orientation.** Full-bleed MapLibre map with a floating
  control bar that adapts cleanly to portrait, landscape, and display cutouts.
- **Full Roadstr 1.6.0 navigation.** OpenStreetMap/MapLibre light & dark tiles
  with solar auto-dark, OSRM/GraphHopper/ORS and offline Valhalla routing,
  multi-stop planner and active-trip waypoints, transit routing, speed camera
  and ZTL alerts, motorway U-turn prevention, and Nostr community road reports.
- **Music from wherever your library lives.** Self-hosted Navidrome or Jellyfin
  (both configs retained with live connection probes) or local device storage
  via Android MediaStore with folder filters. Built on **AndroidX Media3** with
  Bluetooth/AVRCP and steering-wheel controls, plus a 5-band hardware equalizer
  with genre and driving presets.
- **Dedicated Podcasts tab.** Search the iTunes directory with no account,
  subscribe with bounded XXE-safe RSS/Atom parsing, offline feed caching, and
  saved resume positions sharing the same Media3 audio session.
- **Open-Meteo weather with driving hazards.** Coordinates are rounded before
  leaving the device; surfaces ice, fog, rain, and high-wind warnings alongside
  metric/imperial unit sync.
- **On-device speech.** Kokoro neural TTS (ONNX Runtime) and eSpeak-NG run
  entirely on the phone. Roadstr offline STT and Voyager's closed-vocabulary
  voice command dispatcher keep audio off the cloud.
- **Glanceable calls & messages.** Optional `InCallService` call controls and
  memory-only message previews (capped at 10, never persisted) with ambient
  read-aloud that never interrupts a turn maneuver.
- **Respects your display.** Leaves system/adaptive screen brightness untouched
  by default (`BRIGHTNESS_OVERRIDE_NONE`), dimming gently after sunset with a
  solar `SunCalc` scrim.
- **Nothing phones home.** No accounts, no analytics SDK, no crash telemetry,
  and no Google Play Services.

## Screenshots

<table>
<tr>
<td align="center"><img src="docs/screenshots/navigation-portrait.png" width="240"><br><sub>Navigation — portrait (Vatican City)</sub></td>
<td align="center"><img src="docs/screenshots/music.png" width="240"><br><sub>Music</sub></td>
<td align="center"><img src="docs/screenshots/podcast.png" width="240"><br><sub>Podcasts</sub></td>
</tr>
</table>

<img src="docs/screenshots/navigation-landscape.png" width="760"><br><sub>Navigation — landscape (Vatican City)</sub>

## Requirements

- Android 8.0+ (API 26+; compiled against API 36) phone, tablet, or head unit.
- Optional: a self-hosted [Navidrome](https://www.navidrome.org/) or
  [Jellyfin](https://jellyfin.org/) server for streamed music, or audio files
  already stored on the device.

## Getting started (building from source)

Requires **JDK 17+**, **Android SDK 36**, and **NDK `27.1.12297006`**.

```bash
# Fetch the pinned Roadstr 1.6.0 commit, apply patches, run JVM tests, and build debug APKs
bash tools/update_roadstr.sh
```

To prepare `.roadstr-native/` only and run Gradle manually:

```bash
bash tools/update_roadstr.sh --prepare-only
cd android
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

### Tracking upstream Roadstr updates

Roadstr is pinned in [`roadstr-integration/upstream.properties`](roadstr-integration/upstream.properties)
and tracked with [`tools/roadstr_upstream.py`](tools/roadstr_upstream.py):

```bash
python3 tools/roadstr_upstream.py verify                  # verify 11 patches + native SHA-256s offline
python3 tools/roadstr_upstream.py check                   # dry-run latest upstream tag + 3-way rebase
python3 tools/roadstr_upstream.py rebase --target v1.x.y --export
```

A weekly GitHub Actions workflow ([`.github/workflows/check-roadstr-upstream.yml`](.github/workflows/check-roadstr-upstream.yml))
also monitors upstream releases automatically.

### Signed release builds

Copy [`android/key.properties.template`](android/key.properties.template) to
`android/key.properties` and point it at your keystore, then run:

```bash
cd android
./gradlew :app:assembleRelease
```

Without `android/key.properties`, Gradle produces an unsigned release APK rather
than silently signing with a debug key.

## Documentation

- [Building the native app](docs/BUILDING.md)
- [Native architecture](docs/NATIVE_ARCHITECTURE.md)
- [Upstream Roadstr integration](docs/UPSTREAM_INTEGRATION.md)
- [Testing & verification](docs/TESTING.md)
- [Known limitations](docs/KNOWN_LIMITATIONS.md)
- [Writing a plugin](docs/PLUGIN_DEVELOPMENT.md)
- [Automotive UX guidelines](docs/AUTOMOTIVE_UX_GUIDELINES.md)
- [The open-source stack](docs/OPEN_SOURCE_STACK.md)
- [Setup: Navidrome](docs/SETUP_NAVIDROME.md) · [Jellyfin](docs/SETUP_JELLYFIN.md) · [Speech output](docs/SETUP_TTS.md) · [Voice commands / STT](docs/SETUP_VOSK_STT.md)
- [Legacy Flutter 0.2.4 migration](docs/migration/LEGACY_DATA_MIGRATION.md)

## Privacy & security

- **No account, ever.** Nothing in Voyager requires sign-up or sign-in.
- **No analytics, no crash telemetry.**
- **Hardware-backed secret storage.** Server credentials, routing keys, and
  optional Nostr keys are encrypted with randomized Android Keystore
  AES-256-GCM keys (`android:allowBackup="false"`). Secret dialogs apply
  `FLAG_SECURE`.
- **Salted Subsonic auth & bounded HTTP.** Navidrome uses per-request salted
  tokens; all music, podcast, and weather clients enforce strict response size
  caps and reject public cleartext HTTP via `ServerUrlPolicy` (while permitting
  user-configured LAN HTTP servers).
- **No Google Play Services.** Location uses Android's `LocationManager`
  directly; `tools/check_no_google.sh` verifies built APKs have no Play
  Services or Firebase classes.

## Testing

```bash
cd android
./gradlew :app:testDebugUnitTest
```

Runs 158 JVM unit tests covering plugin lifecycle, Media3 queue/transport
boundaries, Navidrome/Jellyfin/MediaStore music libraries, bounded RSS/Atom
parsing and resume, equalizer curves, weather rounding/hazards/cache, voice
command dispatch, host navigation commands, phone/SMS consent, brightness
defaults, and encrypted legacy Hive migration.

## Contributing

Issues and pull requests are welcome. See [Writing a plugin](docs/PLUGIN_DEVELOPMENT.md)
and [Automotive UX guidelines](docs/AUTOMOTIVE_UX_GUIDELINES.md) before
proposing new dashboard panels.

## License

Voyager is licensed under the [MIT License](LICENSE). Third-party components
(such as bundled eSpeak-NG) keep their own licences — see
[docs/OPEN_SOURCE_STACK.md](docs/OPEN_SOURCE_STACK.md).

## Support

If Voyager is useful to you, tips are welcome over Lightning:
⚡ `lwb89@blink.sv`
