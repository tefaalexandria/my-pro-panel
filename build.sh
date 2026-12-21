#!/bin/bash
# ./build.sh [debug|release]
set -e
cd "$(dirname "$0")"
MODE=${1:-debug}
SDK=$HOME/android-sdk
BT=$SDK/build-tools/34.0.0
PLAT=$SDK/platforms/android-34/android.jar
export PATH=$HOME/jdk/bin:$PATH
VER_NAME=1.9.7
VER_CODE=17

rm -rf out/gen out/classes out/dex out/flat.zip out/base.apk
mkdir -p out/gen out/classes out/dex
$BT/aapt2 compile --dir res -o out/flat.zip
$BT/aapt2 link -o out/base.apk -I "$PLAT" --manifest AndroidManifest.xml \
  --java out/gen --min-sdk-version 26 --target-sdk-version 34 \
  --version-code $VER_CODE --version-name $VER_NAME out/flat.zip
javac -encoding UTF-8 -source 8 -target 8 -nowarn -bootclasspath "$PLAT" -cp "$PLAT" \
  -d out/classes $(find src core out/gen -name "*.java")
$BT/d8 --min-api 26 --lib "$PLAT" --output out/dex $(find out/classes -name "*.class")
cp out/base.apk out/unsigned.apk
rm -f out/classes.dex
cp out/dex/classes.dex out/classes.dex
(cd out && zip -q unsigned.apk classes.dex)
$BT/zipalign -f 4 out/unsigned.apk out/aligned.apk

if [ "$MODE" = "release" ]; then
  if [ ! -f release.keystore ]; then
    python3 - > keystore.properties <<'PY'
import secrets
pw = secrets.token_urlsafe(24)
print("storePassword=%s" % pw)
print("keyPassword=%s" % pw)
print("keyAlias=dashboard")
PY
    chmod 600 keystore.properties
    PW=$(grep '^storePassword=' keystore.properties | cut -d= -f2-)
    keytool -genkeypair -keystore release.keystore -storetype PKCS12 \
      -storepass "$PW" -keypass "$PW" -alias dashboard -keyalg RSA -keysize 4096 \
      -validity 10950 -dname "CN=Ahmed Tawfik, O=Ahmed Tawfik Accounting, C=EG" > /dev/null 2>&1
    echo "created release.keystore (password in keystore.properties, never printed)"
  fi
  PW=$(grep '^storePassword=' keystore.properties | cut -d= -f2-)
  OUT=out/DeviceDashboard-$VER_NAME-release.apk
  rm -f "$OUT"
  $BT/apksigner sign --ks release.keystore --ks-pass "pass:$PW" --key-pass "pass:$PW" \
    --ks-key-alias dashboard --out "$OUT" out/aligned.apk
else
  if [ ! -f debug.keystore ]; then
    keytool -genkeypair -v -keystore debug.keystore -storepass android -keypass android \
      -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
      -dname "CN=Android Debug,O=Android,C=US" > /dev/null 2>&1
  fi
  OUT=out/DeviceDashboard-$VER_NAME-debug.apk
  rm -f "$OUT"
  $BT/apksigner sign --ks debug.keystore --ks-pass pass:android --key-pass pass:android \
    --out "$OUT" out/aligned.apk
fi
$BT/apksigner verify --print-certs "$OUT" | head -3
ls -l "$OUT"
