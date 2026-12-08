#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
SDK_ROOT="$HOME/.local/dev/android-sdk"
BUILD_TOOLS="$SDK_ROOT/build-tools/35.0.0"
ANDROID_JAR="$SDK_ROOT/platforms/android-34/android.jar"

export JAVA_HOME="$HOME/.local/dev/lib/jvm"
export PATH="$JAVA_HOME/bin:$BUILD_TOOLS:$PATH"

SRC_DIR="$SCRIPT_DIR/app/src/main"
BUILD_DIR="$SCRIPT_DIR/build"
rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR/compiled_res" "$BUILD_DIR/gen" "$BUILD_DIR/obj" "$BUILD_DIR/dex"

# 1. Compile resources with aapt2
aapt2 compile --dir "$SRC_DIR/res" -o "$BUILD_DIR/compiled_res/res.zip"

# 2. Link resources & generate R.java + base APK
aapt2 link \
  -o "$BUILD_DIR/sana-unaligned.apk" \
  -I "$ANDROID_JAR" \
  --manifest "$SRC_DIR/AndroidManifest.xml" \
  --java "$BUILD_DIR/gen" \
  "$BUILD_DIR/compiled_res/res.zip" \
  --auto-add-overlay

# 3. Compile Java sources (MainActivity.java + generated R.java)
find "$SRC_DIR/java" "$BUILD_DIR/gen" -name "*.java" > "$BUILD_DIR/sources.txt"
javac -source 8 -target 8 \
  -bootclasspath "$ANDROID_JAR:$BUILD_TOOLS/core-lambda-stubs.jar" \
  -classpath "$ANDROID_JAR" \
  -d "$BUILD_DIR/obj" \
  @"$BUILD_DIR/sources.txt"

# 4. Convert .class files to Android DEX (classes.dex)
d8 --min-api 24 --lib "$ANDROID_JAR" --output "$BUILD_DIR/dex" $(find "$BUILD_DIR/obj" -name "*.class")

# 5. Add classes.dex into APK
(cd "$BUILD_DIR/dex" && zip -q -u "$BUILD_DIR/sana-unaligned.apk" classes.dex)

# 6. Zipalign APK (required by Android 11+)
zipalign -f -p 4 "$BUILD_DIR/sana-unaligned.apk" "$BUILD_DIR/sana-aligned.apk"

# 7. Sign APK with persistent keystore (apksigner v2+v3)
KEYSTORE="$HOME/.local/dev/sana-android.jks"
if [ ! -f "$KEYSTORE" ]; then
  keytool -genkeypair -v \
    -keystore "$KEYSTORE" \
    -storepass sana2026 \
    -keypass sana2026 \
    -alias sana \
    -keyalg RSA \
    -keysize 2048 \
    -validity 10000 \
    -dname "CN=Sana Smart Clinic, OU=IT, O=Sana Health, L=Taraz, C=KZ"
fi

OUT_APK="$SCRIPT_DIR/Sana.apk"
apksigner sign \
  --ks "$KEYSTORE" \
  --ks-pass pass:sana2026 \
  --key-pass pass:sana2026 \
  --ks-key-alias sana \
  --out "$OUT_APK" \
  "$BUILD_DIR/sana-aligned.apk"

apksigner verify --verbose "$OUT_APK" | head -n 6
ls -lh "$OUT_APK"
echo "APK BUILT SUCCESSFULLY: $OUT_APK"
