# Building the native app

Voyager is a native Kotlin and Jetpack Compose Android application. `lib/` is the legacy Flutter `0.2.4` application, kept only as reference for legacy Hive migration and prior behavior. It is not what `android/` builds.

## Requirements

- JDK 17+
- Android SDK 36 and NDK `27.1.12297006`
- The Gradle wrapper in `android/`
- Network access the first time, so `tools/update_roadstr.sh` can fetch the pinned Roadstr commit

Roadstr is not a Maven dependency. `:roadstr-integration` compiles the pinned checkout in `.roadstr-native/` (or `ROADSTR_NATIVE_MIRROR` if set), which is generated and gitignored.

## Prepare Roadstr and build

```bash
bash tools/update_roadstr.sh
```

That script checks out the commit in `roadstr-integration/upstream.properties`, applies all 11 patches in `patches/roadstr-native/`, compiles `:roadstr-integration`, runs Voyager's 158 JVM tests, and assembles the debug APKs.

To fetch and patch without building:

```bash
bash tools/update_roadstr.sh --prepare-only
```

To verify offline that all patches apply cleanly and all bundled native asset SHA-256 checksums match:

```bash
python3 tools/roadstr_upstream.py verify
```

After preparing `.roadstr-native/`, from `android/`:

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleRelease
```

`assembleDebug` and `assembleRelease` emit ABI splits (`arm64-v8a`, `armeabi-v7a`, `x86_64`) and a `universal` APK under `android/app/build/outputs/apk/`. Release builds use R8 minification and resource shrinking. A signed release is produced only when `android/key.properties` points at the release keystore. That file is gitignored — never commit it.

## Identity

| | |
| --- | --- |
| Application ID | `com.voyager.voyager` |
| versionCode | `2008` |
| versionName | `1.0.0` (built on Roadstr `1.6.0`) |
| minSdk / targetSdk | `26` / `36` |
| Roadstr pin | `roadstr-integration/upstream.properties` |

`com.voyager.voyager` and `versionCode 2008` stay directly on the upgrade path from `v1.6.0` (`2007`) and Flutter `0.2.4+6`.
