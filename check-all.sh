#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
APPS="codecards mathdrill examcompass mistharbor onemeter lanflash"
for app in $APPS; do
    echo "===== check: $app ====="
    ( cd "$ROOT/$app" && bash check.sh )
done
echo "ALL CHECKS PASSED"
