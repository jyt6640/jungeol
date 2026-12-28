#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
python3 assemble.py
b="${ANDROID_HOME:?Android SDK required}/build-tools/35.0.0"
mkdir -p build dist
"${GRADLE:-gradle}" --project-cache-dir "$PWD/build/project-cache" -Pandroid.useAndroidX=true assembleRelease
unsigned=build/android/outputs/apk/release
"$b/zipalign" -f -P 16 4 "$unsigned"/*-unsigned.apk build/aligned.apk
version=$(python3 -c 'from xml.etree.ElementTree import parse;print(parse("AndroidManifest.xml").getroot().get("{http://schemas.android.com/apk/res/android}versionName"))')
apk="dist/Jungeol-$version.apk"
"$b/apksigner" sign --ks ../secure/key.jks --ks-key-alias scene --ks-pass file:../secure/pass --v4-signing-enabled false --out "$apk" build/aligned.apk
"$b/apksigner" verify --verbose --print-certs "$apk"
"$b/zipalign"  -c -P 16 4 "$apk"
"$b/aapt" dump badging "$apk" | grep -E "^([a-z]+([a-zA-Z-]+)?|application-label):"
ls -lh "$apk"
