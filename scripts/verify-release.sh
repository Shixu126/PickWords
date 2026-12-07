#!/usr/bin/env bash
# Verify the release artifact: package identity, permissions, ABIs and signature.
set -euo pipefail

APK="${1:-app/build/outputs/apk/release/app-release.apk}"
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [[ -z "$SDK" && -f local.properties ]]; then
  SDK="$(sed -n 's/^sdk.dir=//p' local.properties)"
fi
if [[ -z "$SDK" ]]; then
  echo "Set ANDROID_HOME or local.properties sdk.dir" >&2
  exit 1
fi
BUILD_TOOLS="$(find "$SDK/build-tools" -maxdepth 1 -mindepth 1 -type d | sort -V | tail -1)"
AAPT2="$BUILD_TOOLS/aapt2"
APKSIGNER="$BUILD_TOOLS/apksigner"
TEST_APK="$APK"

test -f "$TEST_APK" || { echo "APK not found: $TEST_APK" >&2; exit 1; }

echo "== Package =="
"$AAPT2" dump badging "$TEST_APK" | grep -E "^(package:|sdkVersion|targetSdkVersion|native-code)" || true

echo "== Permissions =="
PERMISSIONS="$("$AAPT2" dump permissions "$TEST_APK")"
printf '%s\n' "$PERMISSIONS"
if grep -q "android.permission.INTERNET" <<<"$PERMISSIONS"; then
  echo "ERROR: INTERNET permission is present" >&2
  exit 1
fi
if grep -Eq "android.permission.(READ|WRITE)_EXTERNAL_STORAGE" <<<"$PERMISSIONS"; then
  echo "ERROR: storage permission is present" >&2
  exit 1
fi

echo "== Native ABIs =="
ABIS="$(unzip -Z1 "$TEST_APK" | grep -E '^lib/[^/]+/.+\.so$' | cut -d/ -f2 | sort -u || true)"
printf '%s\n' "$ABIS"
if [[ -n "$ABIS" && "$ABIS" != "arm64-v8a" ]]; then
  echo "ERROR: unexpected ABI present" >&2
  exit 1
fi

echo "== Signature =="
if [[ -x "$APKSIGNER" ]]; then
  "$APKSIGNER" verify --verbose --print-certs "$TEST_APK"
else
  java -jar "$BUILD_TOOLS/lib/apksigner.jar" verify --verbose --print-certs "$TEST_APK"
fi

echo "== Checksum =="
sha256sum "$TEST_APK"
echo "OK"
