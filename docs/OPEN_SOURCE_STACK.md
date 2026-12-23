# The open-source stack

Voyager has no proprietary dependencies, no accounts, no telemetry and no
first-party servers. This is the complete list of what the native Kotlin /
Jetpack Compose app (v1.6.0) uses and what leaves the device.

## Components

| Concern | Tool | Licence | Where it runs |
| --- | --- | --- | --- |
| UI | Jetpack Compose (Material 3) | Apache 2.0 | On device |
| Navigation & maps | [Roadstr 1.6.0](https://github.com/roadstrapp/roadstr-app) + MapLibre Native 13.5.2 | MIT / BSD-2-Clause | On device |
| Routing | OSRM / GraphHopper / ORS / Valhalla (offline) | BSD / Apache 2.0 / MIT | Public, self-hosted, or on device |
| Map data & POIs | OpenStreetMap, Overpass API, Nominatim | ODbL | Public / offline MBTiles & PMTiles |
| Road reports | Nostr relays (NIP-55/NIP-46 Amber or local `nsec`) | — | Public or user relays |
| Music | Navidrome (Subsonic API) / Jellyfin / MediaStore | GPL v3 / GPL v2 / AOSP | Your server or on device |
| Media playback | AndroidX Media3 (ExoPlayer + MediaSession) | Apache 2.0 | On device |
| Speech output | Kokoro (ONNX Runtime) + eSpeak-NG | Apache 2.0 / GPL v3 | On device |
| Speech input | Roadstr offline STT + Voyager closed-vocabulary parser | Apache 2.0 / GPL v3 | On device |
| Weather | Open-Meteo | CC BY-SA | Public, keyless |
| Location | Android `LocationManager` | AOSP | On device |
| Telephony | Android Telecom (`InCallService`) | AOSP | On device |
| Storage | Android Keystore AES-256-GCM + `SharedPreferences` | AOSP | On device |
| Concurrency & state | Kotlin Coroutines & `StateFlow` | Apache 2.0 | On device |

## What leaves the device

Everything below happens only when the corresponding feature is used.

| Goes to | What | When |
| --- | --- | --- |
| Routing provider | Origin, destination, waypoints | Computing an online route |
| Tile servers | Tile coordinates, IP | Panning an online map |
| Overpass / Nominatim | Search terms, coarse area | Searching, POIs, zones |
| Open-Meteo | Coordinates rounded to 2 dp | Weather refresh |
| iTunes directory / podcast RSS | Search terms, feed URLs | Searching or refreshing podcasts |
| Nostr relays | Geohash / signed report events | Road reports or optional sync |
| Your music server | Track requests, salted auth token / API key | Streamed playback |

Nothing else. No analytics or crash-reporting SDK exists anywhere in the codebase.

## What never leaves the device

- Speech synthesis and offline speech recognition — both run locally.
- Incoming calls and notification/SMS previews — held in memory only (capped at 10), optionally spoken, then dropped. Never persisted or transmitted.
- Server credentials, routing keys, and optional Nostr keys — encrypted with Android Keystore AES-256-GCM (`android:allowBackup="false"`).
- Favourites, search history, and parked position — encrypted locally unless you explicitly export or enable Nostr sync.

## Deliberate exclusions

**Google Play Services.** Not depended on anywhere; location goes directly through Android's `LocationManager`. `tools/check_no_google.sh` verifies built APKs contain no Play Services or Firebase classes.

**Firebase, Crashlytics, any crash reporter.** A crash report contains a stack trace, and a stack trace from a navigation app can leak coordinates.

**Cloud speech.** Sending a car's microphone to a server is the single worst privacy trade in an automotive app.

## Licence

Voyager is licensed under the [MIT License](../LICENSE), matching Roadstr 1.6.0.
Third-party components (such as bundled eSpeak-NG under GPL v3) keep their own licences.
