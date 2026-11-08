# Building the native app

The Android application on this branch is Kotlin and Jetpack Compose. `lib/` is the previous Flutter application, kept so the legacy Hive migration and the old behavior can be checked. It is not the app that `android/` builds.

## Requirements

- JDK 17
- Android SDK 36 and NDK `27.1.12297006`
- The Gradle wrapper in `android/`
- Network access the first time, so `tools/update_roadstr.sh` can fetch the pinned Roadstr commit

Roadstr is not a Gradle dependency from Maven. The build compiles the pinned checkout in `.roadstr-native/`, which is generated and gitignored.

## Prepare Roadstr and build

```bash
tools/update_roadstr.sh
```

That script checks out the commit in `roadstr-integration/upstream.properties`, applies `patches/roadstr-native/`, compiles the integration library, runs Voyager's JVM tests, and assembles the debug APK.

To fetch and patch without building:

```bash
tools/update_roadstr.sh --prepare-only
```

After that, from `android/`:

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleRelease
```

`assembleDebug` writes the universal debug APK and the ABI splits under `android/app/build/outputs/apk/debug/`. Release builds are minified. A signed release is produced only when `android/key.properties` points at the existing Voyager keystore. That file is gitignored. Do not commit it.

## Identity

| | |
| --- | --- |
| Application ID | `com.voyager.voyager` |
| versionCode | 7 |
| versionName | 0.3.0 |
| minSdk | 26 |
| Roadstr pin | `roadstr-integration/upstream.properties` |

The id and the version code stay on the Flutter upgrade path. versionCode 6 was `0.2.4+6`.
