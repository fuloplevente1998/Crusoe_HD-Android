#!/bin/bash
# Starts a new game with the native engine on an emulator, takes pictures, runs the graphics trial and goes into the hut and
# the tent, for which the engine loads materials later on: tools/emulator.sh <qa.apk> <out dir>
set -e
apk=$1; out=$2; mkdir -p "$out"; app=hu.crusoe.standalone.fresh.qatest; tools=$(dirname "$0")
adb shell wm size 824x1830; adb shell wm density 320
# The system's own hint would cover the picture.
adb shell settings put secure immersive_mode_confirmations confirmed
adb install -r "$apk"
put() { adb shell "run-as $app sh -c 'mkdir -p shared_prefs && cat > shared_prefs/$1.xml'"; }
picture() { adb exec-out screencap -p > "$out/$1.png"; }
# Touches what bears this text, looking further down the list when it is not in sight.
touch_text() {
    for try in 1 2 3 4 5 6 7 8; do
        adb shell rm -f /sdcard/view.xml; adb shell uiautomator dump /sdcard/view.xml > /dev/null 2>&1 || true
        if at=$(adb shell cat /sdcard/view.xml | python3 "$tools/find.py" "$1"); then adb shell input tap $at; sleep 3; return 0; fi
        [ $try -gt 2 ] && adb shell input swipe 412 1400 412 800 400
        sleep 2
    done
    echo "not found: $1"; picture "missing"; return 1
}
# The test page of the settings.
tests() { adb shell input keyevent KEYCODE_BACK; sleep 4; touch_text Test && touch_text "$1"; }
echo '<map><string name="graphicsQuality">ultra</string></map>' | put game-settings
echo '<map><boolean name="on" value="true" /></map>' | put crusoe-native
adb logcat -c
adb shell am start -W -n "$app/hu.crusoe.standalone.GameActivity"
sleep 60
picture title
adb shell input tap 412 1405
# The first seconds one after the other: the overhead view has to stay until the 3D picture is there.
mkdir -p "$out/opening"
for i in $(seq -w 1 36); do adb exec-out screencap > "$out/opening/$i.raw"; sleep .4; done
bad=0; python3 "$tools/opening.py" "$out/opening" > "$out/opening/light.txt" || bad=1; cat "$out/opening/light.txt"
for i in 1 2 3; do sleep 10; picture game$i; done
adb shell "run-as $app cat shared_prefs/crusoe-native.xml" | tee "$out/native.xml"
alive() { adb shell pidof "$app" > /dev/null || { echo "it has ended: $1"; bad=1; return 1; }; }
# From here on what goes wrong is told at the end.
set +e
if tests "Test: Graphics trial"; then
    for i in $(seq 1 30); do
        sleep 8; [ $i = 3 ] && picture trial
        alive "trial" || break
        adb shell "run-as $app cat shared_prefs/crusoe-perf.xml" 2> /dev/null > "$out/trial.xml" || true
        grep -q "képponton" "$out/trial.xml" && break
    done
    picture result; cat "$out/trial.xml"
    grep -q "képponton" "$out/trial.xml" || { echo "no result of the trial"; bad=1; }
    # The back key leaves the result open.
    touch_text Close || bad=1
else bad=1; fi
for home in Hut Tent; do
    if tests "Test: $home"; then sleep 25; picture $home; alive $home || break; else bad=1; fi
done
adb logcat -d > "$out/log.txt"; adb logcat -d -b crash > "$out/crash.txt"
tail -n 40 "$out/crash.txt"
alive "end" || true
# Its first pictures are drawn, with the engine it was started with.
grep -q '"starting" value="false"' "$out/native.xml" && grep -q '"step" value="0"' "$out/native.xml" && [ $bad = 0 ]
