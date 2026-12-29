---
type: Log
title: "Reveal and flash cursor pointer on score load"
description: "Score load/restore now preserves the exact saved caret, scrolls it and its focused staff into view after layout, restores NWC Editor metadata, and flash-highlights it."
---

**Status: DONE — 2026-12-29**

# What changed

- `ScoreEditor` now marks a pending pointer reveal on construction and
  `restoreUiState`, retries after layout apply/component resize/addNotify, and
  clears it once revealed.
- `ViewportAnchorController.revealPointer()` scrolls the enclosing viewport so
  the cursor and focused staff are visible, grows the view size when needed,
  and calls `Cursor.flashHighlight(zoom)`.
- `restoreUiState` restores the saved caret with `Cursor.restorePosition` so a
  saved position is preserved exactly across the initial background layout
  instead of snapping to pre-layout element positions.
- `ScoreEditor` construction wraps the initial `NoteEditorBuider.fillEditor`
  pass with `rebuilding = true`, preventing queued `addStaff` focus changes from
  overwriting restored focus/caret after load.
- NWC `.nwctxt` loads now honor model `Editor` metadata (`ActiveStaff` 1-based
  -> focused staff, `CaretIndex` -> clamped view element index, `CaretPos` ->
  vertical pitch) on the initial layout pass, then scroll to and flash the
  pointer there.
- Fixed the bars header regression: `ScoreEditor` now explicitly focuses the
  initial staff before layout so `ScoreEditorBarsHeader.setTimeSlices` sees a
  focused staff, revalidates and repaints the bars header after layout apply,
  and repaints it with editor/focus repaints.
- Added `TestPointerVisibility` covering both Mgz UI-state restore before layout
  and NWC Editor-metadata restore, verifying focused staff, caret position,
  viewport visibility, flash highlight, and bars-header population.
- Updated `architecture/rendering-pipeline.md` and `architecture/package-map.md`.

# Verification

- `mvn -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestPointerVisibility test` -> 2 tests, 0 failures.
- `mvn -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestPointerVisibility,TestViewportAnchorController,TestPlayHighlight test` -> 55 tests, 0 failures.
- `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 436 tests, 0 failures, 0 errors.
- `./bin/export_doc.sh` succeeded.
