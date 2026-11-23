---
type: Log
title: "MVC model-as-source + .mgz load/save wiring"
description: "Status: DONE — 2026-11-22 (edits, rebuild, load, save, save-as)"
---


**Status: DONE — 2026-11-22** (edits, rebuild, load, save, save-as)

# What changed

- `nwc.model.Score`/`Staff` are now the source of truth for editing:
  - added `Score.getStaves()`, `Staff.getElements/insertElement/removeElement/indexOf`
  - added `VisibleElement.insertPosition/removePosition`
  - added `SoundingElement` tie/accidental/courtesy insert/remove helpers
  - added `Chord.addFirstNote/insertFirstNote/removeFirstNote`
- `ScoreEditor` now keeps a live `Score` (blank one-staff score for new files)
  and rebuilds its view tree after model edits:
  - `ScoreEditor.rebuild()` clears and re-runs `NoteEditorBuider.fillEditor`,
    keeping cursor/pitch/focused staff/selection/viewport anchors.
  - `enterNote`, `enterChord`, `removeLeftElement`, `removeChordNote` mutate
    the model and register undoable model edits that call `rebuild()` on
    undo/redo.
- `ScoreEditor.snapshotUiState()/restoreUiState(...)` persist and restore
  viewer mode, caret, and per-staff selection.
- Load/save wiring:
  - `.mgz` is the default chooser filter, **"Macchiato-gui files"**.
  - `.nwctxt` is a secondary import filter; it is tagged as an nwctxt import
    and **never overwritten** — Save becomes Save As to `.mgz`.
  - `MgzScoreWriter` writes the live model; `MgzScoreReader` loads and restores
    UI state.
- `MainFrame` keeps per-editor `Path`/`nwctxt` metadata and updates tab titles
  after Save As.

# Verification

- New `TestScoreEditorEditing` (2 tests): note insert reflects in model and
  undo/redo track it; remove-left reflects in model.
- `mvn -pl Macchiato-gui test` → `Tests run: 232, Failures: 0, Errors: 0`.

# Remaining

- Full-tree rebuild per edit is O(n); acceptable first, profile later as agreed.
- Other future edit types must follow the same model-mutate-then-rebuild path.