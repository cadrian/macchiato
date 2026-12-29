---
type: Log
title: "Selection key performance step 4: staff-scoped duration rebuilds"
description: "Status: DONE — 2026-12-29 (EditDuration rebuilds only the affected staff view tree; other staff views, focus/cursor/selection preserved)"
---

**Status: DONE — 2026-12-29**

# What changed

- Extracted single-staff filling in `NoteEditorBuider.fillStaff(index, target)`
  from `fillEditor(score)`.
- Added `ScoreEditor.rebuildStaff(staffIndex)`:
  - replaces only the target `StaffEditor` view tree;
  - preserves other staff `StaffEditor` instances;
  - restores target selection, focused staff, cursor pitch/position;
  - schedules one coalesced layout request.
- Added `AbstractRebuildEdit.rebuildStaff()` helper and switched
  `EditDuration` execute/undo/redo to use it; full `rebuild()` remains for
  structural edits.
- Added focused multi-staff test in `TestSelectionDurationAccidentalEdits`
  verifying other staff views are untouched across duration edit/undo/redo,
  focus/cursor/selection are preserved, and model values restore correctly.
- Updated `architecture/parsing-pipeline.md`,
  `architecture/layout-engine.md`, and `architecture/package-map.md`.

# Verification

- `mvn -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestSelectionDurationAccidentalEdits test` -> 9 tests, 0 failures.
- Benchmark `sol-score` (5 staves): duration-change avgAction
  **12.7ms → 5.3ms**, avgTotal **24.1ms → 18.5ms**; duration-step
  avgAction **14.7ms → 6.7ms**, avgTotal **25.2ms → 22.6ms**; accidental
  action remains ~0.48ms.
- `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 455 tests, 0 failures,
  0 errors.
- `./bin/export_doc.sh` succeeded.
