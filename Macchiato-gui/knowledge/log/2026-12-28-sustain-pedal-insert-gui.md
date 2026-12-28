---
type: Log
title: "2026-12-28 — Sustain pedal GUI: insert via U with down/released dialog"
description: "Implemented the edit half of sustain pedals: `U` opens a Down/Released dialog and inserts a wide SustainPedal at the cursor with undo, so pedal marks can be placed (not just loaded and played)."
---


**Status: DONE — 2026-12-28**

# Problem

Sustain pedal loading, rendering, and MIDI playback already worked (model
`SustainPedal`, parser `parseSustainPedal`, `SustainPedalElement` SMuFL
`E650`/`E655` glyphs, `ScorePlayerVisitor` CC64). The edit path was missing:
`ActionId.INSERT_SUSTAIN_PEDAL` was a disabled `StubAction` in
`ActionInitializer`. Pedal marks could be opened and played but not placed from
the GUI.

# Behavior implemented

- `U` (mnemonic + accelerator, per existing convention) opens a modal
  `SustainPedalDialog` with a Down / Released radio choice (default Down).
- On OK, a `SustainPedal` is inserted at the cursor:
  - model index = `findInsertionIndex(cursor.position) - 1`, same view→model
    mapping as note insert and special ending;
  - `Status` from the dialog, `Wide = Y` (matches real nwctxt fixtures), and
    `Pos` = the cursor's vertical staff position (NWC caret-style placement).
- Insertion is undoable; the cursor is preserved across `rebuild()`.
- Selecting a pedal and pressing `Ctrl+E` (or `Alt+Enter`, the shared
  `PropertiesAction`) re-opens the dialog pre-set to the current status and
  replaces the mark in place, preserving `Pos`/`Wide`/`Visibility`/`Color`.

# Implementation

- New `gui/dialog/SustainPedalDialog.java` — Down/Released radio + OK/Cancel.
- New `gui/action/InsertSustainPedalAction.java` — `EditorAction`, accelerator
  `U`, calls `ScoreEditor.insertSustainPedal()`.
- `ScoreEditor`: added `insertSustainPedal()` (dialog) and
  `insertSustainPedal(SustainPedal.Status)` (dialog-free core, testable).
- New `gui/editor/EditSustainPedal.java` — model insert/replace + `rebuild()`
  undoable edit (mirrors `EditSpecialEnding`).
- `SustainPedalElement` keeps its model `SustainPedal` (via `getModelPedal()`)
  so the properties path can resolve the model index, matching
  `EndingElement.getModelEnding()`.
- `ScoreEditor.editSustainPedal(element, status)` is the dialog-free core used by
  `editSelectedElementProperties()` and tests.
- `ActionInitializer`: replaced the `INSERT_SUSTAIN_PEDAL` stub with the action.
- Removed the dead, broken `ScoreEditor.modelEdit` helper: it applied fresh
  edits via `redo()`, which throws `CannotRedoException` on a fresh
  `AbstractUndoableEdit` (`hasBeenDone` defaults to `true`), so it could never
  have worked.

# Tests

- New `TestSustainPedalInsert`: Down insert before first element (model index,
  status, wide, position, view `SustainPedalElement`), undo/redo, Released
  status preservation, and `Ctrl+E`-style in-place status edit with undo/redo.
- `mvn -pl Macchiato-gui test`: 255 tests, 0 failures.

# Docs

- Corrected stale "Stub / not rendered" references for `SustainPedal` in
  `nwc/objects.md`, `nwc/file-formats.md`, and added the missing row to
  `context/gap-analysis.md`.

# Notes

- NWC's official Keyboard Guide PDF is not in the repo; `knowledge/nwc/`
  documents no single-key pedal shortcut (pedal is menu/MIDI-control inserted
  there). `U` is the project's existing placeholder convention, kept as
  requested. The live NWC site shortcut, if any, was not verifiable offline.