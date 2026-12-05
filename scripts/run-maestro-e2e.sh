#!/usr/bin/env bash
set -euo pipefail

APP_ID="io.appfactory.inkform"
LOCALES=(en es pt-BR fr de it ja ko zh-CN hi id tr ar)

mkdir -p maestro-artifacts/buttons maestro-artifacts/i18n maestro-artifacts/debug \
  maestro-artifacts/raw_sessions maestro-artifacts/raw_i18n

echo "Installing Maestro CLI..."
curl -Ls "https://get.maestro.mobile.dev" | bash
export PATH="$HOME/.maestro/bin:$PATH"
maestro --version

adb wait-for-device

# Suppress background ANR popups and let Pixel Launcher settle before UI tests
adb shell settings put secure anr_show_background 0 || true
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS || true
sleep 5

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
    --test-output-dir maestro-artifacts/raw_sessions \
    --debug-output maestro-artifacts/debug || MAESTRO_EXIT=$?
else
  echo "No .maestro/*.yaml flows found; launching app for smoke check."
  adb shell monkey -p "$APP_ID" -c android.intent.category.LAUNCHER 1
  sleep 4
fi

# Collect all button E2E screenshots saved by Maestro into maestro-artifacts/buttons/
for search_dir in maestro-artifacts/raw_sessions "$HOME/.maestro/tests"; do
  if [ -d "$search_dir" ]; then
    while IFS= read -r png; do
      cp -f "$png" "maestro-artifacts/buttons/$(basename "$png")" || true
    done < <(find "$search_dir" -type f -name "[0-9][0-9]_*.png" 2>/dev/null || true)
  fi
done

adb exec-out screencap -p > maestro-artifacts/final-screen.png || true
adb shell pkill -2 screenrecord || true
wait "$REC_PID" || true
sleep 2
adb pull /sdcard/maestro-run.mp4 maestro-artifacts/maestro-run.mp4 || true
adb logcat -d > maestro-artifacts/logcat.txt || true

echo "Starting 13-language real emulator screenshot sweep..."
adb shell pm clear "$APP_ID" || true
for LOCALE in "${LOCALES[@]}"; do
  echo "=== Capturing locale: $LOCALE ==="
  adb logcat -c || true
  adb shell cmd locale set-app-locales "$APP_ID" --locales "$LOCALE"
  adb shell am force-stop "$APP_ID"
  sleep 1
  OUT_DIR="maestro-artifacts/raw_i18n/${LOCALE}"
  mkdir -p "$OUT_DIR"
  LOCALE_OK=0
  for attempt in 1 2; do
    if maestro test scripts/maestro/capture_locale.yaml \
        --test-output-dir "$OUT_DIR" \
        --debug-output "maestro-artifacts/debug/i18n-${LOCALE}"; then
      LOCALE_OK=1
      break
    fi
    echo "Attempt $attempt failed for locale $LOCALE, retrying..."
    adb shell am force-stop "$APP_ID" || true
    adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS >/dev/null 2>&1 || true
    sleep 3
  done
  if [ "$LOCALE_OK" -ne 1 ]; then
    echo "::error::Locale capture failed for $LOCALE"
    MAESTRO_EXIT=1
  fi
  HOME_PNG=$(find "$OUT_DIR" -type f -name "i18n_01_home.png" | head -n 1 || true)
  SETTINGS_PNG=$(find "$OUT_DIR" -type f -name "i18n_02_settings.png" | head -n 1 || true)
  if [ -n "$HOME_PNG" ]; then
    cp -f "$HOME_PNG" "maestro-artifacts/i18n/${LOCALE}_01_home.png"
  else
    echo "::error::Missing i18n_01_home.png for locale $LOCALE"
    MAESTRO_EXIT=1
  fi
  if [ -n "$SETTINGS_PNG" ]; then
    cp -f "$SETTINGS_PNG" "maestro-artifacts/i18n/${LOCALE}_02_settings.png"
  else
    echo "::error::Missing i18n_02_settings.png for locale $LOCALE"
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

# Clean temporary raw Maestro session folders after collecting PNGs
rm -rf maestro-artifacts/raw_sessions maestro-artifacts/raw_i18n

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

echo "Buttons screenshots: $(find maestro-artifacts/buttons -name '*.png' | wc -l)"
echo "i18n screenshots: $(find maestro-artifacts/i18n -name '*.png' | wc -l)"

exit "$MAESTRO_EXIT"
