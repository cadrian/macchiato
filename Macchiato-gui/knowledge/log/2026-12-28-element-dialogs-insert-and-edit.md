---
type: Log
title: "2026-12-28 — Element dialogs for remaining rendered elements"
description: "Added Note/Chord, Rest, Dynamic, Tempo, Clef, Key Signature, Time Signature, Bar, and Multi-measure Rest dialogs using ElementDialog plus reusable Placement/Visibility panels, wired properties editing and insert actions."
---


**Status: DONE — 2026-12-28**

# Behavior implemented

- New element dialogs:
  - `NoteDialog` (titled `Note` or `Chord`): staff position, duration, dots, accidental, stem, beam, extra note spacing, stem-length override, slur/tie directions, lyric attach mode, muted, articulations on stem, Visibility. Chord edits preserve all noteheads and secondary positions.
  - `RestDialog`: duration, dots, vertical offset, Visibility.
  - `DynamicDialog`: style, optional custom velocity, Placement, Visibility.
  - `TempoDialog`: tempo, base duration, base dots, optional text, Placement, Visibility.
  - `ClefDialog`: clef type, octave shift, Visibility.
  - `KeySignatureDialog`: tonic plus per-letter flat/natural/sharp signature, Visibility.
  - `TimeSignatureDialog`: standard/common/alla breve style, beats, beat value, Visibility.
  - `BarDialog`: bar style, force system break, exclude from bar count, Visibility.
  - `MultiRestBarDialog`: bar count, show only once, when-hidden bar lines/whole rests, Visibility.
- `ElementDialog` now exposes `getElement()`; `MusicalElement` exposes `getModelElement()` so every rendered element links back to its exact model object (including Notes, Chords, Rests, Dynamics, Tempos, Clefs, Keys, Time Signatures, Bars, Multi-rests, Endings, and Pedals).
- Properties editing dispatches to the matching dialog and replaces the model element through new generic `EditElement` (undo/redo + rebuild). Multi-rest end handles map back to their shared model.
- Insert wiring:
  - `Enter Note` opens `NoteDialog` and inserts its model (armed slur/tie still applied).
  - `Rest` (Space) opens `RestDialog`.
  - `Bar Line` (Tab) inserts a standard bar directly; `Bar Line (Decorated)…` opens `BarDialog`.
  - `Multi-Measure Rest`, `Clef`, `Dynamic`, `Key Signature`, `Tempo`, and `Time Signature` open their dialogs and insert with undo.
- Dialogs reuse `FormPanel`, `LabeledValue`, `DialogSupport`, `PlacementPanel`, and `VisibilityPanel`.

# Tests

- New `TestElementInsertEdit`: insert/undo/redo for rest/bar, generic insert for all element types with linked model/view references, and replace/undo for a clef.
- `TestActionRegistry`: verifies the new insert actions are real `EditorAction`s, not stubs.
- `mvn -pl Macchiato-gui test`: 264 tests, 0 failures, 0 errors.

# Follow-up: Keep musical properties out of Note/Rest dialogs

- `NoteDialog` now matches NWC Notes properties: removed Staff Position, Duration, Dotted, Accidental, Stem, and Beam-position controls. It keeps graphical properties only: Extra Note Spacing, Override Stem Length, Stem Length, Beam group start, Slur Direction, Tie Direction, Lyric Syllable, Muted, Use stem for articulations, and Visibility.
- Editing an existing note/chord preserves its musical fields exactly (positions, accidentals, durations, dots, tuplets, ties/courtesy flags, chord members). A new note still takes its initial position, duration, and accidental from the cursor/toolbar context.
- `RestDialog` removed Duration/Dotted controls for the same reason; existing rest duration/dots/tuplets are preserved, while a new rest takes its initial duration from the toolbar. Vertical offset and Visibility remain editable.
- `mvn -pl Macchiato-gui test`: 264 tests, 0 failures, 0 errors.

# Follow-up: Rest dialog matches NWC Rests tab fields

- Added `Rest.slurDirection`, `Rest.lyricNever`, and `Rest.extraDotSpacing` with parser (`Opts:Slur`, `Opts:Lyric`, `Opts:ExtraDotSpace`/`XDotSpace`) and `.mgz` roundtrip support. Added `SoundingElement.extraDotSpacing` too for the Note tab's Extra Dot Spacing control.
- `RestDialog` now uses tab `Rests` and exposes `Vertical Offset`, `Extra Dot Spacing`, `Slur Direction` (Default/Upward/Downward), and `Lyric Syllable` (Default/Never), plus Visibility. Duration/dots remain preserved from existing rests and supplied by toolbar context for new rests.
- `NoteDialog` gained `Extra Dot Spacing` to match the NWC Notes tab layout.
- `mvn -pl Macchiato-gui test`: 264 tests, 0 failures, 0 errors.

# Follow-up: Note Extra Accidental spacing and No Leger Lines

- Added `SoundingElement.extraAccidentalSpace` and `SoundingElement.noLegerLines`, with parser (`Opts:XAccSpace`/`ExtraAccidentalSpace` and `Opts:NoLegerLines`) and `.mgz` roundtrip support.
- `ChordLayout` now accepts extra accidental space (pixels, supplied as `extraAccidentalSpace * noteheadWidth`) and shifts accidentals further left from the notehead. `PositionedMusicalElement` propagates the setting through its solver.
- `PositionedMusicalElement` skips ledger-line drawing when `noLegerLines` is set; `NoteEditorBuider` passes both model properties for Notes and Chords.
- `NoteDialog` now exposes `Extra Accidental` spinner and `No Leger Lines` checkbox, and orders the note checkboxes as `Muted`, `No Leger Lines`, `Use stem for articulations`, `Beam group start` (with Override Stem Length kept beside the stem length spinner).
- Added `TestChordLayout.testExtraAccidentalSpaceMovesAccidentalLeft`.
- `mvn -pl Macchiato-gui test`: 265 tests, 0 failures, 0 errors.

# Follow-up: Notehead Color

- Added `SoundingElement.noteheadColor` with parser (`Opts:NoteheadColor`/`NoteColor`/`HeadColor`) and `.mgz` roundtrip support.
- Extracted `ColorSwatchCombo` for the swatch-preview highlight color combo, reused by `VisibilityPanel` and `NoteDialog`.
- `NoteDialog` now exposes `Notehead Color` on the Notes tab; `NoteEditorBuider` passes the value into `NoteHeadItem`, which colors the notehead glyph only and restores the surrounding item color for accidentals/dots/stems.
- `mvn -pl Macchiato-gui test`: 265 tests, 0 failures, 0 errors.

# Follow-up: Keep Enter as direct note entry

The dialog wiring accidentally made `Enter` (`EnterNoteAction`) call
`ScoreEditor.insertNote()`, opening `NoteDialog`. Restored NWC behavior:
`EnterNoteAction` calls `ScoreEditor.enterNote()` again, inserting a note
directly from the current toolbar/cursor context. `NoteDialog` remains for
editing selected notes via properties. Added `TestEnterNoteAction`.

Verification: `mvn -pl Macchiato-gui -am test` → `Tests run: 340, Failures: 0, Errors: 0`.
