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

# Build the application jars and stage them with all runtime dependencies in
# <out>/lib. Used by the Linux AppImage and Windows NSIS packagers.
#
# Usage: packaging/common/stage-app.sh [output-dir]
# Default output-dir: Macchiato-gui/target/package/app

set -euo pipefail

here="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
root="$(cd "$here/../.." && pwd)"
out="${1:-$root/Macchiato-gui/target/package/app}"

cd "$root"

if [ ! -f Macchiato-gui/src/main/resources/fonts/bravura/redist/otf/Bravura.otf ] \
	|| [ ! -f Macchiato-gui/src/main/resources/fonts/smufl/metadata/glyphnames.json ]; then
	echo "stage-app.sh: font submodules are missing; run: git submodule update --init --recursive" >&2
	exit 1
fi

mvn -B -ntp -pl Macchiato,Macchiato-gui -am -DskipTests clean package

rm -rf "$out"
mkdir -p "$out/lib"
cp Macchiato-gui/target/Macchiato-gui-*.jar "$out/lib/"
cp Macchiato/target/Macchiato-*.jar "$out/lib/"
cp Macchiato-gui/target/dist/lib/*.jar "$out/lib/"

echo "Staged Macchiato application jars in $out/lib"
