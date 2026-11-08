# Testing

## JVM

From `android/`, after `tools/update_roadstr.sh --prepare-only`:

```bash
./gradlew :app:testDebugUnitTest
```

`tools/update_roadstr.sh` without `--prepare-only` runs the same tests and then assembles the debug APK.

These tests cover plugin lifecycle, the voice parser and dispatcher, podcast feed limits, weather hazards, the legacy Hive fixture, and the host-command bus. They do not drive a phone, a GPS fix, or a speaker.

## What is not claimed

A green JVM run is not a device result. The checks that still need a phone or a head unit are listed in `docs/KNOWN_LIMITATIONS.md` and in the verification section of `docs/migration/FEATURE_PARITY_MATRIX.md`.

Do not treat an upstream Roadstr device note as a Voyager result. The integration test is Voyager's own APK.

## Before a release

1. `tools/update_roadstr.sh` on a clean tree.
2. Install a signed release APK over an installed Voyager `0.2.4` and confirm the legacy import.
3. Walk the device list in `docs/KNOWN_LIMITATIONS.md`.
4. Confirm the APK does not contain the Flutter engine.
