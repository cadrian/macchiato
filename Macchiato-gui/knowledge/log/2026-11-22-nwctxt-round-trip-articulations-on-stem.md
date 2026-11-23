---
type: Log
title: "NWC import round-trip: ArticulationsOnStem / Lyric / Ending"
description: "Status: DONE — 2026-11-22"
---


**Status: DONE — 2026-11-22**

# Problem

`test/Symphoman-0.nwctxt` (genuine NWC output) failed to import with
`**** Invalid value` at the first chord carrying
`Opts:...ArticulationsOnStem`. Two more importer gaps would have failed
next.

# What was missing

1. `ArticulationsOnStem` — a bare (valueless) chord/note option in `Opts`.
   `parseNoteOptions` only knew the bare flags `Beam` and `Muted`; everything
   else threw. No model field or `.mgz` persistence existed.
2. `Lyric=Never` — a keyed note option suppressing lyric-syllable alignment
   (used on grace notes). The property switch lacked a `Lyric` case.
3. `Ending` — the NWC "Special Ending" staff element (`|Ending|Endings:n`) had
   no parser case (would throw `Unexpected element: Ending`) and no model.

# Changes

- `SoundingElement` gains `articulationsOnStem` and `lyricNever` flags.
- `parseNoteOptions` handles `ArticulationsOnStem` (bare) and
  `Lyric=Never|Always` (keyed).
- New model element `Ending extends VisibleElement` holding the endings list.
- `parseStaffElement` dispatches `Ending` → `parseEnding`.
- `VisitableElementVisitor.visitEnding` added; no-op in `NoteEditorBuider`
  (render later) and `ScorePlayerVisitor`; JSON read/write in `MgzElementCodec`.
- `.mgz` round-trip persists both new sounding flags (tolerant of old files)
  and the `Ending` element.

# Verification

- Import harness (`TestNwcModelBuilder`) on `test/Symphoman-0.nwctxt`:
  `Title: Symphoman`, 3 staves parsed, no exception.
- Round-trip (nwctxt → `.mgz` → reload) preserves
  `endings=6 articulationsOnStem=4 lyricNever=1`.
- `mvn -pl Macchiato-gui test -Dtest=TestMgzScore,TestNwcTextParser,TestArticulationParsing,TestSlurTieParsing`
  → `Tests run: 11, Failures: 0, Errors: 0`.

# Left for later (not part of this fix)

- `Ending`, `ArticulationsOnStem`, `Lyric=Never` are stored/round-tripped but
  not rendered or editable.
- Pre-existing parser no-ops still drop `MPC`, `Marker`, `PerformanceStyle`,
  `Boundary`, `Instrument`, `User` on import (data loss on save), and are not
  addressed here.