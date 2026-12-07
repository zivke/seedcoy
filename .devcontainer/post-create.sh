#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright (C) 2026 zivke
set -euo pipefail

# Named volumes mount root-owned the first time.
sudo chown -R vscode:vscode /home/vscode/.claude /home/vscode/.android /home/vscode/.gradle

# --- Claude Code -------------------------------------------------------------
# Native install, no Node.js: the launcher at ~/.local/bin/claude symlinks into
# ~/.local/share/claude/versions/. Claude Code then checks for updates at startup
# and periodically while running, installing in the background — so this only has
# to establish a current baseline after a rebuild.
#
# The channel passed here becomes the default for those auto-updates:
#   latest — every release as it ships (default)
#   stable — roughly a week behind, skips releases with major regressions
if command -v claude >/dev/null 2>&1; then
  claude update || true
else
  curl -fsSL https://claude.ai/install.sh | bash -s "${CLAUDE_CHANNEL:-latest}"
fi
claude --version || true

# --- Android SDK + Gradle ----------------------------------------------------
echo ">> Android SDK: $ANDROID_HOME"
ls "$ANDROID_HOME/build-tools" "$ANDROID_HOME/platforms" | sed 's/^/     /'
adb version | head -n 1
echo "sdk.dir=$ANDROID_HOME" > "$(dirname "$0")/../local.properties"

# Fetch the Gradle distribution and dependencies once, into the gradle-cache
# volume, so the first `make` isn't a surprise download. Never fails the create.
( cd "$(dirname "$0")/.." && ./gradlew --quiet help >/dev/null 2>&1 ) \
  && echo ">> Gradle ready" \
  || echo "!! Gradle warm-up failed (offline?). The first make will retry."

cat <<'EOF'
>> Next:
     make test                           # the format (JVM) + seedmask.py, same vectors
     make debug                          # seedmask-debug.apk, no key needed
     make build                          # unsigned release seedmask-unsigned.apk
     make connect DEVICE_IP=<device ip>  # adb over the network, once per session
     make run-debug                      # install the debug APK and open the app
     (iOS builds need a Mac: make ios-test, make ios-build)

   Then: claude   (browser OAuth, once per devcontainer)
EOF
