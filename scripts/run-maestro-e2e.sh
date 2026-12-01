#!/usr/bin/env bash
set -euo pipefail

mkdir -p maestro-artifacts

echo "Installing Maestro CLI..."
curl -Ls "https://get.maestro.mobile.dev" | bash
export PATH="$HOME/.maestro/bin:$PATH"
maestro --version

adb wait-for-device

APK=$(find app/build/outputs/apk/foss/debug -name "*.apk" | head -n 1)
if [ -z "$APK" ]; then
  echo "::error::No fossDebug APK found under app/build/outputs/apk/foss/debug"
  exit 1
fi

echo "Installing $APK..."
adb install -r "$APK"
adb logcat -c || true

# Start background screen recording (max 180s) for PR visual review
adb shell screenrecord --time-limit 180 /sdcard/maestro-run.mp4 &
REC_PID=$!

MAESTRO_EXIT=0
if [ -d ".maestro" ] && [ -n "$(find .maestro -maxdepth 1 \( -name '*.yaml' -o -name '*.yml' \))" ]; then
  maestro test .maestro/ \
    --format junit \
    --output maestro-artifacts/maestro-report.xml \
    --debug-output maestro-artifacts/debug || MAESTRO_EXIT=$?
else
  echo "No .maestro/*.yaml flows found; launching app for smoke check."
  adb shell monkey -p io.appfactory.inkform -c android.intent.category.LAUNCHER 1
  sleep 4
fi

adb exec-out screencap -p > maestro-artifacts/final-screen.png || true
adb shell pkill -2 screenrecord || true
wait "$REC_PID" || true
sleep 2
adb pull /sdcard/maestro-run.mp4 maestro-artifacts/maestro-run.mp4 || true
adb logcat -d > maestro-artifacts/logcat.txt || true

if [ -f maestro-artifacts/logcat.txt ]; then
  CRASH_MATCHES=$(grep -A 3 "FATAL EXCEPTION" maestro-artifacts/logcat.txt | grep "io.appfactory.inkform" || true)
  ANR_MATCHES=$(grep "ANR in io.appfactory.inkform" maestro-artifacts/logcat.txt || true)
  if [ -n "$CRASH_MATCHES" ] || [ -n "$ANR_MATCHES" ]; then
    echo "::error::Detected crash or ANR for io.appfactory.inkform in logcat:"
    echo "$CRASH_MATCHES"
    echo "$ANR_MATCHES"
    MAESTRO_EXIT=1
  fi
fi

exit "$MAESTRO_EXIT"
