---
type: Log
title: "Architecture refactoring step 7: name inter-slice monotonic spacing threshold"
description: "Status: DONE — 2026-12-29 (replace magic 0.5 spacing epsilon with named constant and regression test)"
---

**Status: DONE — 2026-12-29**

# What changed

- Replaced the raw `> 0.5` threshold in
  `TimeSlicesConstraintLayout.setNextSlicePosition` with named constant
  `MONOTONIC_SPACING_EPSILON = 0.5`.
- Added `TestTimeSlicesMonotonicSpacing`: uneven multi-staff (dense eighths vs
  sparse halves) layout must be strictly increasing per staff and identical
  across repeated layout passes.
- Updated `architecture/layout-engine.md` inter-slice monotonicity section.
- Existing layout behavior unchanged.

# Verification

- `mvn -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestTimeSlicesMonotonicSpacing,TestLayoutConstraintConflict,TestPositionedElementSpacing,TestStaffGrouping test` -> 19 tests, 0 failures.
- `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 420 tests, 0 failures, 0 errors.
- `./bin/export_doc.sh` succeeded.
