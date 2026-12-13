#!/bin/sh
# The repo's checks: build and test every platform this machine can build.
# The pre-commit hook in .githooks/ runs this, and so does every agent in
# the software factory (.github/workflows/agent-*.yml) before it commits.
set -eu
cd "$(dirname "$0")/.."
export KOTLIN_CLI_NO_WELCOME_BANNER=1

# iOS needs Xcode, so only macOS builds it. The factory runs on Linux.
platforms="-p jvm -p android -p wasmJs"
if [ "$(uname -s)" = "Darwin" ]; then
  platforms="$platforms -p iosSimulatorArm64"
fi

# shellcheck disable=SC2086
./kotlin build $platforms
# shellcheck disable=SC2086
./kotlin test $platforms
