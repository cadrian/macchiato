#!/usr/bin/env sh

cd "${0%/*}"
pwd

exec mvn -pl Macchiato-gui clean compile \
     org.codehaus.mojo:exec-maven-plugin:3.5.0:java \
     -Dawt.useSystemAAFontSettings=on -Dsun.java2d.font.java2d=true \
     -Dsun.java2d.opengl=false -Djdk.gtk.version=3 \
     -Dsun.java2d.d3d=false -Dsun.java2d.noddraw=true -Dsun.java2d.pmoffscreen=false \
     -Dexec.mainClass=net.cadrian.macchiatogui.MacchiatoGui \
     -Dexec.classpathScope=runtime
