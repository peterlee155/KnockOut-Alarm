#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
if ! command -v java >/dev/null 2>&1; then
  echo "Install JDK 17 and set JAVA_HOME." >&2; exit 1
fi
java -version
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [[ -z "$sdk" ]] || [[ ! -d "$sdk" ]]; then
  echo "Install Android SDK command-line tools or Android Studio; set ANDROID_HOME." >&2; exit 1
fi
export ANDROID_HOME="$sdk"
manager="$(command -v sdkmanager || true)"
if [[ -z "$manager" && -x "$sdk/cmdline-tools/latest/bin/sdkmanager" ]]; then
  manager="$sdk/cmdline-tools/latest/bin/sdkmanager"
fi
if [[ ! -f "$sdk/platforms/android-36.1/android.jar" || ! -d "$sdk/build-tools/36.0.0" ]]; then
  if [[ -z "$manager" ]]; then
    echo "Use Android Studio SDK Manager to install Android 36.1 and build-tools 36.0.0." >&2; exit 1
  fi
  echo "Installing required SDK packages. Review Android SDK licenses if prompted."
  "$manager" --sdk_root="$sdk" "platforms;android-36.1" "build-tools;36.0.0" "platform-tools"
fi
chmod +x gradlew
./gradlew --version
echo "Environment check finished. Run: ./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug"
