#!/usr/bin/env bash
# Installs the Android SDK packages this project needs (Linux), e.g. in a fresh cloud container.
# Idempotent: already installed parts are skipped. Requires curl, unzip and a JDK 17+.
#
# Usage: scripts/setup-android-sdk.sh            (installs to $ANDROID_HOME, default ~/android-sdk)
# Afterwards: export ANDROID_HOME=<printed path>  (local.properties is written as well)
set -euo pipefail

ANDROID_HOME="${ANDROID_HOME:-$HOME/android-sdk}"
# Keep in sync with compileSdk and the build tools used by the Android Gradle plugin.
PACKAGES=("platforms;android-35" "build-tools;35.0.0")
CMDLINE_TOOLS_URL="https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip"
SDKMANAGER="$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager"
PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

if [ ! -x "$SDKMANAGER" ]; then
    echo "Installing Android command-line tools to $ANDROID_HOME"
    download_dir="$(mktemp -d)"
    trap 'rm -rf "$download_dir"' EXIT
    curl -fsSL -o "$download_dir/cmdline-tools.zip" "$CMDLINE_TOOLS_URL"
    unzip -q "$download_dir/cmdline-tools.zip" -d "$download_dir"
    mkdir -p "$ANDROID_HOME/cmdline-tools"
    rm -rf "$ANDROID_HOME/cmdline-tools/latest"
    mv "$download_dir/cmdline-tools" "$ANDROID_HOME/cmdline-tools/latest"
fi

# sdkmanager asks for each license; `yes` ends with SIGPIPE once all are accepted.
yes | "$SDKMANAGER" --sdk_root="$ANDROID_HOME" --licenses > /dev/null || true
"$SDKMANAGER" --sdk_root="$ANDROID_HOME" "${PACKAGES[@]}" > /dev/null

# Gradle finds the SDK through local.properties even without ANDROID_HOME (file is git-ignored).
if [ ! -f "$PROJECT_DIR/local.properties" ]; then
    echo "sdk.dir=$ANDROID_HOME" > "$PROJECT_DIR/local.properties"
fi

echo "Android SDK ready: $ANDROID_HOME (${PACKAGES[*]})"
