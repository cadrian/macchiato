---
type: Log
title: "2026-12-28 — Note attribute toolbar editing (dots, articulations, grace)"
description: "Implemented the missing group 4 note-attribute toolbar buttons, shortcuts, selection/global editing, double-dot rendering fix, and parser/save/MIDI verification."
---


**Status: DONE — 2026-12-28**

# Problem

The captured NWC notes toolbar group 4 had buttons for Dotted, Double-dotted,
Slur, Tie, Staccato, Tenuto, Accent, and Grace. Slur/Tie were already
implemented; the other six were stubs or absent from the toolbar. Double dots
also rendered four dots because the dot glyph string contained two dots and
was drawn twice.

# Behavior implemented

- Toolbar now has Dotted, Double-dotted before existing Slur/Tie, and Staccato,
  Tenuto, Accent, Grace after Tie, matching the captured NWC order. Existing
  Slur/Tie actions/buttons are unchanged.
- Selection present: toggles dots/articulations on selected elements (dots also
  apply to rests; articulation/grace apply to Notes/Chords).
- No selection: toggles the global next-entry state; the next entered/dialog
  note inherits dots/articulations/grace; next entered rest inherits dots.
  Chord-member entry keeps the existing chord attributes.
- Shortcuts: `.` cycles dots `0 -> 1 -> 2 -> 0` (mixed selection goes to 1),
  `:` toggles double dot, `,` staccato, `_` tenuto, `!` accent, `=` grace.
- Undoable edits `EditDots` and `EditArticulation`; view rebuild preserves the
  cursor via `Cursor.restorePosition`.

# Double-dot fix

`AbstractPositionedMusicalItem` now stores one augmentation-dot glyph and draws
it `dotted` times instead of concatenating two glyphs and looping twice;
`RestItem.getWidth` accounts for the dot count. `TestNoteHeadItem` asserts a
single dot glyph for both single and double dots.

# Parsing and save format

Existing nwctxt parsing and `.mgz` codec already covered duration `Dotted` /
`DblDotted`, `Articulation` values (`Staccato`, `Tenuto`, `Accent`, `Grace`),
and `Duration.dotted` save/load. Added parser coverage
(`TestArticulationParsing.testDottedDoubleDottedAndGrace`) and `.mgz`
round-trip coverage (`TestMgzScore.noteAttributesRoundTrip`).

# MIDI rendering verification

`ScorePlayerVisitor` already renders these attributes in MIDI: dotted and
double-dotted written durations (`7/4` for double-dotted), staccato at half
length, tenuto full value, accent velocity `5/4`, slur full value, and grace
stealing its window from the following note. Added
`TestScorePlayerVisitor.testDottedAndDoubleDottedDurations`; existing
articulation and grace playback tests remain green.

# Verification

- `mvn -pl Macchiato-gui -am test` → `Tests run: 289, Failures: 0, Errors: 0`.

# Follow-up: approved MIDI rendering test plan

No production `ScorePlayerVisitor` changes were required. Added
`TestAttributeMidiRendering` covering the editor paths into playback:
selection double-dots on note/rest/chord (including chord `Dur2`) timestamps,
selection staccato/tenuto/accent durations and velocities, selection grace
time-stealing, armed dots+staccato+accent insertion, armed grace insertion, and
grace with staccato/accent or tenuto precedence.

Verification: `mvn -pl Macchiato-gui -am test` → `Tests run: 296, Failures: 0,
Errors: 0`.

# Follow-up: attribute button glyph refinement

`NoteAttributeIcon` now matches NWC icon layout: Staccato/Tenuto/Accent use a
smaller down-stem note with the red mark above it; the Grace icon uses a black
half note with the red grace note above its notehead (not below). Dotted and
double-dotted keep the note glyph with red dots to the right.

Verification: `mvn -pl Macchiato-gui -am test` → `Tests run: 296, Failures: 0,
Errors: 0`.
