#!/bin/bash

set -eu

# Optional release version argument (or DEB_VERSION env): rewrites the staged
# Debian POM/changelog without touching the tracked source files.
deb_version="${1:-${DEB_VERSION:-}}"
if [ -n "$deb_version" ]; then
    if ! printf '%s\n' "$deb_version" | grep -Eq '^[0-9][0-9A-Za-z.+-]*$'; then
        echo "pkg.sh: invalid Debian version: $deb_version" >&2
        exit 1
    fi
fi

cd "$(dirname "$0")/.."

cd Macchiato
mvn package

cd ..

rm -rf Macchiato.deb
cp -a Macchiato Macchiato.deb

cd Macchiato.deb
if [ -n "$deb_version" ]; then
    sed -i "0,/<version>[^<]*<\/version>/s//<version>${deb_version}<\/version>/" pom-debian.xml
    sed -i "s|<debian.originalVersion>[^<]*</debian.originalVersion>|<debian.originalVersion>${deb_version}</debian.originalVersion>|" pom-debian.xml
    sed -i "1s/^macchiato ([^)]*)/macchiato (${deb_version}-1)/" debian/changelog
fi
mv pom.xml pom-orig.xml
mv pom-debian.xml pom.xml
exec debuild -us -uc -b
