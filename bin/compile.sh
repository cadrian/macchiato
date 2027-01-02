#!/usr/bin/env sh
cd "$(dirname "$0")/.."
exec mvn -pl Macchiato,Macchiato-gui \
      -am clean install
