#!/usr/bin/env bash
# Run the project's real Kotlin/JUnit suite through the Gradle wrapper.
# This avoids depending on private Gradle installation paths or manually assembling
# compiler/JUnit classpaths. Android SDK and network access for Gradle dependencies
# are required on a fresh machine.
set -euo pipefail
cd "$(dirname "$0")/.."

if [[ ! -x ./gradlew ]]; then
  echo "Gradle wrapper is not executable. Run: chmod +x gradlew" >&2
  exit 2
fi

if [[ -z "${ANDROID_HOME:-}${ANDROID_SDK_ROOT:-}" ]]; then
  echo "Android SDK not detected. Set ANDROID_HOME or ANDROID_SDK_ROOT before running Kotlin tests." >&2
  exit 2
fi

exec ./gradlew --no-daemon :app:testDebugUnitTest
