#!/bin/sh
# Creta build: host tests (upstream's, Java 8 bytecode), the APK (aapt2/d8/smali, signed v1
# with HMGAPI_KEY) and the NEMESIS package out/engine.sound.creta-<v>.zip.
# Upstream's Makefile is kept as it was (it targets Java 7 and NEMESIS's keystore).
set -e
cd "$(dirname "$0")"
SDK=${ANDROID_HOME:-$HOME/Android/Sdk}
BT=$(ls -d "$SDK"/build-tools/* | tail -1)
ANDROID_JAR=$(ls "$SDK"/platforms/android-*/android.jar | tail -1)
SMALI=${SMALI:-$(dirname "$0")/../private-rebuild/toolchain/jars/smali-2.5.2.jar}
KEY=${HMGAPI_KEY:?set HMGAPI_KEY (a .p12 with a .pass beside it)}
V=$(sed -n 's/^package-version=//p' pkg/NEMESIS.data)
# NEMESIS refuses a package whose short-desc is over 64 or detailed-desc over 256 characters
# (its make_nemesis_package.py limits; 1.0.1's 310-character description failed to install)
for k in short-desc:64 detailed-desc:256; do
    n=$(sed -n "s/^${k%%:*}=//p" pkg/NEMESIS.data | sed 's/^"//; s/"$//' | tr -d '\n' | wc -m)
    [ "$n" -le "${k##*:}" ] || { echo "pkg/NEMESIS.data: ${k%%:*} is $n characters (max ${k##*:})"; exit 1; }
done
O=out; W=$O/build
rm -rf "$O" && mkdir -p "$W/classes" "$W/host" "$O/pkg"
# host tests
javac --release 8 -Xlint:-options -nowarn -d "$W/host" $(find src/com/nemesis/enginesound/model src/com/nemesis/enginesound/synth host -name '*.java' | sort)
for t in model.GearboxHostTest synth.SampleVoiceHostTest synth.ThrottleVoiceHostTest synth.OutputStageHostTest; do
    java -cp "$W/host" com.nemesis.enginesound.$t
done
java -cp "$W/host" com.nemesis.enginesound.model.GearboxTrace > "$W/trace-java.txt"
python3 -I demo/EngineSoundDemo.py --trace > "$W/trace-py.txt"
python3 -I tools/trace_compare.py "$W/trace-java.txt" "$W/trace-py.txt"
# APK
"$BT/aapt2" compile --dir res -o "$W/res.zip"
"$BT/aapt2" link -I "$ANDROID_JAR" --manifest AndroidManifest.xml --min-sdk-version 19 --target-sdk-version 19 \
    --custom-package com.nemesis.enginesound --java "$W/gen" -o "$W/base.apk" "$W/res.zip"
javac --release 8 -Xlint:-options -nowarn -cp "$ANDROID_JAR" -d "$W/classes" $(find "$W/gen" -name '*.java') $(find src -name '*.java')
java -jar "$SMALI" assemble --api 19 -o "$W/hook.dex" smali
"$BT/d8" --release --min-api 19 --lib "$ANDROID_JAR" --output "$W" "$W/hook.dex" $(find "$W/classes" -name '*.class' | sort)
cp "$W/base.apk" "$W/unsigned.apk"
(cd "$W" && zip -q -X unsigned.apk classes.dex)
zip -q -X "$W/unsigned.apk" assets/*.pcm
"$BT/zipalign" -f 4 "$W/unsigned.apk" "$W/aligned.apk"
"$BT/apksigner" sign --ks "$KEY" --ks-pass "file:${KEY%.p12}.pass" --min-sdk-version 9 \
    --v2-signing-enabled false --v3-signing-enabled false --out "$O/EngineSound.apk" "$W/aligned.apk" 2>/dev/null
# NEMESIS package
mkdir -p "$O/pkg/app" "$O/pkg/scripts"
cp pkg/NEMESIS.data "$O/pkg/"
cp pkg/scripts/post.sh pkg/scripts/preun.sh "$O/pkg/scripts/"
cp "$O/EngineSound.apk" "$O/pkg/app/"
(cd "$O/pkg" && zip -q -X -r "../engine.sound.creta-$V.zip" NEMESIS.data app scripts)
ls -la "$O/EngineSound.apk" "$O/engine.sound.creta-$V.zip"
