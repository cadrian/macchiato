#!/usr/bin/env sh

cd "$(dirname "$0")/.."
pwd

# Linux: load VirMIDI at fixed card index 6; the configured MIDI ports are
# VirMIDI [hw:6,0,0..7].
if [ "$(uname -s)" = "Linux" ]; then
    if ! grep -q '^ *6 \[VirMIDI' /proc/asound/cards 2>/dev/null; then
        if lsmod | grep -q '^snd_virmidi '; then
            sudo modprobe -r snd-virmidi || exit 1
        fi
        sudo modprobe snd-virmidi index=6 || exit 1
    fi
fi

LOG_FILE="$(pwd)/log.txt"
echo "Capturing logs to $LOG_FILE"

mvn -pl Macchiato-gui clean compile \
    org.codehaus.mojo:exec-maven-plugin:3.8.0:java \
    -Dawt.useSystemAAFontSettings=on -Dsun.java2d.font.java2d=true \
    -Dsun.java2d.opengl=false -Djdk.gtk.version=3 \
    -Dsun.java2d.d3d=false -Dsun.java2d.noddraw=true -Dsun.java2d.pmoffscreen=false \
    -Dexec.mainClass=net.cadrian.macchiatogui.MacchiatoGui \
    -Dexec.classpathScope=runtime 2>&1 | tee "$LOG_FILE"
