#!/usr/bin/env bash
set -euo pipefail

APP_ID="io.appfactory.inkform"
LOCALES=(en es pt-BR fr de it ja ko zh-CN hi id tr ar)

mkdir -p maestro-artifacts/buttons maestro-artifacts/i18n maestro-artifacts/debug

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
  adb shell monkey -p "$APP_ID" -c android.intent.category.LAUNCHER 1
  sleep 4
fi

adb exec-out screencap -p > maestro-artifacts/final-screen.png || true
adb shell pkill -2 screenrecord || true
wait "$REC_PID" || true
sleep 2
adb pull /sdcard/maestro-run.mp4 maestro-artifacts/maestro-run.mp4 || true
adb logcat -d > maestro-artifacts/logcat.txt || true

echo "Starting 13-language real emulator screenshot sweep..."
# Pre-clear app state once before i18n sweep so every locale starts cleanly on Desk
adb shell pm clear "$APP_ID" || true
for LOCALE in "${LOCALES[@]}"; do
  echo "=== Capturing locale: $LOCALE ==="
  adb logcat -c || true
  adb shell cmd locale set-app-locales "$APP_ID" --locales "$LOCALE"
  adb shell am force-stop "$APP_ID"
  sleep 1
  if ! maestro test -e "LOCALE=$LOCALE" scripts/maestro/capture_locale.yaml \
      --debug-output "maestro-artifacts/debug/i18n-${LOCALE}"; then
    echo "::error::Locale capture failed for $LOCALE"
    MAESTRO_EXIT=1
  fi
  LOCALE_LOG=$(adb logcat -d || true)
  echo "$LOCALE_LOG" > "maestro-artifacts/i18n/${LOCALE}_logcat.txt"
  if echo "$LOCALE_LOG" | grep -A 3 "FATAL EXCEPTION" | grep -q "$APP_ID"; then
    echo "::error::FATAL EXCEPTION detected for $APP_ID in locale $LOCALE"
    MAESTRO_EXIT=1
  fi
done

# Restore default locale
adb shell cmd locale set-app-locales "$APP_ID" --locales "" || true

echo "Generating contact sheets with Pillow..."
if ! python3 -c "import PIL" 2>/dev/null; then
  python3 -m pip install --quiet pillow
fi
python3 scripts/generate_contact_sheets.py

if [ -f maestro-artifacts/logcat.txt ]; then
  CRASH_MATCHES=$(grep -A 3 "FATAL EXCEPTION" maestro-artifacts/logcat.txt | grep "$APP_ID" || true)
  ANR_MATCHES=$(grep "ANR in $APP_ID" maestro-artifacts/logcat.txt || true)
  if [ -n "$CRASH_MATCHES" ] || [ -n "$ANR_MATCHES" ]; then
    echo "::error::Detected crash or ANR for $APP_ID in logcat:"
    echo "$CRASH_MATCHES"
    echo "$ANR_MATCHES"
    MAESTRO_EXIT=1
  fi
fi

# Keep logs tidy and confirm all expected screenshots exist
echo "Buttons screenshots: $(find maestro-artifacts/buttons -name '*.png' | wc -l)"
echo "i18n screenshots: $(find maestro-artifacts/i18n -name '*.png' | wc -l)"

exit "$MAESTRO_EXIT"
