#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "$0")" && pwd)"
SDK_DIR="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
BUILD_TOOLS="$SDK_DIR/build-tools/36.1.0"
PLATFORM_JAR="$SDK_DIR/platforms/android-34/android.jar"

if [ -d "/Applications/Android Studio.app/Contents/jbr/Contents/Home/bin" ]; then
  JAVA_BIN="/Applications/Android Studio.app/Contents/jbr/Contents/Home/bin"
else
  JAVA_BIN="$(dirname "$(which java)")"
fi

BUILD_DIR="$PROJECT_DIR/build"
rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR/gen" "$BUILD_DIR/obj" "$BUILD_DIR/dex" "$BUILD_DIR/res_compiled"

echo "1/6 Compiling resources with aapt2..."
"$BUILD_TOOLS/aapt2" compile --dir "$PROJECT_DIR/res" -o "$BUILD_DIR/res_compiled/res.zip"

echo "2/6 Linking resources with aapt2..."
"$BUILD_TOOLS/aapt2" link \
  -o "$BUILD_DIR/unsigned.apk" \
  -I "$PLATFORM_JAR" \
  --manifest "$PROJECT_DIR/AndroidManifest.xml" \
  --java "$BUILD_DIR/gen" \
  --auto-add-overlay \
  "$BUILD_DIR/res_compiled/res.zip"

echo "3/6 Compiling Java sources (target Java 8)..."
"$JAVA_BIN/javac" \
  --release 8 \
  -classpath "$PLATFORM_JAR" \
  -d "$BUILD_DIR/obj" \
  $(find "$PROJECT_DIR/src" "$BUILD_DIR/gen" -name "*.java")

echo "4/6 Dexing bytecode with d8..."
JAVA_HOME="$(dirname "$JAVA_BIN")" PATH="$JAVA_BIN:$PATH" \
  "$BUILD_TOOLS/d8" \
  --min-api 16 \
  --lib "$PLATFORM_JAR" \
  --output "$BUILD_DIR/dex" \
  $(find "$BUILD_DIR/obj" -name "*.class")

echo "5/6 Adding classes.dex and aligning APK..."
(cd "$BUILD_DIR/dex" && zip -u "$BUILD_DIR/unsigned.apk" classes.dex)
"$BUILD_TOOLS/zipalign" -f -p 4 "$BUILD_DIR/unsigned.apk" "$BUILD_DIR/aligned.apk"

echo "6/6 Signing APK with debug keystore..."
KEYSTORE="$BUILD_DIR/debug.keystore"
if [ ! -f "$PROJECT_DIR/debug.keystore" ]; then
  "$JAVA_BIN/keytool" -genkeypair -v \
    -keystore "$PROJECT_DIR/debug.keystore" \
    -storepass android -alias androiddebugkey -keypass android \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=PhoneboxClock,O=Android,C=US" >/dev/null 2>&1
fi

VERSION_NAME="$(sed -n 's/.*android:versionName="\([^"]*\)".*/\1/p' "$PROJECT_DIR/AndroidManifest.xml" | head -n 1)"
APK_NAME="PhoneboxClock-v${VERSION_NAME:-dev}.apk"

JAVA_HOME="$(dirname "$JAVA_BIN")" PATH="$JAVA_BIN:$PATH" \
  "$BUILD_TOOLS/apksigner" sign \
  --ks "$PROJECT_DIR/debug.keystore" \
  --ks-pass pass:android \
  --key-pass pass:android \
  --ks-key-alias androiddebugkey \
  --v1-signing-enabled true \
  --v2-signing-enabled true \
  --out "$BUILD_DIR/$APK_NAME" \
  "$BUILD_DIR/aligned.apk"

echo "Done! APK ready at: $BUILD_DIR/$APK_NAME"
ls -lh "$BUILD_DIR/$APK_NAME"
