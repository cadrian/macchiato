---
type: Log
title: "Architecture refactoring step 15: extract staff rendering helpers"
description: "Status: DONE — 2026-12-29 (staff geometry/staff-line tiling and clef/key cache moved out of StaffEditor)"
---

**Status: DONE — 2026-12-29**

# What changed

- Added package-private `StaffGeometry` in `gui.editor`:
  - owns group indent/left margin, line count/glyph name, staff center/top/bottom/origin, position Y, element origin Y, lyrics extra height, and clipped staff-line glyph tiling;
  - `StaffEditor` keeps public geometry accessors as delegates and calls the helper for drawing and internal origin calculations.
- Added package-private `StaffClefKeyCache` in `gui.editor`:
  - owns the clef/key change positions and binary search lookup;
  - `StaffEditor` keeps the cache instance and invalidation behavior, delegating current-state lookup to the helper.
- Added package-private `StaffEditor.getProperties()` for the geometry helper.
- Updated `TestStaffReminder` references to the extracted cache helper.
- Preserved paint output, clipping, geometry values, and cache behavior exactly.
- Updated `architecture/rendering-pipeline.md` staff content/overlays and
  `architecture/package-map.md`.

# Verification

- `mvn -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestStaffClipCulling,TestStaffReminder,TestBackgroundPainting,TestStaffLabels test` -> 44 tests, 0 failures.
- `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 427 tests, 0 failures,
  0 errors on rerun (initial run hit the existing transient EDT/layout focus
  race in `TestScoreEditorEditing.armedStemDirectionAppliesToNextEnteredNote`).
- `./bin/export_doc.sh` succeeded.
