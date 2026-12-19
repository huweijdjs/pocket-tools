#!/usr/bin/env bash
set -euo pipefail
PROJ="$(cd "$(dirname "$0")" && pwd)"
JDK="${JAVA_HOME:-/home/user/jdk17}"
OUT="$PROJ/build/check"
SRC="$PROJ/src/com/pocketlab/codecards/Card.java $PROJ/src/com/pocketlab/codecards/CodeExtractor.java"
rm -rf "$OUT"; mkdir -p "$OUT"
"$JDK/bin/javac" -encoding UTF-8 -d "$OUT" $SRC "$PROJ/tools/TestCodeExtractor.java"
"$JDK/bin/java" -cp "$OUT" TestCodeExtractor
