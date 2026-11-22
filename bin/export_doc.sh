#!/bin/bash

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

#
# Exports the Macchiato knowledge bases (Macchiato/knowledge and
# Macchiato-gui/knowledge) to HTML under docs/html.
#
# The conversion is done by a small Java tool built and run through Maven
# (module Macchiato-doc, using the flexmark Maven artefact). The same export
# can be triggered directly from Maven:
#
#   mvn -pl Macchiato-doc -Pexport-doc process-classes
#

set -euo pipefail

here="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
root="$(cd "$here/.." && pwd)"

mvn -q -f "$root/pom.xml" -pl Macchiato-doc -Pexport-doc process-classes \
	-Dexec.args="$root"

echo "Exported knowledge to $root/docs/html"