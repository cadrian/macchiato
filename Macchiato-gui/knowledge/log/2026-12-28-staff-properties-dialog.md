---
type: Log
title: "2026-12-28 — Staff Properties dialog via Ctrl-E"
description: "Ctrl-E with no selected element now opens a four-tab Staff Properties dialog matching the NWC General/Visual/Midi/Instrument screenshots, with undo/rebuild and model/format persistence."
---


**Status: DONE — 2026-12-28**

# Behavior implemented

- `Ctrl-E` / `Alt+Enter` (`editSelectedElementProperties`) opens `Staff Properties` for the focused staff when nothing is selected.
- Dialog tabs match the four NWC reference screenshots:
  - `General`: Staff Name, Staff Label, Abbreviated, Group, Ending Bar.
  - `Visual`: Upper/Lower Boundary, Staff Lines, Color, System Connections to Next Staff (Orchestral Bracket, Grand Staff Brace, Bars Connected, Layer with Next Staff), Layered Lower Voice Dot Placement.
  - `Midi`: Channel Volume, Muted, Stereo Pan, Play back device, Channel.
  - `Instrument`: Name, Predefined instruments placeholder button (disabled for now), Send Patch/patch, Send Bank Select/MSB/LSB, Default Dynamic Velocities (ppp..fff), Transposition, Set Pitch Bend Range + range.
- `OK` applies the settings and rebuilds the editor (labels/group/connections/boundaries/colors refresh); `Cancel` and Escape discard.
- Staff properties edit is undoable/redoable through `EditStaffProperties`.
- Editing Ending Bar reconciles the staff closing bar style.
- `Shift`/group combo is editable and offers existing staff groups.

# Model and persistence

- Added `StaffSettings` snapshot (header + copied properties/instrument) with apply-to-staff support.
- Added copy helpers to `StaffProperties` and `StaffInstrument`.
- Added model fields for `Layered Lower Voice Dot Placement`, `Send Patch`, `Send Bank Select`, and `Set Pitch Bend Range`; wired parser and `.mgz` DTO/codec round-trip.
- `.mgz` send-flag fields are nullable on read so pre-existing files default to the previous send-patch/send-bank playback behavior.
- Fixed parser bugs found while wiring the dialog: `Channel` was being written into `StereoPan`, and the third `DynVel` entry (piano) overwrote `PIANISSIMO`.
- Playback program/bank changes now respect `Send Patch` and `Send Bank Select` (parsed files with `Patch`/`Bank` set those flags).
- Color swatch combo now accepts NWC `Highlight N` aliases; staff color rendering uses `ThemeColor.highlight`.
- `StaffPropertiesDialog` uses the shared right-aligned toolbar button bar.

# Tests

- `TestStaffPropertiesEdit`: parser checks for channel/piano velocity and send flags, full dialog-settings apply/rebuild/undo/redo assertions.
- `TestMgzScore`: sample extended to round-trip the new staff/instrument fields.
- `mvn -pl Macchiato-gui test`: 275 tests, 0 failures, 0 errors.
