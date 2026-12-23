#!/usr/bin/env bash
# Fails if a built APK contains Google proprietary libraries or endpoints.
#
# Voyager uses Android's own LocationManager directly; nothing calls Play
# Services, Firebase, or Google web search. Gradle excludes Google proprietary
# groups at the root (android/build.gradle.kts), and this script verifies the
# built APK artifact directly.
set -euo pipefail

APK="${1:-android/app/build/outputs/apk/release/app-arm64-v8a-release.apk}"
if [[ ! -f "$APK" ]]; then
  echo "APK not found: $APK" >&2
  echo "Usage: tools/check_no_google.sh [path-to-apk]" >&2
  exit 1
fi

echo "Scanning $(basename "$APK") ($(du -h "$APK" | cut -f1))"

# Searched as raw bytes across the whole archive: class names survive in the dex
# string pool and native libraries whether or not code is reachable.
whole_apk_patterns=(
  "com/google/android/gms"
  "com/google/android/play"
  "com/google/android/finsky"
  "com/google/android/location"
  "com/google/firebase"
  "com/google/mlkit"
  "com/google/android/datatransport"
  "com/google/android/ads"
  "com/google/ads"
  "com/google/android/ump"
  "maps.googleapis.com"
  "fonts.googleapis.com"
  "speech.googleapis.com"
)

# Scanned in DEX + manifest (ignoring upstream Valhalla's embedded IANA tzdata
# historical comments in libvalhalla-wrapper.so).
dex_patterns=(
  "www.google.com/search"
  "startpage.com"
)

failed=0
for pattern in "${whole_apk_patterns[@]}"; do
  count="$(grep -a -c "$pattern" "$APK" || true)"
  if [[ "$count" -gt 0 ]]; then
    echo "  FOUND $pattern ($count matches)"
    failed=1
  else
    echo "  clean: $pattern"
  fi
done

python3 - "$APK" "${dex_patterns[@]}" <<'PY' || failed=1
import sys, zipfile
apk_path = sys.argv[1]
patterns = [p.encode("utf-8") for p in sys.argv[2:]]
bad = False
with zipfile.ZipFile(apk_path) as zf:
    targets = [n for n in zf.namelist() if n.endswith(".dex") or n == "AndroidManifest.xml"]
    for pat in patterns:
        hits = [n for n in targets if pat in zf.read(n)]
        if hits:
            print(f"  FOUND {pat.decode()} in {', '.join(hits)}")
            bad = True
        else:
            print(f"  clean (dex/manifest): {pat.decode()}")
if bad:
    raise SystemExit(1)
PY

if (( failed )); then
  echo >&2
  echo "Google proprietary classes or search endpoints are in the APK." >&2
  echo "Check the exclusions in android/build.gradle.kts and Roadstr patch 0006." >&2
  exit 1
fi

echo "No Google proprietary libraries or endpoints in the APK."
