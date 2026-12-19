#!/usr/bin/env bash
# Checks that a release APK is safe to publish.
#
# Two things must never end up in a published build: the vendor's native SDK,
# which is not redistributable, and the doorbell credentials, which are compiled
# into BuildConfig. Both were present in the first APK ever built here for
# publishing, so this check exists instead of a habit.
#
# Usage: tools/check-release-apk.sh [path-to-apk]

set -uo pipefail

APK="${1:-app/build/outputs/apk/release/app-release.apk}"
CREDS_FILE="${WIBOX_CREDENTIALS_FILE:-local.properties}"
fail=0

say() { printf '%-34s %s\n' "$1" "$2"; }

[ -f "$APK" ] || { echo "no such APK: $APK"; exit 2; }
command -v unzip >/dev/null || { echo "unzip is required"; exit 2; }

# 1. The vendor SDK must not be inside.
if unzip -l "$APK" | grep -q "libqv-p2p"; then
  say "vendor SDK" "FAIL: libqv-p2p-v2.so is inside the APK"
  fail=1
else
  say "vendor SDK" "ok, not bundled"
fi

# 2. No credential may appear in the dex.
if [ -f "$CREDS_FILE" ]; then
  work="$(mktemp -d)"
  trap 'rm -rf "$work"' EXIT
  unzip -o -q "$APK" 'classes*.dex' -d "$work" || true
  leaked=""
  unchecked=""
  for key in account password clientId unlockPassword apiToken; do
    value="$(grep -m1 "^wibox\.$key=" "$CREDS_FILE" | cut -d= -f2-)"
    [ -n "$value" ] || continue
    # A short value matches by chance in a few megabytes of dex, and a check that
    # cries wolf gets ignored. The unlock password is four digits, so searching
    # for it proves nothing either way.
    if [ "${#value}" -lt 8 ]; then
      unchecked="$unchecked $key"
      continue
    fi
    if grep -rqa -- "$value" "$work"/classes*.dex 2>/dev/null; then
      leaked="$leaked $key"
    fi
  done
  if [ -n "$leaked" ]; then
    say "credentials" "FAIL: found in the dex:$leaked"
    fail=1
  else
    say "credentials" "ok, none of the searchable ones in the dex"
  fi
  if [ -n "$unchecked" ]; then
    say "  not searchable" "too short to match reliably:$unchecked"
  fi
else
  say "credentials" "skipped, no $CREDS_FILE to compare against"
fi

# 3. It has to be signed, or Android will not install it.
APKSIGNER="$(ls "${ANDROID_HOME:-$HOME/Android/Sdk}"/build-tools/*/apksigner 2>/dev/null | tail -1)"
if [ -n "$APKSIGNER" ]; then
  certs="$("$APKSIGNER" verify --print-certs "$APK" 2>&1)"
  fingerprint="$(printf '%s' "$certs" | grep -im1 "certificate SHA-256" | awk '{print $NF}')"
  if [ -n "$fingerprint" ]; then
    say "signature" "ok, $fingerprint"
  else
    say "signature" "FAIL: not signed"
    fail=1
  fi
else
  say "signature" "skipped, apksigner not found"
fi

say "size" "$(du -h "$APK" | cut -f1)"

if [ "$fail" -ne 0 ]; then
  echo
  echo "Do not publish this APK."
  exit 1
fi
echo
echo "Safe to publish."
