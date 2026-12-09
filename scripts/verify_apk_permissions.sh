#!/usr/bin/env bash
set -euo pipefail

if [[ $# -lt 1 ]]; then
  echo "Usage: $0 <apk> [<apk> ...]" >&2
  exit 2
fi

sdk_root="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
analyzer=""
if command -v apkanalyzer >/dev/null 2>&1; then
  analyzer="$(command -v apkanalyzer)"
else
  for candidate in \
    "$sdk_root/cmdline-tools/latest/bin/apkanalyzer" \
    "$sdk_root/tools/bin/apkanalyzer"; do
    if [[ -n "$sdk_root" && -x "$candidate" ]]; then
      analyzer="$candidate"
      break
    fi
  done
fi

if [[ -z "$analyzer" ]]; then
  echo "apkanalyzer was not found in PATH or the Android SDK." >&2
  exit 1
fi

for apk in "$@"; do
  if [[ ! -f "$apk" ]]; then
    echo "APK not found: $apk" >&2
    exit 1
  fi
  permissions="$("$analyzer" manifest permissions "$apk")"
  if grep -Fq 'android.permission.INTERNET' <<<"$permissions"; then
    echo "Unexpected Internet permission in $apk:" >&2
    grep -F 'android.permission.INTERNET' <<<"$permissions" >&2 || true
    exit 1
  fi
  echo "Verified no Internet permission: $apk"
done
