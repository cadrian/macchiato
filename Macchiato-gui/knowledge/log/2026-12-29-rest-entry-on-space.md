---
type: Log
title: "Direct rest entry on Space"
description: "Status: DONE — 2026-12-29 (Space enters a rest with current duration/dots without opening RestDialog, cursor advances after it, undo/redo supported)"
---

**Status: DONE — 2026-12-29**

# What changed

- Added `ScoreEditor.enterRest()` (and `insertRest()` no-arg delegates to it)
  matching `enterNote()`: reads `NoteDurationButtons` insertion duration and
  toolbar dot state, inserts a default `Rest` at the cursor, and moves the
  cursor after it without opening a dialog.
- Added `EditAddRest` incremental undo/redo edit: inserts the rest view item
  (`RestItem`) and model `Rest`, shifts following view start times by the
  rest's actual duration (including dots), advances the cursor after insert, and
  restores model/view/cursor on undo.
- Added `StaffEditor.insertNewRest(...)` and generalized
  `undoInsertNewElement(...)` (kept `undoInsertNewNote` wrapper).
- `InsertRestAction` (Space) now calls `ScoreEditor.enterRest()`. `RestDialog`
  remains available for Properties editing.
- Added `TestRestEntry` (2 tests): selected duration + dotted rest entry with
  cursor movement and undo/redo; Space action accelerator/direct insertion.
- Updated shortcut/gap-analysis/architecture docs.

# Verification

- Focused: `TestRestEntry`, `TestEnterNoteAction`, `TestElementInsertEdit` ->
  7 tests, 0 failures.
- Full suite: `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 507 tests,
  0 failures, 0 errors.
- `./bin/export_doc.sh` succeeded.
