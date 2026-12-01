#!/usr/bin/env bash
# Run the checks available on this machine. Use --strict to fail if optional
# Android/browser prerequisites are missing instead of reporting them as skipped.
set -euo pipefail
cd "$(dirname "$0")/.."
strict=0
if [[ "${1:-}" == "--strict" ]]; then strict=1; fi
skipped=0

echo "== JavaScript syntax"
for f in app/src/main/assets/www/js/*.js; do node --check "$f"; done
echo "PASS: JavaScript syntax"

echo "== JavaScript unit tests"
node --test web-tests/unit/*.test.js

if [[ -n "${ANDROID_HOME:-}${ANDROID_SDK_ROOT:-}" ]]; then
  echo "== Kotlin/JUnit + Android unit tests"
  ./tools/run_kotlin_tests.sh
else
  echo "SKIP: Kotlin/JUnit (set ANDROID_HOME or ANDROID_SDK_ROOT)"
  skipped=$((skipped + 1))
fi

if [[ "${RUN_BROWSER_TESTS:-0}" == "1" ]]; then
  if python3 -c 'import playwright' >/dev/null 2>&1; then
    chromium="${CHROMIUM_PATH:-}"
    if [[ -z "$chromium" ]]; then
      for candidate in /usr/bin/chromium /usr/bin/chromium-browser /usr/bin/google-chrome; do
        if [[ -x "$candidate" ]]; then chromium="$candidate"; break; fi
      done
    fi
    if [[ -n "$chromium" && -x "$chromium" ]]; then
      echo "== Browser integration and Shorts Zero regression"
      CHROMIUM_PATH="$chromium" python3 web-tests/browser/run.py
    else
      echo "ERROR: RUN_BROWSER_TESTS=1 but Chromium was not found" >&2
      exit 2
    fi
  else
    echo "ERROR: RUN_BROWSER_TESTS=1 but Python Playwright is not installed" >&2
    exit 2
  fi
else
  echo "SKIP: browser tests (opt in with RUN_BROWSER_TESTS=1 after installing Playwright + Chromium)"
  skipped=$((skipped + 1))
fi

if (( skipped > 0 )); then
  echo "INCOMPLETE: $skipped test group(s) skipped."
  if (( strict )); then exit 2; fi
else
  echo "PASS: all configured test groups completed"
fi
