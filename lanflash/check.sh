#!/usr/bin/env bash
set -euo pipefail
PROJ="$(cd "$(dirname "$0")" && pwd)"
JDK="${JAVA_HOME:-/home/user/jdk17}"
OUT="$PROJ/build/check"
rm -rf "$OUT"; mkdir -p "$OUT"
"$JDK/bin/javac" -encoding UTF-8 -d "$OUT" \
  "$PROJ/src/com/pocketlab/lanflash/LanProtocol.java" \
  "$PROJ/src/com/pocketlab/lanflash/WebPage.java" \
  "$PROJ/src/com/pocketlab/lanflash/LanFlashServer.java" \
  "$PROJ/tools/TestLanServer.java"
"$JDK/bin/java" -cp "$OUT" TestLanServer
