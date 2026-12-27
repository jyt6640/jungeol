#!/bin/bash
set -e
t=../toolchain
java -jar "$t/ecj.jar" -17 -proc:none -classpath "$t/json.jar" -d tests/classes src/app/jungeol/moment/{SignedRelease,Catalog}.java tests/ReleaseCheck.java
java -cp tests/classes:$t/json.jar app.jungeol.moment.ReleaseCheck "$1"
if test -f build/reassembled.apk; then cmp build/reassembled.apk "$(ls -t dist/Jungeol-*.apk | head -1)"; fi
