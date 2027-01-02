#!/bin/sh

set -eu

cd "$(dirname "$0")/.."

git submodule update --init --remote --recursive AIDD

# Stage the updated submodule pointer (gitlink) only; never commit.
git add -- AIDD

if git diff --cached --quiet -- AIDD; then
	echo "AIDD is already up to date; nothing staged."
else
	echo "WARNING: AIDD updated and staged. Review and commit the staged gitlink." >&2
	git submodule status AIDD >&2
fi
