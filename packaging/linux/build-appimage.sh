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

# Build a Linux x86_64 AppImage for Macchiato-gui with a bundled JDK 21
# jlink runtime.
#
# Usage: packaging/linux/build-appimage.sh [version]
# Version defaults to VERSION or the version of the staged GUI jar.
# Output: Macchiato-gui/target/package/appimage/Macchiato-<version>-x86_64.AppImage

set -euo pipefail

APPIMAGETOOL_VERSION="1.9.1"
APPIMAGETOOL_SHA256="ed4ce84f0d9caff66f50bcca6ff6f35aae54ce8135408b3fa33abfc3cb384eb0"

here="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
root="$(cd "$here/../.." && pwd)"
pkg_dir="$root/Macchiato-gui/target/package"
stage_dir="$pkg_dir/app"
work_dir="$pkg_dir/appimage"
appdir="$work_dir/Macchiato.AppDir"

if [ "$(uname -s)" != "Linux" ] || [ "$(uname -m)" != "x86_64" ]; then
	echo "build-appimage.sh: only Linux x86_64 is supported" >&2
	exit 1
fi

find_jdk21() {
	local candidate
	for candidate in \
		"${JAVA_HOME:-}" \
		/usr/lib/jvm/java-21-openjdk-amd64 \
		/usr/lib/jvm/java-1.21.0-openjdk-amd64 \
		/usr/lib/jvm/openjdk-21 \
		/usr/lib/jvm/java-21-openjdk \
		/usr/lib/jvm/*21*; do
		[ -n "$candidate" ] || continue
		[ -x "$candidate/bin/java" ] || continue
		[ -x "$candidate/bin/jlink" ] || continue
		if "$candidate/bin/java" -version 2>&1 | head -n 1 | grep -q '"21\.'; then
			printf '%s\n' "$candidate"
			return 0
		fi
	done
	return 1
}

jdk="$(find_jdk21 || true)"
if [ -z "$jdk" ]; then
	echo "build-appimage.sh: JDK 21 with jlink not found; set JAVA_HOME to a JDK 21" >&2
	exit 1
fi
export JAVA_HOME="$jdk"
export PATH="$jdk/bin:$PATH"

echo "Using JDK 21: $jdk"
"$root/packaging/common/stage-app.sh" "$stage_dir"

version="${1:-${VERSION:-}}"
if [ -z "$version" ]; then
	gui_jar="$(find "$stage_dir/lib" -maxdepth 1 -name 'Macchiato-gui-*.jar' | head -n 1)"
	if [ -z "$gui_jar" ]; then
		echo "build-appimage.sh: staged Macchiato-gui jar not found" >&2
		exit 1
	fi
	version="$(basename "$gui_jar" .jar)"
	version="${version#Macchiato-gui-}"
fi

echo "Building AppImage version: $version"
rm -rf "$work_dir"
mkdir -p "$appdir/usr/lib/macchiato/lib" \
	"$appdir/usr/share/applications" \
	"$appdir/usr/share/icons/hicolor/512x512/apps" \
	"$appdir/usr/share/doc/macchiato"

cp "$stage_dir/lib/"*.jar "$appdir/usr/lib/macchiato/lib/"
cp "$root/COPYING" "$appdir/usr/share/doc/macchiato/COPYING"
cp "$here/AppRun" "$appdir/AppRun"
chmod +x "$appdir/AppRun"
cp "$here/macchiato.desktop" "$appdir/macchiato.desktop"
cp "$here/macchiato.desktop" "$appdir/usr/share/applications/macchiato.desktop"
cp "$root/packaging/icon/macchiato.png" "$appdir/macchiato.png"
cp "$root/packaging/icon/macchiato.png" "$appdir/.DirIcon"
cp "$root/packaging/icon/macchiato.png" "$appdir/usr/share/icons/hicolor/512x512/apps/macchiato.png"

echo "Creating jlink runtime"
"$jdk/bin/jlink" \
	--add-modules java.base,java.desktop,java.logging,java.naming,java.prefs,java.scripting,java.sql,java.xml \
	--strip-debug \
	--no-header-files \
	--no-man-pages \
	--compress=zip-6 \
	--output "$appdir/usr/lib/macchiato/runtime"

cache_dir="${XDG_CACHE_HOME:-$HOME/.cache}/macchiato-packaging"
appimagetool="$cache_dir/appimagetool-${APPIMAGETOOL_VERSION}-x86_64.AppImage"
mkdir -p "$cache_dir"
if [ ! -f "$appimagetool" ] || ! printf '%s  %s\n' "$APPIMAGETOOL_SHA256" "$appimagetool" | sha256sum -c - >/dev/null 2>&1; then
	echo "Downloading appimagetool $APPIMAGETOOL_VERSION"
	curl -fL --retry 3 -o "$appimagetool.part" \
		"https://github.com/AppImage/appimagetool/releases/download/${APPIMAGETOOL_VERSION}/appimagetool-x86_64.AppImage"
	printf '%s  %s\n' "$APPIMAGETOOL_SHA256" "$appimagetool.part" | sha256sum -c -
	mv "$appimagetool.part" "$appimagetool"
	chmod +x "$appimagetool"
fi

output="$work_dir/Macchiato-${version}-x86_64.AppImage"
echo "Building $output"
ARCH=x86_64 APPIMAGE_EXTRACT_AND_RUN=1 "$appimagetool" --no-appstream "$appdir" "$output"
chmod +x "$output"
echo "Built $output"
