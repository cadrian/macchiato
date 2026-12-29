---
type: Log
title: "Architecture refactoring step 3: incremental articulation view sync"
description: "Status: DONE — 2026-12-29 (articulation edits update view in place, no full rebuild)"
---

**Status: DONE — 2026-12-29**

# What changed

- Added package-private `StaffEditor.findViewElement(VisibleElement)` to
  resolve a model element to its backed view element, skipping the synthetic
  start bar.
- Changed `EditArticulation` from `AbstractRebuildEdit` to an incremental
  `AbstractUndoableEdit`: after model mutation it resolves each selected
  sounding element's `PositionedMusicalElement` and updates articulations via
  `setArticulations(element.getArticulations())`, then refreshes the staff
  instead of rebuilding the whole view tree.
- Removed the now-unused `ScoreEditor` constructor parameter from
  `EditArticulation` and updated the single call site.
- Updated `TestEditModelSync` to assert the view element identity is preserved
  across articulation execute/undo/redo and that selection remains intact.
- Updated `architecture/parsing-pipeline.md` and
  `architecture/package-map.md` for the new incremental boundary and lookup
  helper.
- No production feature or user-visible behavior change.

# Verification

- `mvn -pl Macchiato-gui -Dtest=TestEditModelSync,TestScoreEditorEditing test` -> 27 tests, 0 failures.
- `mvn -pl Macchiato-gui test` -> 408 tests, 0 failures, 0 errors.
- `./bin/export_doc.sh` succeeded.
