#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
export JAVA_HOME="${JAVA_HOME:-/home/user/jdk17}"
DEFAULT_SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/home/user/android-sdk}}"
export ANDROID_SDK="${ANDROID_SDK:-$DEFAULT_SDK}"
APPS="codecards mathdrill examcompass mistharbor onemeter lanflash"
for app in $APPS; do
    echo "===== build: $app ====="
    ( cd "$ROOT/$app" && bash build.sh )
done
echo "===== dist ====="
ls -l "$ROOT"/dist/*.apk
