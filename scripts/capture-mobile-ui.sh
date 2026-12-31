#!/usr/bin/env bash
set -euo pipefail
trap 'adb shell wm size reset; adb shell wm density reset' EXIT
adb shell wm size 720x1612
adb shell wm density 320
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell input keyevent 224
adb shell wm dismiss-keyguard
adb shell am start -W -n com.iris.assistant/.MainActivity > /tmp/iris-launch.txt && cat /tmp/iris-launch.txt && grep -q 'Status: ok' /tmp/iris-launch.txt
sleep 2
adb shell uiautomator dump /sdcard/iris-preview.xml && adb pull /sdcard/iris-preview.xml /tmp/iris-preview.xml && grep -q 'text="Your everyday companion"' /tmp/iris-preview.xml && grep -q 'package="com.iris.assistant"' /tmp/iris-preview.xml
adb exec-out screencap -p > app/build/ui-previews/home.png
tap_label() {
  adb shell uiautomator dump /sdcard/iris-preview.xml > /dev/null
  adb pull /sdcard/iris-preview.xml /tmp/iris-preview.xml > /dev/null
  read -r x y < <(python3 -c 'import re,sys,xml.etree.ElementTree as E; n=next(x for x in E.parse("/tmp/iris-preview.xml").iter("node") if x.get("text")==sys.argv[1] or x.get("content-desc")==sys.argv[1]); a,b,c,d=map(int,re.findall(r"\d+",n.get("bounds"))); print((a+c)//2,(b+d)//2)' "$1")
  adb shell input tap "$x" "$y"
  sleep 1
}
tap_label "Open settings"
adb shell uiautomator dump /sdcard/iris-preview.xml > /dev/null
adb pull /sdcard/iris-preview.xml /tmp/iris-preview.xml > /dev/null
grep -q 'text="Set up Iris"' /tmp/iris-preview.xml
adb exec-out screencap -p > app/build/ui-previews/settings.png
tap_label "Set up Iris"
adb shell uiautomator dump /sdcard/iris-preview.xml > /dev/null
adb pull /sdcard/iris-preview.xml /tmp/iris-preview.xml > /dev/null
grep -q 'text="Make Iris available everywhere"' /tmp/iris-preview.xml
adb exec-out screencap -p > app/build/ui-previews/setup.png

