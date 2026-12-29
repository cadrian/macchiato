---
type: Log
title: "Architecture refactoring step 12: extract ScoreEditor layout scheduler"
description: "Status: DONE — 2026-12-29 (layout executor, coalescing flags, computePreferredSize, warm-up and compute lock moved into ScoreEditorLayoutScheduler)"
---

**Status: DONE — 2026-12-29**

# What changed

- Added package-private `ScoreEditorLayoutScheduler` in `gui.editor`.
- Moved the daemon `LAYOUT_EXECUTOR`, `layoutRunning` / `layoutDirty` /
  `computingPreferredSize` / compute-lock flags, `computePreferredSize`,
  `awaitLayout`, `warmUpLayout`, and compute lock/unlock coordination into the
  scheduler.
- `ScoreEditor` keeps thin delegating methods and exposes package-private EDT
  hooks for the scheduler: `snapshotLayoutState`, `createLayout`, and
  `applyLayoutResult`.
- Preserved EDT/background behavior, stale zoom/viewer-mode result discarding,
  viewport anchor restoration, and the `layout EDT dispatch=... worker=... EDT
  apply=...` timing log.
- Added `TestLayoutScheduler` covering lock-deferred relayout and worker
  warm-up settlement.
- Updated `architecture/overview.md` threading, `architecture/rendering-pipeline.md`
  layout/paint handoff, and `architecture/package-map.md`.

# Verification

- `mvn -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestLayoutScheduler,TestZoomLevels,TestDirtyScore test` -> 13 tests, 0 failures.
- `mvn -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestDirtyScore,TestZoomLevels,TestScoreEditorEditing,TestNoteInsert,TestStaffPropertiesEdit test` -> 39 tests, 0 failures.
- `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 425 tests, 0 failures, 0 errors.
- `./bin/export_doc.sh` succeeded.
