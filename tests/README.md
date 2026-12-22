# Helix automated testing

The GitHub Actions workflow runs four **local/isolated** suites and uploads one downloadable artifact per suite. Each suite has at least 300 uniquely named cases:

- **Selenium:** 300 browser registration-validation cases against the local static web app.
- **Appium:** 300 Android emulator checks for invalid Supabase URLs and missing keys. Its inputs prevent any external connection attempt.
- **Backend security:** over 300 Flask test-client cases for auth guards, malformed input handling, cross-account analysis access, exact-origin CORS, and response headers. Tests use a temporary SQLite database and never contact Supabase.
- **k6:** 300 local API checks executed under 10 virtual users against health, reference-data, and unauthenticated protected routes.

Reports are uploaded as `selenium-results`, `appium-results`, `backend-security-results`, and `k6-load-results`. Selenium/Appium/backend reports are JUnit XML; k6 emits `k6-summary.json` and the native k6 summary.

The backend permits browser CORS only for the exact origins in `HELIX_ALLOWED_ORIGINS` (default: `http://localhost:8000,http://127.0.0.1:8000`). Set this variable for any additional trusted web origin. Password-reset development codes are disabled by default; set `HELIX_DEV_MODE=1` only for isolated local development.