#!/usr/bin/env bash

# Assigns a release or next-development version across all Maven POMs and the
# Debian packaging metadata.
#
# Usage:
#   bin/prepare_release.sh release
#   bin/prepare_release.sh next
#   bin/prepare_release.sh next --version 1.4.0
#
# "release" strips the -SNAPSHOT suffix from the current version.
# "next" bumps the minor version (and resets patch to 0) and adds -SNAPSHOT;
# --version provides the new base version explicitly.

set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
cd "$root"

usage() {
    cat <<'EOF'
Usage:
  bin/prepare_release.sh release
  bin/prepare_release.sh next
  bin/prepare_release.sh next --version 1.4.0

"release" strips the -SNAPSHOT suffix from the current version.
"next" bumps the minor version (and resets patch to 0) and adds -SNAPSHOT;
--version provides the new base version explicitly.
EOF
}

current="$(sed -n 's/^[[:space:]]*<version>\([^<]*\)<\/version>.*/\1/p' pom.xml | head -n 1)"
if [ -z "$current" ]; then
    echo "prepare_release.sh: could not read current version from pom.xml" >&2
    exit 1
fi

current_base="${current%-SNAPSHOT}"

validate_base() {
    if [[ ! "$1" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]]; then
        echo "prepare_release.sh: invalid version '$1' (expected x.y.z)" >&2
        exit 1
    fi
}

version_lt() {
    local a1 a2 a3 b1 b2 b3
    IFS=. read -r a1 a2 a3 <<< "$1"
    IFS=. read -r b1 b2 b3 <<< "$2"
    if (( 10#$a1 != 10#$b1 )); then (( 10#$a1 < 10#$b1 )); return; fi
    if (( 10#$a2 != 10#$b2 )); then (( 10#$a2 < 10#$b2 )); return; fi
    (( 10#$a3 < 10#$b3 ))
}

mode="${1:-}"
if [ $# -gt 0 ]; then
    shift
fi

case "$mode" in
    release)
        if [ $# -ne 0 ]; then
            usage >&2
            exit 2
        fi
        if [ "$current_base" = "$current" ]; then
            echo "prepare_release.sh: current version '$current' is not a -SNAPSHOT version" >&2
            exit 1
        fi
        validate_base "$current_base"
        new="$current_base"
        new_base="$current_base"
        ;;
    next)
        explicit=""
        if [ $# -eq 2 ] && [ "$1" = "--version" ]; then
            explicit="$2"
        elif [ $# -ne 0 ]; then
            usage >&2
            exit 2
        fi
        if [ -n "$explicit" ]; then
            validate_base "$explicit"
            new_base="$explicit"
        else
            validate_base "$current_base"
            IFS=. read -r major minor patch <<< "$current_base"
            new_base="${major}.$((minor + 1)).0"
        fi
        new="${new_base}-SNAPSHOT"
        ;;
    -h|--help)
        usage
        exit 0
        ;;
    *)
        usage >&2
        exit 2
        ;;
esac

if version_lt "$new_base" "$current_base"; then
    echo "WARNING: new version $new is lower than current version $current" >&2
    printf "Continue? [y/N] " >&2
    if ! read -r answer; then
        echo >&2
        echo "Aborted." >&2
        exit 1
    fi
    case "$answer" in
        [yY]|[yY][eE][sS]) ;;
        *)
            echo "Aborted." >&2
            exit 1
            ;;
    esac
fi

mvn -B -ntp -q versions:set -DnewVersion="$new" -DgenerateBackupPoms=false

sed -i -E "0,/<version>[^<]*<\/version>/s//<version>${new}<\/version>/" Macchiato/pom-debian.xml
sed -i -E "s|<debian.originalVersion>[^<]*</debian.originalVersion>|<debian.originalVersion>${new}</debian.originalVersion>|" Macchiato/pom-debian.xml
sed -i -E "1s/^macchiato \([^)]*\)/macchiato (${new}-1)/" Macchiato/debian/changelog

echo "Version: $current -> $new"
