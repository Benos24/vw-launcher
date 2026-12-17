#!/bin/bash
# Builds and signs VW-Launcher.apk with the Android SDK tools only (no Gradle).
set -e
KS_PASS=${KS_PASS:-$(cat keystore.pass 2>/dev/null)}
[ -n "$KS_PASS" ] || { echo "Mot de passe de la clé manquant (variable KS_PASS ou fichier keystore.pass)"; exit 1; }
SDK=/opt/android; BT=$SDK/build-tools/35.0.0; JAR=$SDK/platforms/android-33/android.jar
rm -rf build && mkdir -p build/gen build/classes build/dex
$BT/aapt2 compile --dir res -o build/res.zip
$BT/aapt2 link -I $JAR -A assets --manifest AndroidManifest.xml --min-sdk-version 26 --target-sdk-version 33 \
  --java build/gen -o build/base.apk build/res.zip
javac -nowarn -source 8 -target 8 -encoding UTF-8 -cp $JAR -d build/classes $(find src build/gen -name '*.java') 2>&1 | grep -v 'bootstrap class path\|^1 warning\|^warning: \[options\]' || true
[ -f build/classes/ma/passat/mib/MainActivity.class ] || { echo COMPILE FAILED; exit 1; }
$BT/d8 --release --min-api 26 --lib $JAR --output build/dex $(find build/classes -name '*.class')
cp build/base.apk build/unsigned.apk
(cd build/dex && zip -q ../unsigned.apk classes.dex)
$BT/zipalign -f -p 4 build/unsigned.apk build/aligned.apk
[ -f release.keystore ] || keytool -genkeypair -keystore release.keystore -alias vw -keyalg RSA -keysize 2048 -validity 10000 \
  -storepass "$KS_PASS" -keypass "$KS_PASS" -dname "CN=VW Launcher" >/dev/null 2>&1
$BT/apksigner sign --ks release.keystore --ks-pass "pass:$KS_PASS" --key-pass "pass:$KS_PASS" --out VW-Launcher.apk build/aligned.apk
$BT/apksigner verify VW-Launcher.apk && echo "BUILD OK $(du -h VW-Launcher.apk | cut -f1)"
