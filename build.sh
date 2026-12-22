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
mkdir -p "$OUT/gen" "$OUT/obj" "$OUT/res_compiled" "$OUT/dex" "$OUT/apk_dir"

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

# 2. Compile Java sources without debug tables
find src "$OUT/gen" -name '*.java' > "$OUT/sources.txt"
javac -g:none --release 11 -Xlint:deprecation -classpath "$ANDROID_JAR" -d "$OUT/obj" @"$OUT/sources.txt"

# 3. Dex with R8 full-mode shrinking/lambda-merging when available, else d8
CLASS_FILES=$(find "$OUT/obj" -name '*.class')
R8_JAR=""
if [[ -f "$BUILD_TOOLS/lib/d8.jar" ]] && javap -cp "$BUILD_TOOLS/lib/d8.jar" com.android.tools.r8.R8 >/dev/null 2>&1; then
  R8_JAR="$BUILD_TOOLS/lib/d8.jar"
elif [[ -f "r8.jar" ]]; then
  R8_JAR="r8.jar"
fi

if [[ -n "$R8_JAR" ]] && [[ -f "r8.pro" ]]; then
  echo "DEX compiler: R8 ($R8_JAR)"
  java -cp "$R8_JAR" com.android.tools.r8.R8 \
    --release --min-api 26 \
    --lib "$ANDROID_JAR" \
    --pg-conf r8.pro \
    --output "$OUT/dex" \
    $CLASS_FILES
else
  echo "DEX compiler: d8"
  "$BUILD_TOOLS/d8" --release --min-api 26 --lib "$ANDROID_JAR" --output "$OUT/dex" $CLASS_FILES
fi

# 4. Re-pack APK with uncompressed resources.arsc (required API 30+) and max deflate on everything else
(cd "$OUT/apk_dir" && unzip -q ../base.apk)
cp "$OUT/dex/classes.dex" "$OUT/apk_dir/"
rm -f "$OUT/packed.apk"
if command -v 7z >/dev/null 2>&1; then
  echo "Packer: 7z (mx=9, mfb=258, mpass=15)"
  (cd "$OUT/apk_dir" && 7z a -tzip -mx=0 ../packed.apk resources.arsc >/dev/null && \
    7z a -tzip -mx=9 -mfb=258 -mpass=15 ../packed.apk AndroidManifest.xml classes.dex res >/dev/null)
else
  echo "Packer: zip -9"
  (cd "$OUT/apk_dir" && zip -0 -X -q ../packed.apk resources.arsc && \
    zip -9 -X -q -r ../packed.apk AndroidManifest.xml classes.dex res)
fi

# 5. Zipalign
"$BUILD_TOOLS/zipalign" -f -p 4 "$OUT/packed.apk" "$OUT/aligned.apk"

# 6. Ephemeral ECDSA P-256 signing key (smaller sig block, valid Android 7-16)
KEYSTORE="$OUT/ephemeral.jks"
keytool -genkeypair -v \
  -keystore "$KEYSTORE" \
  -storepass android -keypass android \
  -alias birtoolbox \
  -keyalg EC -keysize 256 -validity 10000 \
  -dname "CN=BirToolbox, O=OpenSource, C=US" >/dev/null 2>&1

"$BUILD_TOOLS/apksigner" sign \
  --ks "$KEYSTORE" \
  --ks-pass pass:android \
  --key-pass pass:android \
  --ks-key-alias birtoolbox \
  --v1-signing-enabled false \
  --v2-signing-enabled true \
  --v3-signing-enabled false \
  --out "$OUT/birtoolbox.apk" \
  "$OUT/aligned.apk"

"$BUILD_TOOLS/apksigner" verify --verbose "$OUT/birtoolbox.apk"

APK_BYTES=$(stat -c%s "$OUT/birtoolbox.apk")
LOC=$(wc -l src/com/birtoolbox/*.java | tail -n1 | awk '{print $1}')
echo "=== BUILD SUMMARY ==="
echo "APK size: ${APK_BYTES} bytes ($((APK_BYTES / 1024)) KB)"
echo "Java LOC: ${LOC}"
