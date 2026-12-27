#!/bin/bash
# Starts a new game with the native engine on an emulator and takes pictures: tools/emulator.sh <qa.apk> <out dir>
set -e
apk=$1; out=$2; mkdir -p "$out"; app=hu.crusoe.standalone.fresh.qatest
adb shell wm size 824x1830; adb shell wm density 320
# The system's own hint would cover the picture.
adb shell settings put secure immersive_mode_confirmations confirmed
adb install -r "$apk"
put() { adb shell "run-as $app sh -c 'mkdir -p shared_prefs && cat > shared_prefs/$1.xml'"; }
echo '<map><string name="graphicsQuality">ultra</string></map>' | put game-settings
echo '<map><boolean name="on" value="true" /></map>' | put crusoe-native
adb logcat -c
adb shell am start -W -n "$app/hu.crusoe.standalone.GameActivity"
sleep 60
adb exec-out screencap -p > "$out/title.png"
adb shell input tap 412 1405
# The first seconds one after the other: the overhead view has to stay until the 3D picture is there.
mkdir -p "$out/opening"
for i in $(seq -w 1 36); do adb exec-out screencap > "$out/opening/$i.raw"; sleep .4; done
opened=0; python3 "$(dirname "$0")/opening.py" "$out/opening" | tee "$out/opening/light.txt"; opened=${PIPESTATUS[0]}
for i in 1 2 3 4 5 6 7 8; do sleep 15; adb exec-out screencap -p > "$out/game$i.png"; done
adb logcat -d > "$out/log.txt"; adb logcat -d -b crash > "$out/crash.txt"
adb shell "run-as $app cat shared_prefs/crusoe-native.xml" | tee "$out/native.xml"
tail -n 40 "$out/crash.txt"
[ "$opened" = 0 ]
adb shell pidof "$app"
# Its first pictures are drawn, with the engine it was started with.
grep -q '"starting" value="false"' "$out/native.xml" && grep -q '"step" value="0"' "$out/native.xml"
