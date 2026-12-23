# Roadstr upstream integration

## Integrated revision

Voyager integrates **Roadstr 1.6.0**, commit `2811ac9ceb8df2ffb141105bca46eb0e517109f6`. The stable release tag commit — never a moving branch — is the build input.

`roadstr-integration/upstream.properties` is the authoritative pin. The upstream mirror is `.roadstr-native/`, which is generated and gitignored (and can be overridden for CI or dry-run builds via `ROADSTR_NATIVE_MIRROR`).

## Integration shape

The local `:roadstr-integration` Android library build points at the pinned `.roadstr-native` source trees. It compiles Roadstr's real native `core`, `feature`, and `service` sources (including `watchmap`, `transit`, `offline`, `nostr`, `meshcore`, `speech`), resources, assets, MapLibre renderer, voice runtime, and application gateways. Roadstr's own Gradle files are not modified.

The 11 patches under `patches/roadstr-native/` are split cleanly into two tiers:

- **`0001`–`0006` (upstream-ready embedding & privacy primitives)**:
  1. reusable library/runtime hooks and production guidance holder;
  2. speech gateway embedding;
  3. optional host screen-brightness ceiling (Voyager defaults `min_brightness` to `0.0` so system brightness stays untouched);
  4. one-slot host navigation command bus (`NativeHostCommandBus`) + ambient host speech queue;
  5. full-screen chrome clearance callback;
  6. removal of Google/Startpage search and generic system recognizer fallbacks.
- **`0007`–`0011` (disjoint Voyager integration & parity layers)**:
  7. voice preview and Kokoro mixed-precision ONNX 1.23 graph-optimization fix;
  8. search ranking/history, multi-stop planner, place title priority, and active-navigation waypoints;
  9. optional local `nsec` identity alongside Amber, public reporter profiles, enriched report history, inbox, and road-event/Nostr dialogs;
  10. Voyager map chrome, home bar, theme-tinted compass, HUD/ZTL clearance, and modal parking sheets;
  11. host live preferences bridge, dark-tile / solar `SunCalc` auto-dark switching, and shell hooks.

Because `0007`–`0011` touch disjoint file sets and carry standard `diff --git` headers, Git 3-way rebase handles upstream updates with minimal manual conflict resolution.

## Verifying, checking, and updating

Prepare the pinned revision, verify patches, test, and build:

```bash
bash tools/update_roadstr.sh
```

Offline integrity verification (patches + all 9 bundled native `.so`/asset SHA-256 checksums + byte-for-byte mirror check):

```bash
python3 tools/roadstr_upstream.py verify
```

Check whether a newer Roadstr release tag exists, dry-run direct apply and 3-way rebase, check Kotlin source-set drift, and check native `.so` SHA-256s without touching `.roadstr-native/`:

```bash
python3 tools/roadstr_upstream.py check
```

Rebase all patches onto a new Roadstr release tag using Git 3-way merge and export refreshed patches + `upstream.properties`:

```bash
python3 tools/roadstr_upstream.py rebase --target v1.x.y --export
```

If a rebase pauses on a conflict, resolve the conflict in the printed workdir, run `git add <files> && git rebase --continue`, and export with:

```bash
python3 tools/roadstr_upstream.py export --workdir <dir> --version v1.x.y
```

## Automated CI monitoring

- `.github/workflows/native-android.yml` builds and tests every push/PR cleanly from `tools/update_roadstr.sh`.
- `.github/workflows/check-roadstr-upstream.yml` runs weekly (and on manual `workflow_dispatch`), checks for newer Roadstr release tags, runs candidate Gradle compile + JVM tests whenever patches and checksums are clean, and opens or updates a single deduplicated tracking issue when a new release is available.

## Compatibility failure policy

A patch conflict, removed public type, native binary checksum mismatch, source-set mismatch, test failure, or APK failure blocks the update. Never skip a patch, drop a checksum check, or silently fall back to an older source file to make a build green.
