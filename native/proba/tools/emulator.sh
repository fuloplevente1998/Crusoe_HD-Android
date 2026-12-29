#!/bin/bash
# Starts a new game with the native engine on an emulator: tools/emulator.sh <qa.apk> <out dir> [part]
#   opening  pictures of the first seconds and of the island
#   trial    the graphics trial
#   rooms    the hut, the tent and a cave, for which the engine loads materials later on
#   bits32   only that the engine draws behind the title on a 32-bit system: the old WebView of that emulator
#            loses its page there, with any version of the game, so no game starts
# Without a part all of them, one after the other.
set -e
apk=$1; out=$2; part=${3:-all}; mkdir -p "$out"; app=hu.crusoe.standalone.fresh.qatest; tools=$(dirname "$0")
does() { [ "$part" = all ] || [ "$part" = "$1" ]; }
wide=824; high=1830; dots=320
# SIZE="412 915 160" is quicker, but there the emulator's own OpenGL renderer falls (SIGSEGV in a RenderThread).
[ -n "$SIZE" ] && read -r wide high dots <<< "$SIZE"
adb shell wm size ${wide}x$high; adb shell wm density $dots
# The system's own hint would cover the picture.
adb shell settings put secure immersive_mode_confirmations confirmed
adb install -r "$apk"
put() { adb shell "run-as $app sh -c 'mkdir -p shared_prefs && cat > shared_prefs/$1.xml'"; }
kept() { adb shell "run-as $app cat shared_prefs/$1.xml" 2> /dev/null || true; }
picture() { adb exec-out screencap -p > "$out/$1.png"; }
# Touches what bears this text, looking further down the list when it is not in sight.
touch_text() {
    for try in 1 2 3 4 5 6 7 8; do
        up
        adb shell rm -f /sdcard/view.xml; adb shell uiautomator dump /sdcard/view.xml > /dev/null 2>&1 || true
        if at=$(adb shell cat /sdcard/view.xml | python3 "$tools/find.py" "$1"); then adb shell input tap $at; sleep 3; return 0; fi
        [ $try -gt 2 ] && adb shell input swipe $((wide / 2)) $((high * 3 / 4)) $((wide / 2)) $((high * 7 / 16)) 400
        sleep 2
    done
    echo "not found: $1"; picture "missing"; return 1
}
# The test page of the settings.
tests() { adb shell input keyevent KEYCODE_BACK; sleep 4; touch_text Test && touch_text "$1"; }
# The engine it was started with has drawn its first pictures.
step=0; [ "$part" = bits32 ] && step='[01]'
# On a 32-bit system the flag of the start stays up as long as the engine is watched, that is, all the time.
started() { [ "$part" = bits32 ] || grep -q '"starting" value="false"' "$out/native.xml"; }
drawn() { started && grep -q "\"step\" value=\"$step\"" "$out/native.xml"; }
echo '<map><string name="graphicsQuality">ultra</string></map>' | put game-settings
echo '<map><boolean name="on" value="true" /></map>' | put crusoe-native
adb logcat -c
# Written as it comes: when the emulator itself ends, nothing can be asked from it any more.
adb logcat > "$out/live.txt" 2> /dev/null &
fell() {
    adb get-state > /dev/null 2>&1 && return
    echo "the emulator itself has ended"; free -m
    sudo dmesg 2> /dev/null | tail -n 25 | cut -c1-220
    # What it wrote down itself: which of its own parts fell.
    find /tmp/android-* "$HOME"/.android -name '*.dmp' -size -40M -exec cp {} "$out/" \; 2> /dev/null || true
    ls -l "$out"/*.dmp 2> /dev/null || true
    tail -n 60 "$out/live.txt" | cut -c1-240
}
trap fell EXIT
# Asking an emulator that has ended would only wait until the job is stopped.
up() { adb get-state > /dev/null 2>&1 || exit 1; }
adb shell am start -W -n "$app/hu.crusoe.standalone.GameActivity"
sleep 60
up
picture title
if [ "$part" = bits32 ]; then
    kept crusoe-native > "$out/native.xml"; cat "$out/native.xml"
    adb logcat -d > "$out/log.txt"; adb logcat -d -b crash > "$out/crash.txt"
    drawn && grep -q "FEngine (32 bits) created" "$out/log.txt" && adb shell pidof "$app" > /dev/null
    exit
fi
adb shell input tap $((wide / 2)) $((high * 1405 / 1830))
bad=0
if does opening; then
    # The first seconds one after the other: the overhead view has to stay until the 3D picture is there.
    mkdir -p "$out/opening"
    for i in $(seq -w 1 36); do adb exec-out screencap > "$out/opening/$i.raw"; sleep .4; done
    python3 "$tools/opening.py" "$out/opening" > "$out/opening/light.txt" || bad=1; cat "$out/opening/light.txt"
    rm -f "$out"/opening/*.raw
    for i in 1 2 3; do sleep 10; picture game$i; done
fi
for i in $(seq 1 30); do up; kept crusoe-native > "$out/native.xml"; drawn && break; sleep 4; done
cat "$out/native.xml"
alive() { up; adb shell pidof "$app" > /dev/null || { echo "it has ended: $1"; bad=1; return 1; }; }
# From here on what goes wrong is told at the end.
set +e
if does trial; then
    if tests "Test: Graphics trial"; then
        for i in $(seq 1 200); do
            sleep 4; [ $i = 5 ] && picture trial
            alive "trial" || break
            kept crusoe-perf > "$out/trial.xml"
            grep -q "képponton" "$out/trial.xml" && break
        done
        picture result; cat "$out/trial.xml"
        grep -q "képponton" "$out/trial.xml" || { echo "no result of the trial"; bad=1; }
        # The back key leaves the result open.
        touch_text Close || bad=1
        sleep 5; picture after
    else bad=1; fi
fi
if does rooms; then
    for home in Hut Tent Cave; do
        if tests "Test: $home"; then sleep 25; picture $home; alive $home || break; else bad=1; fi
    done
fi
up
adb logcat -d > "$out/log.txt"; adb logcat -d -b crash > "$out/crash.txt"
tail -n 40 "$out/crash.txt"
alive "end" || true
# On a slow machine the first pictures may have come later than the look above.
kept crusoe-native > "$out/native.xml"
drawn && [ $bad = 0 ]
