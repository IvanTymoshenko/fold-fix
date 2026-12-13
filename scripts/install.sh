#!/usr/bin/env bash
# Build and install over adb. Usage: scripts/install.sh [--debug]
#   (none)   GitHub release build (the owner's real app: don't use for tests)
#   --debug  debug build (…foldfix.debug, "Fold Fix Debug")
set -euo pipefail
cd "$(dirname "$0")/.."
export JAVA_HOME="${JAVA_HOME:-$HOME/.local/share/devtools/jdk}"
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Android/Sdk}"
TYPE=release
for a in "$@"; do case "$a" in --debug) TYPE=debug ;; esac; done
./gradlew "assemble${TYPE^}" --console=plain -q; APK=app/build/outputs/apk/$TYPE/app-$TYPE.apk
# ColorOS blocks `adb install` on a "Continue installation" prompt: tap it (then "Close").
tap_text() {
  local b
  b=$(adb shell "uiautomator dump /sdcard/u.xml >/dev/null 2>&1 && cat /sdcard/u.xml" 2>/dev/null |
    grep -o "text=\"$1\"[^>]*bounds=\"\[[0-9]*,[0-9]*\]\[[0-9]*,[0-9]*\]\"" | grep -o '[0-9]\+' | tail -4 | tr '\n' ' ')
  [ -n "$b" ] || return 1
  set -- $b
  adb shell input tap $((($1 + $3) / 2)) $((($2 + $4) / 2))
}
adb install -r "$APK" &
INSTALL=$!
for _ in $(seq 1 60); do
  kill -0 $INSTALL 2>/dev/null || break
  tap_text "Continue installation" && echo "Tapped \"Continue installation\" on the phone"
  sleep 1
done
wait $INSTALL
sleep 1
tap_text "Close" && echo "Tapped \"Close\" on the phone" || true
echo "Installed $APK. Logs: adb logcat -s FoldFix"
