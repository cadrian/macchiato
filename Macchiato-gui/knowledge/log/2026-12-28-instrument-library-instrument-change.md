---
type: Investigation Log
title: "Predefined Instruments and Stand-Alone Instrument Changes"
description: "Implementing NWC .nwcitree predefined instrument library, shared Instrument panel, and mid-staff |Instrument| changes."
---

# Context

Staff Properties had a disabled `Predefined instruments…` placeholder and
`|Instrument|` was a parser stub. The goal was to implement both with one
shared Instrument editor and NWC-compatible `.nwcitree` data.

# Design decisions

- `.nwcitree` is parsed by a recursive-descent parser (`NwcitreeParser`)
  using the existing `ParserBuffer`/`Position`/`ParserException`
  infrastructure; files are read as ISO-8859-1.
- Parsed properties inherit from the root `\=` defaults and branch paths;
  `Bank(msb,lsb)`, `DynVel(...)` and `Trans(...)` are supported. Invalid user
  tree files are logged and skipped; the bundled tree is validated by tests.
- `InstrumentLibrary` loads one active NWC-compatible tree: the bundled
  clean General MIDI tree (`src/main/resources/instruments/general-midi.nwcitree`)
  by default, or the user-selected `*.nwcitree` path stored globally in
  `ApplicationOptions` (`InstrumentTreeFile`). Missing or invalid active files
  fall back to bundled General MIDI. The chooser starts in the configurable
  Instrument Tree folder (default `~/.config/macchiato/instruments`, Tools >
  Options > Folders).
- `InstrumentPanel` is shared by Staff Properties (Instrument tab) and
  `InstrumentChangeDialog` (Instrument tab plus Placement and Visibility).
  It shows the active tree with double-click template application and has
  the single NWC-style `Change List…` button (file chooser filtered to
  `*.nwcitree`). The chooser is initialized from the configured Instrument
  Tree folder and does not jump to the previously active file's directory;
  selections are concrete snapshots, not live references.
- Stand-alone `InstrumentChange` is a `VisibleElement` wrapping a
  `StaffInstrument`, parsed from `|Instrument|`, saved/loaded in `.mgz`,
  rendered as an italic instrument name, editable/undoable, and emits bank
  select + program change events at its timestamp during playback.
  Transposition and custom dynamic velocities are stored/edited but share
  the existing staff-instrument playback limitations.

# Verification

- `mvn -q -pl Macchiato-gui -am test`
- **364 tests, 0 failures, 0 errors**.
- Added tests: `TestInstrumentLibrary`, `TestInstrumentChangeParsing`,
  `TestInstrumentChangeMgz`, `TestInstrumentChangeMidiRendering`.
