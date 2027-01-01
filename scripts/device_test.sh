#!/usr/bin/env bash
# Installs the app on the running emulator, produces a real video, and saves it with a screenshot.
set -euo pipefail
mkdir -p device-out
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w studio.marceline.app.test/androidx.test.runner.AndroidJUnitRunner | tee device-out/instrumentation.txt
adb logcat -d -s MarcelineTest || true
adb shell am start -W -n studio.marceline.app/.MainActivity
sleep 5
adb exec-out screencap -p > device-out/home.png
adb logcat -d > device-out/logcat.txt
grep -q "^OK (" device-out/instrumentation.txt
adb exec-out run-as studio.marceline.app cat files/device_test.mp4 > device-out/device_test.mp4
