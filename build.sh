#!/usr/bin/env bash
set -euo pipefail

SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [[ -z "$SDK" ]]; then
  echo "ANDROID_HOME is not set" >&2
  exit 1
fi

PLATFORM_DIR="$(ls -d "$SDK"/platforms/android-35 "$SDK"/platforms/android-34 2>/dev/null | head -n1)"
BUILD_TOOLS="$(ls -d "$SDK"/build-tools/* 2>/dev/null | sort -V | tail -n1)"
ANDROID_JAR="$PLATFORM_DIR/android.jar"

echo "Using ANDROID_JAR=$ANDROID_JAR"
echo "Using BUILD_TOOLS=$BUILD_TOOLS"

OUT="build"
rm -rf "$OUT"
mkdir -p "$OUT/gen" "$OUT/obj" "$OUT/res_compiled" "$OUT/dex"

# 1. Compile & link resources
"$BUILD_TOOLS/aapt2" compile --dir res -o "$OUT/res_compiled.zip"
"$BUILD_TOOLS/aapt2" link \
  -I "$ANDROID_JAR" \
  --manifest AndroidManifest.xml \
  --java "$OUT/gen" \
  -o "$OUT/base.apk" \
  "$OUT/res_compiled.zip" \
  --auto-add-overlay \
  --min-sdk-version 26 \
  --target-sdk-version 35

# 2. Compile Java sources (target Java 11 bytecode for d8 compatibility)
find src "$OUT/gen" -name '*.java' > "$OUT/sources.txt"
javac --release 11 -Xlint:deprecation -classpath "$ANDROID_JAR" -d "$OUT/obj" @"$OUT/sources.txt"

# 3. Dex (release mode, optimized & shrunk)
CLASS_FILES=$(find "$OUT/obj" -name '*.class')
"$BUILD_TOOLS/d8" --release --min-api 26 --lib "$ANDROID_JAR" --output "$OUT/dex" $CLASS_FILES

# 4. Package classes.dex into APK with maximum deflate compression
(cd "$OUT/dex" && zip -9 -u ../base.apk classes.dex)

# 5. Zipalign
"$BUILD_TOOLS/zipalign" -f -p 4 "$OUT/base.apk" "$OUT/aligned.apk"

# 6. Ephemeral anonymous signing key (zero-doxxing)
KEYSTORE="$OUT/ephemeral.jks"
keytool -genkeypair -v \
  -keystore "$KEYSTORE" \
  -storepass android -keypass android \
  -alias birtoolbox \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -dname "CN=BirToolbox, O=OpenSource, C=US" >/dev/null 2>&1

"$BUILD_TOOLS/apksigner" sign \
  --ks "$KEYSTORE" \
  --ks-pass pass:android \
  --key-pass pass:android \
  --ks-key-alias birtoolbox \
  --v1-signing-enabled false \
  --v2-signing-enabled true \
  --v3-signing-enabled true \
  --out "$OUT/birtoolbox.apk" \
  "$OUT/aligned.apk"

"$BUILD_TOOLS/apksigner" verify --verbose "$OUT/birtoolbox.apk"

APK_BYTES=$(stat -c%s "$OUT/birtoolbox.apk")
LOC=$(wc -l src/com/birtoolbox/*.java | tail -n1 | awk '{print $1}')
echo "=== BUILD SUMMARY ==="
echo "APK size: ${APK_BYTES} bytes ($((APK_BYTES / 1024)) KB)"
echo "Java LOC: ${LOC}"
