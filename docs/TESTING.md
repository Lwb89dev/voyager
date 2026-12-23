# Testing

## JVM unit tests

From `android/`, after `bash tools/update_roadstr.sh --prepare-only`:

```bash
./gradlew :app:testDebugUnitTest
```

`bash tools/update_roadstr.sh` runs the same 158 JVM unit tests and assembles the debug APKs.

The suite covers:
- Plugin lifecycle and concurrent failure isolation.
- Music clients (Navidrome Subsonic auth, Jellyfin REST, MediaStore compilations/folders), Media3 queue/3-second previous-track restart, and 5-band equalizer curves.
- Podcast directory, bounded XXE-safe RSS/Atom parser, offline cache, and resume position logic.
- Weather Open-Meteo rounding, hazard classification, and fresh/stale cache behavior.
- Voice command parser, dispatcher, and Roadstr `NativeHostCommandBus` routing.
- Phone call state and separate SMS/notification preview consent + 10-message cap.
- Solar night dimming (`SunCalc`) and initial brightness/preference defaults (`BRIGHTNESS_OVERRIDE_NONE`).
- Legacy encrypted Hive 2.2.3 migration (v3: preferences, music drafts, folders, EQ, podcasts, favorites, history, parking, identity).

## Upstream patch & artifact checks

```bash
python3 tools/roadstr_upstream.py verify   # verifies all 11 patches + 9 native asset SHA-256s
bash tools/check_no_google.sh <apk>        # verifies built APK contains no Play Services / Firebase
```

## What is not claimed by JVM or emulator checks

A green JVM or headless emulator run is not a physical-device result. Hardware and production checks that still require a phone or head unit are tracked explicitly in `docs/KNOWN_LIMITATIONS.md`.

## Before a release

1. `bash tools/update_roadstr.sh` on a clean tree.
2. `python3 tools/roadstr_upstream.py verify`.
3. `./gradlew :app:testDebugUnitTest :app:assembleRelease` with `android/key.properties`.
4. Run `bash tools/check_no_google.sh` on the release APK and confirm no Flutter engine or Play Services classes are present.
5. Verify signed in-place upgrade and real-device items listed in `docs/KNOWN_LIMITATIONS.md`.
