#!/usr/bin/env bash

#
# This file is part of Macchiato.
#
# Macchiato is free software: you can redistribute it and/or modify
# it under the terms of the GNU General Public License as published by
# the Free Software Foundation, version 3 of the License.
#
# Macchiato is distributed in the hope that it will be useful,
# but WITHOUT ANY WARRANTY; without even the implied warranty of
# MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
# GNU General Public License for more details.
#
# You should have received a copy of the GNU General Public License
# along with Macchiato.  If not, see <http://www.gnu.org/licenses/>.
#

# Build a Windows x64 NSIS installer for Macchiato-gui on a Linux host,
# bundling a pinned Temurin 21 Windows x64 JRE. No Wine, WiX, or Windows
# toolchain is used.
#
# Usage: packaging/windows/build-installer.sh [version]
# Version defaults to VERSION or the version of the staged GUI jar.
# Output: Macchiato-gui/target/package/windows/Macchiato-<version>-windows-x64-setup.exe

set -euo pipefail

TEMURIN_JRE_URL="https://github.com/adoptium/temurin21-binaries/releases/download/jdk-21.0.13.1%2B2/OpenJDK21U-jre_x64_windows_hotspot_21.0.13.1_2.zip"
TEMURIN_JRE_SHA256="e15ee1e54a5a3b38027a09cedfa87bc3348d7dd3ce50866dd3d9671d7fffc6c1"

here="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
root="$(cd "$here/../.." && pwd)"
pkg_dir="$root/Macchiato-gui/target/package"
stage_dir="$pkg_dir/app"
work_dir="$pkg_dir/windows"

if ! command -v makensis >/dev/null 2>&1; then
	echo "build-installer.sh: makensis not found; install the Linux 'nsis' package" >&2
	exit 1
fi

echo "Staging application jars"
"$root/packaging/common/stage-app.sh" "$stage_dir"

version="${1:-${VERSION:-}}"
if [ -z "$version" ]; then
	gui_jar="$(find "$stage_dir/lib" -maxdepth 1 -name 'Macchiato-gui-*.jar' | head -n 1)"
	if [ -z "$gui_jar" ]; then
		echo "build-installer.sh: staged Macchiato-gui jar not found" >&2
		exit 1
	fi
	version="$(basename "$gui_jar" .jar)"
	version="${version#Macchiato-gui-}"
fi

echo "Building Windows installer version: $version"
rm -rf "$work_dir"
mkdir -p "$work_dir/jre-extract"

cache_dir="${XDG_CACHE_HOME:-$HOME/.cache}/macchiato-packaging"
jre_zip="$cache_dir/temurin21-jre-windows-x64.zip"
mkdir -p "$cache_dir"
if [ ! -f "$jre_zip" ] || ! printf '%s  %s\n' "$TEMURIN_JRE_SHA256" "$jre_zip" | sha256sum -c - >/dev/null 2>&1; then
	echo "Downloading Temurin 21 Windows x64 JRE"
	curl -fL --retry 3 -o "$jre_zip.part" "$TEMURIN_JRE_URL"
	printf '%s  %s\n' "$TEMURIN_JRE_SHA256" "$jre_zip.part" | sha256sum -c -
	mv "$jre_zip.part" "$jre_zip"
fi

unzip -q "$jre_zip" -d "$work_dir/jre-extract"
jre_dir="$(find "$work_dir/jre-extract" -type f -path '*/bin/javaw.exe' -print -quit | sed 's#/bin/javaw.exe$##')"
if [ -z "$jre_dir" ] || [ ! -f "$jre_dir/bin/javaw.exe" ]; then
	echo "build-installer.sh: bundled JRE layout not recognized (bin/javaw.exe missing)" >&2
	exit 1
fi

output="$work_dir/Macchiato-${version}-windows-x64-setup.exe"
echo "Building $output"
makensis -V2 \
	-DVERSION="$version" \
	-DSTAGE_LIB="$stage_dir/lib" \
	-DJRE_DIR="$jre_dir" \
	-DICON_FILE="$root/packaging/icon/macchiato.ico" \
	-DCOPYING_FILE="$root/COPYING" \
	-DOUT_FILE="$output" \
	"$here/macchiato.nsi"

echo "Built $output"
