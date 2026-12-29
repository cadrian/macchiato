---
type: Log
title: "Selection key performance step 3: update accidental selection edits in place"
description: "Status: DONE — 2026-12-29 (EditAccidentals updates NoteHeadItem/PositionedMusicalElement in place instead of rebuilding the view tree)"
---

**Status: DONE — 2026-12-29**

# What changed

- Added `NoteHeadItem.updateAccidental(Accidental, boolean)` to regenerate the
  accidental/parenthesized glyphs while keeping the existing notehead item and
  all other state (stem, duration, color, grace, ties, lyrics).
- Added `PositionedMusicalElement.invalidateLayout()` to mark cached
  solver/chord layout dirty after in-place item updates.
- Changed `EditAccidentals` from `AbstractRebuildEdit` to an
  `AbstractUndoableEdit` that:
  - updates model accidentals/courtesy values via the replace helpers;
  - resolves target model elements to existing view `NoteHeadItem`s (primary
    and chord secondary voices) and updates them in place;
  - calls `StaffEditor.refresh(null)` once for coalesced relayout;
  - restores model and view values on undo/redo without rebuilding the staff.
- Extended `TestSelectionDurationAccidentalEdits` to verify the same staff/view
  objects and notehead items are retained, in-place glyph/layout output matches
  a fresh rebuild, and undo/removal updates the existing heads.
- Updated `architecture/parsing-pipeline.md` edit-sync matrix and boundaries.

# Verification

- `mvn -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestSelectionDurationAccidentalEdits test` -> 8 tests, 0 failures.
- `mvn -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestNoteEntryButtons,TestRebuildLayoutRequests,TestEditModelSync,TestAttributeMidiRendering test` -> 26 tests, 0 failures.
- Benchmark `sol-score` accidental-toggle: avgAction **16.9ms → 0.49ms**,
  avgTotal **33.1ms → 16.4ms** (remaining time is background layout solve;
  layout requests/edit still 1).
- `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 454 tests, 0 failures, 0 errors.
- `./bin/export_doc.sh` succeeded.
