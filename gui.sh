#!/usr/bin/env sh

cd "${0%/*}"
pwd

exec mvn -pl Macchiato-gui clean compile \
    org.codehaus.mojo:exec-maven-plugin:3.5.0:java \
    -Dexec.mainClass=net.cadrian.macchiatogui.MacchiatoGui \
    -Dexec.classpathScope=runtime
