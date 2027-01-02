#!/usr/bin/env sh

# Runs the full test suite. Shared by the GitHub and Gitea workflows.

set -eu

cd "$(dirname "$0")/.."

if [ -z "${DISPLAY:-}" ]; then
    if command -v xvfb-run >/dev/null 2>&1; then
        exec xvfb-run -a mvn -B -ntp verify
    fi
    echo "ci.sh: no DISPLAY and xvfb-run not found; GUI dialog tests will fail" >&2
    exit 1
fi

exec mvn -B -ntp verify
