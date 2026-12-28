#!/bin/bash
# Temporary: does the start work on a 32-bit system? probe32.sh <apk> <package> <native: true|false|keep>
apk=$1; app=$2; native=$3; out=probe; mkdir -p $out
adb shell wm size 824x1830; adb shell wm density 320
adb shell settings put secure immersive_mode_confirmations confirmed
adb install -r "$apk"
if [ "$native" != keep ]; then echo "<map><boolean name=\"on\" value=\"$native\" /></map>" | adb shell "run-as $app sh -c 'mkdir -p shared_prefs && cat > shared_prefs/crusoe-native.xml'"; fi
adb logcat -c; adb logcat > $out/log.txt 2>/dev/null &
adb shell dumpsys webviewupdate | grep -m3 -i "current\|version"
adb shell am start -W -n "$app/hu.crusoe.standalone.GameActivity"
sleep 75
adb exec-out screencap -p > $out/1-title.png
echo "--- memory before the tap"; adb shell dumpsys meminfo | grep -iE "crusoe|sandboxed|Free RAM|Used RAM" | head -12
adb shell input tap 412 1358; sleep 45; adb exec-out screencap -p > $out/2-after.png
adb shell input tap 412 1358; sleep 45; adb exec-out screencap -p > $out/3-again.png
echo "--- alive: $(adb shell pidof $app)"
echo "--- crashes"; grep -E "Renderer process|FATAL|SIGSEGV|SIGTRAP|lowmemorykiller|OutOfMemory|Fatal signal|FEngine \(|chromium.*ERROR" $out/log.txt | cut -c1-220 | head -20
kill %1 2>/dev/null; true
