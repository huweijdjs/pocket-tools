#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
export JAVA_HOME="${JAVA_HOME:-/home/user/jdk17}"
export ANDROID_SDK="${ANDROID_SDK:-/home/user/android-sdk}"
APPS="codecards mathdrill examcompass mistharbor onemeter lanflash"
for app in $APPS; do
    echo "===== build: $app ====="
    ( cd "$ROOT/$app" && bash build.sh )
done
echo "===== dist ====="
ls -l "$ROOT"/dist/*.apk
