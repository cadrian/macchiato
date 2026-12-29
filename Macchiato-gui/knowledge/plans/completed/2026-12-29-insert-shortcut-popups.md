---
type: Plan
title: "NWC-style shortcut popups for Clef, Key Signature, and Time Signature insertion"
description: "Status: IMPLEMENTED (2026-12-29). Replace insert dialogs for C, K, and G with navigable preview-grid popups; time signature '…' keeps the full dialog for exotic values."
---

**Status: IMPLEMENTED** (2026-12-29, user-approved).

# Goal

Make Clef (`C`), Key Signature (`K`), and Time Signature (`G`) insertion
keyboard-first like NWC: a compact popup grid appears, supports arrow-key
navigation, selects with Enter or mouse click, and inserts the chosen element
at the cursor. The existing element dialogs remain available for Properties
editing and for exotic time signatures.

# Context

- Current `InsertClefAction`, `InsertKeySignatureAction`, and
  `InsertTimeSignatureAction` call `ScoreEditor.insertClef/insertKeySignature/
  insertTimeSignature`, which always open the standard `ElementDialog`s.
- Existing dialogs remain the right fallback for editing an existing element
  and for custom time signatures; only the insert path changes.
- Existing model/rendering pieces to reuse:
  - `ClefType`/`ClefOctaveShift` and `ClefElement`/`MusicFont` glyph lookup;
  - `KeySignature` accidental model and `KeySignatureElement` glyph selection;
  - `TimeSig` (`Standard`, `Common`, `AllaBreve`) and `TimeSignatureElement`
    glyph rendering (`timeSigCommon`, `timeSigCutCommon`).

# Design

## 1. Reusable popup grid

Add a small reusable Swing popup component (for example
`InsertChoicePopup` in `gui/dialog` or `gui/editor`) that:

- is a lightweight borderless popup shown near the mouse pointer (NWC
  behavior), clamped to stay on screen;
- hosts a grid of fixed-size selectable cells, each with a preview and a label;
- supports Left/Right/Up/Down navigation across the grid, wrapping/clamping at
  edges;
- selects the focused/single-clicked cell, confirms with Enter or mouse click,
  cancels with Escape, and closes on lost focus;
- keeps the current choice visually highlighted;
- returns the selected cell's value to the caller, with no model edit on Escape.

Reuse the same popup for all three insert paths, with each popup supplying its
own grid entries and preview painters.

## 2. Clef popup (`C`)

Define clef choices matching NWC:

- Left column: Treble, Bass, Percussion, Alto, Tenor;
- Right column: Treble 8va, Bass 8va, Treble 8vb, Bass 8vb.

Each cell renders the clef glyph (using `MusicFont`/`ClefElement` glyph data)
and its NWC-style label, including the 8va/8vb variants (`Treble 8va`,
`Bass 8va`, `Treble 8vb`, `Bass 8vb`). Selecting a cell creates `Clef` with the
corresponding `ClefType` + `ClefOctaveShift`, then inserts it through
`ScoreEditor.insertElement`.

## 3. Key Signature popup (`K`)

Define the 24-key grid matching NWC:

- Major keys: C, G, D, A, E, B, F#, C# / F, Bb, Eb, Ab, Db, Gb, Cb;
- Minor keys: Am, Em, Bm, F#m, C#m, G#m, D#m, A#m / Dm, Gm, Cm, Fm, Bbm,
  Ebm, Abm.

Each cell shows a compact staff/key-signature preview (reusing the existing
glyph-order logic) and label. Selecting a cell builds a `KeySignature` with
the corresponding tonic and accidental map, then inserts it.

## 4. Time Signature popup (`G`)

Define preset grid matching NWC:

- Standard presets: `4/4`, `C`, `6/8`, `2/2`, cut-common `¢`, `9/8`, `3/4`,
  `3/2`, `12/8`, `2/4`, `3/8`, `4/4`;
- a final `…` / `4/4…` cell at the bottom right opens the existing
  `TimeSignatureDialog` for exotic values.

Preset cells render stacked numerator/denominator or
`timeSigCommon`/`timeSigCutCommon` glyphs. Selecting a preset builds
`TimeSignature` with the appropriate `TimeSig` / beats / beat value and inserts
it. The `…` cell launches the standard dialog and inserts its result through
the same path.

## 5. Action and editor wiring

- Keep `ActionId.INSERT_CLEF`, `INSERT_KEY_SIGNATURE`, `INSERT_TIME_SIGNATURE`
  and existing accelerators (`C`, `K`, `G`).
- Update their `ScoreEditor` insert methods to show the popup and insert the
  selected model element; use the same post-insert cursor advance behavior
  already implemented for generic element insertion.
- Leave Properties editing (`Alt+Enter`/`Ctrl+E`) mapped to the full
  `ClefDialog`, `KeySignatureDialog`, and `TimeSignatureDialog`.
- Keep `TimeSignatureDialog` as the fallback path for the `…` popup cell.

## 6. Tests and docs

- Unit tests for clef/key/time grid definitions and resulting model objects.
- Popup keyboard-navigation tests where headless Swing permits (focus movement,
  Enter selection, Escape cancellation).
- Regression: mouse selection and dialog fallback path for time signatures.
- Update the log after implementation and tests pass.

# Confirmed decisions

1. Popup placement: near the mouse pointer, NWC-style, clamped to the screen.
2. Clef popup: glyph + label, with the NWC-style 8va/8vb octave labels.

# Implementation notes and fine tuning

- Popup is anchored to the editor root pane using the mouse pointer coordinates (both X and Y), clamped to the owner bounds.
- Escape and navigation bindings are installed in both focused and focused-window scopes so keyboard dismissal is reliable.
- Hover highlighting repaints only the old/new cells and paint culls cells outside the clip for responsive mouse tracking.
- Clef cells: shared font size matched to the Treble clef; each glyph is centered using its visual bounds.
- Key-signature cells: 24 major/minor keys; previews use Treble stacking for supporting staff and accidentals; the supporting staff width tracks the accidental cluster; C shows a natural accidental in the invisible-notation color; label column is fixed close to the widest cluster with medium-sized labels.
- Time-signature cells: enlarged figures fitted via visual bounds; common and cut-common glyphs; `4/4…` is a single bottom-right button rendering stacked 4/4 glyphs plus ellipsis, and it opens the full dialog.
- Cell sizes/padding were increased to avoid cropped labels and controls.
