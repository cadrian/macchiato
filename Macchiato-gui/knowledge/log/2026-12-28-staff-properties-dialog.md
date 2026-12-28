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

# Follow-up: Staff lines change is visible

- `StaffEditor` now selects the SMuFL `staffNLinesWide` glyph from `StaffProperties.Lines` (1-6, default 5), instead of hard-coding `staff5LinesWide`.
- Staff baseline/top-line geometry uses `(lines - 1)` staff spaces, so fewer/more lines visibly change the staff.
- `StaffPropertiesDialog` limits `Staff Lines` to 1-6 and treats stored `0` as the default `5`.
- Added geometry/glyph assertions to `TestStaffPropertiesEdit`.
- `Predefined instruments…` remains disabled.

# Follow-up: Barlines span non-5-line staves

- `BarElement.draw` scales barline glyphs vertically around the bottom staff line by `(lines - 1) / 4`, so bars span the full staff for 1-6 lines.
- `ConnectBars` broken-bar tiling uses the same scaled tile height/scale; solid-bar stretching already derives from the staff top/bottom geometry.
- Added `TestBarElementStrokes.barlineVerticalScaleFollowsStaffLineCount`.

# Follow-up: Correct staff-center barline scaling

- SMuFL staff glyphs stay centered on the middle line at two staff spaces above the drawing origin. `StaffEditor` now derives `getStaffTopY`/`getStaffBottomY` symmetrically from that center, keeping the origin formula independent of line count.
- `BarElement` scales barlines around the staff center (not the glyph origin), matching the staff line span for 1-6 lines.
- `ConnectBars` broken-bar tiles use the same center-anchored scaling.

# Follow-up: NWC position 0 reference line

- NWC staff position 0 is the line closest to the center: the middle line for odd line counts, the upper central line for even counts (6 lines -> 3rd from top, 4 lines -> 3rd from bottom, 3 lines -> middle).
- `StaffEditor.getStaffPositionY(...)` implements this shared coordinate frame; element drawing uses the NWC position origin, while staff glyphs and barlines stay anchored to the geometric staff center.
- Clef offsets, key-signature accidental offsets, note/rest positions, cursor/mouse position conversion, and reminders now all compute from that same reference (existing offsets are preserved as NWC position offsets).
- Added `TestStaffPropertiesEdit.staffPositionZeroIsClosestCenterLine` for 3-, 4-, and 6-line staves.

# Tests

- `TestMgzScore.fullRoundTrip`: explicit assertions for every staff header, staff property, instrument, and dynamic-velocity field saved/read in `.mgz`.
- `TestStaffPropertiesEdit`: parser checks for channel/piano velocity and send flags, full dialog-settings apply/rebuild/undo/redo assertions.
- `TestMgzScore`: sample extended to round-trip the new staff/instrument fields.
- `mvn -pl Macchiato-gui test`: 275 tests, 0 failures, 0 errors.
