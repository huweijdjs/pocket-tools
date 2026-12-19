#!/usr/bin/env bash
set -euo pipefail
APP_SLUG="examcompass"
PROJ="$(cd "$(dirname "$0")" && pwd)"
ROOT="$(cd "$PROJ/.." && pwd)"
SDK="${ANDROID_SDK:-${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/home/user/android-sdk}}}"
BT="$SDK/build-tools/35.0.0"
PLATFORM="$SDK/platforms/android-35/android.jar"
JDK="${JAVA_HOME:-/home/user/jdk17}"
JAVAC="$JDK/bin/javac"
KEYTOOL="$JDK/bin/keytool"
VERSION="$(sed -n 's/.*android:versionName="\([^"]*\)".*/\1/p' "$PROJ/AndroidManifest.xml" | head -1)"
BUILD="$PROJ/build"
DIST="$ROOT/dist"
rm -rf "$BUILD"
mkdir -p "$BUILD/classes" "$BUILD/dex" "$BUILD/gen" "$DIST"

echo "[1/7] aapt2 compile res ..."
"$BT/aapt2" compile --dir "$PROJ/res" -o "$BUILD/res.zip"
echo "[2/7] aapt2 link ..."
"$BT/aapt2" link -o "$BUILD/app.unsigned.apk" -I "$PLATFORM" \
    --manifest "$PROJ/AndroidManifest.xml" --min-sdk-version 26 --target-sdk-version 35 \
    --java "$BUILD/gen" "$BUILD/res.zip"
echo "[3/7] javac ..."
find "$PROJ/src" "$BUILD/gen" -name '*.java' > "$BUILD/sources.txt"
"$JAVAC" -encoding UTF-8 -source 8 -target 8 -Xlint:-options -classpath "$PLATFORM" \
    -d "$BUILD/classes" @"$BUILD/sources.txt"
echo "[4/7] d8 ..."
"$BT/d8" --lib "$PLATFORM" --min-api 26 --output "$BUILD/dex" $(find "$BUILD/classes" -name '*.class')
echo "[5/7] pack classes.dex ..."
( cd "$BUILD/dex" && zip -q -j "$BUILD/app.unsigned.apk" classes.dex )
echo "[6/7] zipalign + keystore ..."
"$BT/zipalign" -f -p 4 "$BUILD/app.unsigned.apk" "$BUILD/app.aligned.apk"
KS="$PROJ/debug.keystore"
if [ ! -f "$KS" ] && [ -n "${KEYSTORE_B64:-}" ]; then
    printf '%s' "$KEYSTORE_B64" | base64 -d > "$KS" || rm -f "$KS"
fi
if [ ! -f "$KS" ] && [ -f "$ROOT/signing/debug.keystore.b64" ]; then
    base64 -d "$ROOT/signing/debug.keystore.b64" > "$KS"
fi
if [ ! -f "$KS" ]; then
    "$KEYTOOL" -genkeypair -keystore "$KS" -alias jingping \
        -keyalg RSA -keysize 2048 -validity 10000 -storepass android -keypass android \
        -dname "CN=JingPing, O=Local, C=CN" >/dev/null 2>&1
fi
echo "[7/7] apksigner ..."
OUT="$DIST/${APP_SLUG}-v${VERSION}.apk"
"$BT/apksigner" sign --ks "$KS" --ks-pass pass:android --key-pass pass:android --out "$OUT" "$BUILD/app.aligned.apk"
"$BT/apksigner" verify --print-certs "$OUT" | head -4
echo "OK -> $OUT"
ls -l "$OUT"
