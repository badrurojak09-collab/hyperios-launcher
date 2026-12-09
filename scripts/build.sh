#!/usr/bin/env bash
# Builds a signed release APK without Gradle.
# Needs: JDK 17, Android SDK platform 34, build-tools 34.0.0.
set -euo pipefail

SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/tmp/tools/sdk}}"
BT="$SDK/build-tools/34.0.0"
JAR="$SDK/platforms/android-34/android.jar"
OUT="build"
APP="app/src/main"

[ -x "$BT/aapt2" ] || { echo "aapt2 not found in $BT"; exit 1; }
[ -f "$JAR" ] || { echo "android.jar not found at $JAR"; exit 1; }

rm -rf "$OUT"
mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex"

echo "== resources =="
"$BT/aapt2" compile --dir "$APP/res" -o "$OUT/res.zip"
"$BT/aapt2" link -o "$OUT/base.apk" -I "$JAR" \
    --manifest "$APP/AndroidManifest.xml" "$OUT/res.zip" \
    --java "$OUT/gen" --auto-add-overlay \
    --min-sdk-version 34 --target-sdk-version 34 \
    --version-code 1 --version-name 1.0.0

echo "== javac =="
javac -source 8 -target 8 -Xlint:-options -nowarn \
    -bootclasspath "$JAR" -classpath "$JAR" -d "$OUT/classes" \
    $(find "$APP/java" "$OUT/gen" -name '*.java')

echo "== dex =="
"$BT/d8" --lib "$JAR" --min-api 34 --release --output "$OUT/dex" \
    $(find "$OUT/classes" -name '*.class')

cp "$OUT/base.apk" "$OUT/unsigned.apk"
(cd "$OUT" && zip -q -j unsigned.apk dex/classes.dex)

echo "== sign =="
KS="keys/hyperios.jks"
if [ ! -f "$KS" ]; then
    mkdir -p keys
    keytool -genkeypair -v -keystore "$KS" -alias hyperios \
        -keyalg RSA -keysize 2048 -validity 10000 \
        -storepass hyperios -keypass hyperios \
        -dname "CN=HyperIOS Launcher, OU=Apps, O=HyperIOS, L=Jakarta, C=ID" >/dev/null
fi

"$BT/zipalign" -f -p 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"
"$BT/apksigner" sign --ks "$KS" --ks-pass pass:hyperios --key-pass pass:hyperios \
    --v1-signing-enabled true --v2-signing-enabled true \
    --out "$OUT/HyperIOS-1.0.0.apk" "$OUT/aligned.apk"
"$BT/apksigner" verify "--min-sdk-version=34" "$OUT/HyperIOS-1.0.0.apk"
"$BT/aapt2" dump badging "$OUT/HyperIOS-1.0.0.apk" > "$OUT/badging.txt"
head -4 "$OUT/badging.txt"
ls -lh "$OUT/HyperIOS-1.0.0.apk"
echo "APK ready: $OUT/HyperIOS-1.0.0.apk"
