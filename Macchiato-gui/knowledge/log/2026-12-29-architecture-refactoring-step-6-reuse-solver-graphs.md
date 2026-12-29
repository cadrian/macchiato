---
type: Log
title: "Architecture refactoring step 6: reuse layout solver graphs across passes"
description: "Status: DONE — 2026-12-29 (build per-slice solver graphs once and reset state per outer pass)"
---

**Status: DONE — 2026-12-29**

# What changed

- `ScoreLayout.solve` now builds one `MusicalEventsConstraintsSolver` and one
  `TimeSlicesConstraintsSolver` per time slice before the outer relaxation loop
  and reuses them across outer passes instead of reallocating constraint graphs
  inside every iteration.
- `MusicalEventsConstraintsSolver.reset()` restores node positions from current
  event/slice positions and clears shared group maxima before each pass.
- `TimeSlicesConstraintsSolver.reset()` syncs node positions from current slice
  positions before each pass.
- Extracted shared convergence handling into `solveSlice(...)` and named
  constants `SLICE_SOLVER_MAX_ITERATIONS = 200` and `OUTER_SOLVER_MARGIN = 1`.
- Updated `architecture/layout-engine.md` relaxation pipeline, solver lifecycle,
  and guards.
- No layout geometry or feature behavior changed.

# Verification

- `mvn -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestLayoutConstraintConflict,TestLayoutBenchmark,TestChordLayout,TestNoteHeadItem,TestStaffGrouping test` -> 37 tests, 0 failures.
- `TestLayoutBenchmark` relayout average: build ~1.07ms, solve ~9.14ms, total ~10.33ms.
- `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 416 tests, 0 failures, 0 errors.
- `./bin/export_doc.sh` succeeded.
