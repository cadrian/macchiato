---
type: Log
title: "Architecture refactoring step 5: positioned-element layout is compute-only"
description: "Status: DONE — 2026-12-29 (removed dead iterative solve loop and ConstraintsSolver API)"
---

**Status: DONE — 2026-12-29**

# What changed

- `PositionedMusicalElementConstraintsSolver` no longer implements
  `ConstraintsSolver` and no longer exposes a dead `solve()` method returning
  `false`; layout is computed deterministically in its constructor via
  `ChordLayout`.
- `PositionedMusicalElement.refreshLayout` now instantiates the layout helper
  once and reads its results directly, removing the unreachable 100-iteration
  loop and `Too many changes` warning.
- Updated `architecture/layout-engine.md`,
  `architecture/rendering-pipeline.md`, and `architecture/package-map.md` to
  describe the compute-only helper.
- No rendered output or feature behavior changed.

# Verification

- `mvn -pl Macchiato-gui -Dtest=TestChordLayout,TestNoteHeadItem,TestBeamStraighter,TestLayoutBenchmark,TestLayoutConstraintConflict test` -> 32 tests, 0 failures.
- `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 416 tests, 0 failures, 0 errors
  (two earlier runs hit the existing transient EDT/layout focus race in
  `TestEditModelSync`/`TestSustainPedalInsert`; both pass standalone and on the
  stable full run).
- `./bin/export_doc.sh` succeeded.
