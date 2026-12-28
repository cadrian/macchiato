---
type: Context
title: "Macchiato-gui — Vision"
description: "Emulate NoteWorthy Composer (NWC)'s behaviour."
---


# Main Objective

Emulate NoteWorthy Composer (NWC)'s behaviour.

Continue where NWC stopped (there has been no new release for too long a time).

Prettier, multi-OS, FOSS GUI.

Be more FOSS than NWC (obviously), but also than MuseScore.

Keep the NWC spirit of: good blend of free editing and powerful MIDI export. Useful and powerful for composers and performers.

# To Keep from NWC

- Free bar size
- Hidden elements
- MPC
- Keyboard control (which is ingrained in my fingers)
- nwctxt format

# Maybe Later

- Native binary nwc retro-engineering
- Lua plugins

# MIDI on Linux

`gui.sh` loads the virtual MIDI devices on Linux. To do it manually:

```bash
sudo modprobe snd-virmidi index=6
```

Card index 6 exposes the configured `VirMIDI [hw:6,0,0..7]` devices.
