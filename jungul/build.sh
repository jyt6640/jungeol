#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
python3 assemble.py
t=../toolchain
b="${ANDROID_HOME:?Android SDK required}/build-tools/35.0.0"
jar="$ANDROID_HOME/platforms/android-35/android.jar"
mkdir -p build/{classes,dex,add/lib/arm64-v8a} dist
"$b/aapt2" compile --dir res -o build/res.zip
"$b/aapt2" link -I "$jar" --manifest AndroidManifest.xml --min-sdk-version 30 --target-sdk-version 35 -A assets -o build/base.apk build/res.zip
java -jar $t/ecj.jar -source 1.8 -target 1.8 -proc:none -bootclasspath "$jar:$b/core-lambda-stubs.jar" -classpath $t/ort/classes.jar -d build/classes $(find src -name '*.java')
"$b/d8" --lib "$jar" --min-api 30 --output build/dex $(find build/classes -name '*.class') $t/ort/classes.jar
cp build/dex/*.dex build/add/
cp $t/ort/jni/arm64-v8a/*.so build/add/lib/arm64-v8a/
(cd build/add && zip -q -r ../base.apk .)
"$b/zipalign"  -f -P 16 4 build/base.apk build/aligned.apk
version=$(python3 -c 'from xml.etree.ElementTree import parse;print(parse("AndroidManifest.xml").getroot().get("{http://schemas.android.com/apk/res/android}versionName"))')
apk="dist/Jungeol-$version.apk"
"$b/apksigner" sign --ks ../secure/key.jks --ks-key-alias scene --ks-pass file:../secure/pass --v4-signing-enabled false --out "$apk" build/aligned.apk
"$b/apksigner" verify --verbose --print-certs "$apk"
"$b/zipalign"  -c -P 16 4 "$apk"
"$b/aapt" dump badging "$apk" | grep -E "^([a-z]+([a-zA-Z-]+)?|application-label):"
ls -lh "$apk"
