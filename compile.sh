#!/usr/bin/env sh
exec mvn -pl Macchiato,Macchiato-gui \
      -am clean install
