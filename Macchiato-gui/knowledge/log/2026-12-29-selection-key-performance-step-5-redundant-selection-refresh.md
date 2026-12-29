---
type: Log
title: "Selection key performance step 5: remove redundant selection refresh work"
description: "Status: DONE — 2026-12-29 (single selection notification per duration rebuild, no duplicate note-entry refresh)"
---

**Status: DONE — 2026-12-29**

# What changed

- Added `StaffEditor.restoreSelectionSilently(anchor, end)` and used it in
  `ScoreEditor.rebuildStaff`; `AbstractRebuildEdit.rebuildStaff` still performs
  one normal `restoreSelection`, so each duration edit/undo/redo fires exactly
  one selection change, repaint and toolbar refresh instead of two.
- Removed the duplicate `refreshNoteEntryButtonState()` call in
  `ScoreEditor.selectDuration`/`stepSelectedDuration` when the selection edit
  already notified `selectionChanged`; no-op/default paths still refresh.
- Removed note-entry button refresh from `MainFrame.refreshEditorControls`
  because `ScoreEditor.selectionChanged()` already refreshes it before
  selection listeners run; tab switches still explicitly refresh note-entry
  controls.
- Added `TestSelectionDurationAccidentalEdits.durationEditFiresSingleSelectionChange`
  (edit/undo/redo each fire exactly one selection change).
- Updated `architecture/selection-model.md`.

# Verification

- Focused tests -> 16 tests, 0 failures.
- Benchmark `sol-score` (5 staves):
  - duration-change avgAction **5.3ms → 4.4ms**, avgTotal **18.5ms → 15.4ms**
  - duration-step avgAction **6.7ms → 5.0ms**, avgTotal **22.6ms → 17.1ms**
  - accidental-toggle avgAction **0.48ms → 0.43ms**, avgTotal **19.2ms → 16.5ms**
  - repeated-key-burst avgAction **0.84ms → 0.75ms**, avgTotal **1.66ms → 1.30ms**
- `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 456 tests, 0 failures,
  0 errors.
- `./bin/export_doc.sh` succeeded.

# Remaining measured cost

After these cuts the residual per-key cost is the single-staff view rebuild
(`NoteEditorBuider.fillStaff`) plus the coalesced background layout solve;
accidental edits stay sub-millisecond in action and are dominated by the
background layout pass. No risky debounce or undo-granularity change was
introduced.
