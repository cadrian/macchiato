---
type: Log
title: "2026-12-28 — Linux virtual MIDI device loaded by gui.sh"
description: "gui.sh now loads snd-virmidi at fixed card index 6 so the configured VirMIDI [hw:6,0,0..7] ports exist before playback."
---


**Status: DONE — 2026-12-28**

# Problem

Playing a score with `Device:6` failed with
`PlayerException: Missing device 6 for staff 0` because the virtual MIDI
devices were not loaded.

# Cause

Java's ALSA MIDI provider exposes one `MidiDevice.Info` per raw MIDI subdevice,
named `Name [hw:card,device,subdevice]`. The user configuration expects
`VirMIDI [hw:6,0,0..7]`, i.e. the subdevices of device 0 on ALSA card 6.
`snd-virmidi` must therefore be loaded with card index 6. Loading a second
card at index 7 produces names prefixed `VirMIDI_1` and is unnecessary.

# Fix

- `gui.sh` checks `/proc/asound/cards` and ensures a VirMIDI card exists at
  fixed index 6, loading it with `sudo modprobe snd-virmidi index=6`
  (reloading if `snd_virmidi` is loaded with a different layout). Linux-only
  guard keeps macOS unaffected.
- Local `~/.config/macchiato/application.properties` restored to
  `VirMIDI [hw:6,0,0..7]`.
- Updated `knowledge/context/vision.md` with the manual command.

Files: `gui.sh`, `Macchiato-gui/knowledge/context/vision.md` (plus local config).

# Verification

`sh -n gui.sh` passes. With `snd-virmidi` loaded at index 6, Java lists all
`VirMIDI [hw:6,0,0..7]` output ports matching the configured device list.
