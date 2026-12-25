#!/usr/bin/env bash
set -euo pipefail

apk_dir=$1
shift
aapt=$(ls "${ANDROID_HOME:-$ANDROID_SDK_ROOT}"/build-tools/*/aapt2 | tail -n 1)

for label in "$@"; do
  # A test build has a package name of its own.
  package=$("$aapt" dump packagename "$apk_dir/$label.apk")
  adb install -r "$apk_dir/$label.apk"
  adb shell am force-stop "$package"
  adb logcat -c
  adb shell am start -W -n "$package/hu.crusoe.standalone.GameActivity"
  sleep 12
  adb logcat -d -b crash > "$apk_dir/$label-crash.log"
  adb shell dumpsys activity activities > "$apk_dir/$label-activity.log"
  tail -n 30 "$apk_dir/$label-crash.log"
  if grep -Fq "Process: $package," "$apk_dir/$label-crash.log"; then
    crash=$(tail -n 30 "$apk_dir/$label-crash.log")
    crash=${crash//%/%25}
    crash=${crash//$'\r'/%0D}
    crash=${crash//$'\n'/%0A}
    printf '::error title=%s startup crash::%s\n' "$label" "$crash"
    exit 1
  fi
  adb shell pidof "$package"
  grep -E 'mResumedActivity|topResumedActivity' "$apk_dir/$label-activity.log" | grep -F "$package"
done
