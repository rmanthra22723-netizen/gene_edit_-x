#!/usr/bin/env bash
set -uo pipefail

mkdir -p reports
APP_LOG="${RUNNER_TEMP:-/tmp}/helix-appium.log"
: > "$APP_LOG"

appium --address 127.0.0.1 --port 4723 >"$APP_LOG" 2>&1 &
APPIUM_PID=$!

cleanup() {
  cp "$APP_LOG" reports/appium-server.log 2>/dev/null || true
  kill "$APPIUM_PID" 2>/dev/null || true
  wait "$APPIUM_PID" 2>/dev/null || true
}
trap cleanup EXIT

ready=false
for attempt in $(seq 1 90); do
  if curl --fail --silent --show-error http://127.0.0.1:4723/status >/dev/null 2>&1; then
    ready=true
    break
  fi
  if ! kill -0 "$APPIUM_PID" 2>/dev/null; then
    echo "Appium server exited before becoming ready. Server log follows:" >&2
    cat "$APP_LOG" >&2
    exit 1
  fi
  sleep 2
done

if [[ "$ready" != true ]]; then
  echo "Appium did not become ready within 180 seconds. Server log follows:" >&2
  cat "$APP_LOG" >&2
  exit 1
fi

printf 'Appium server is ready; emulator target: %s\n' "${ANDROID_SERIAL:-not-set}"
adb devices -l
APPIUM_SERVER_URL=http://127.0.0.1:4723 pytest -vv --tb=short tests/appium --junitxml=reports/appium-junit.xml
TEST_STATUS=$?
exit "$TEST_STATUS"
