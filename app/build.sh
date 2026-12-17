#!/bin/bash
# kaytto: build.sh <build-tools-dir> <android.jar>
set -e
BT=$1; AJ=$2
cd /home/claude/app
rm -rf build; mkdir -p build/classes build/dex
$BT/aapt2 compile --dir res -o build/res.zip
$BT/aapt2 link -I $AJ --manifest AndroidManifest.xml -o build/base.apk build/res.zip --java build/gen --min-sdk-version 23 --target-sdk-version 23 --version-code 6 --version-name 2.0.2 -A assets
javac -nowarn --release 8 -encoding UTF-8 -cp $AJ -d build/classes $(find src build/gen -name '*.java') 2>&1 | grep -v "^warning\|^Note" || true
ls build/classes/fi/zukovits/kuvakehys/*.class >/dev/null
python3 strip_mp.py $(find build/classes -name "*.class")
java -cp $BT/lib/d8.jar com.android.tools.r8.D8 --release --min-api 23 --lib $AJ --output build/dex $(find build/classes -name '*.class')
cp build/base.apk build/unsigned.apk
(cd build/dex && zip -q ../unsigned.apk classes.dex)
$BT/zipalign -f -p 4 build/unsigned.apk build/aligned.apk
[ -f kuvakehys.keystore ] || keytool -genkeypair -keystore kuvakehys.keystore -alias k -keyalg RSA -keysize 2048 -validity 20000 -storepass kuvakehys -keypass kuvakehys -dname "CN=Kuvakehys" >/dev/null 2>&1
java -jar $BT/lib/apksigner.jar sign --ks kuvakehys.keystore --ks-pass pass:kuvakehys --key-pass pass:kuvakehys --out build/Kuvakehys.apk build/aligned.apk
java -jar $BT/lib/apksigner.jar verify -v build/Kuvakehys.apk | head -4
ls -la build/Kuvakehys.apk
