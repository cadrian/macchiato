---
type: Log
title: "Selection key performance step 2: avoid relayout scheduling during bulk rebuild"
description: "Status: DONE — 2026-12-29 (StaffEditor.refresh defers relayout while ScoreEditor is rebuilding; selection edits schedule one final layout)"
---

**Status: DONE — 2026-12-29**

# What changed

- `ScoreEditor.rebuilding` is now visible via package-private
  `isRebuilding()` (and volatile).
- `StaffEditor.refresh(Runnable)` returns immediately while
  `scoreEditor.isRebuilding()` is true, suppressing the per-element/per-property
  `SwingUtilities.invokeLater(computePreferredSize)` storm during initial fill
  and `ScoreEditor.rebuild()`. Normal incremental edits outside rebuild still
  coalesce through the scheduler as before.
- Added `TestRebuildLayoutRequests`:
  - a multi-staff/multi-element `ScoreEditor.rebuild()` schedules exactly one
    layout request;
  - a selection duration edit schedules exactly one layout request.
- Updated `architecture/layout-engine.md` scheduling notes.

# Verification

- `mvn -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestRebuildLayoutRequests test` -> 2 tests, 0 failures.
- Benchmark on `sol-score` (isolated run):
  - duration-change: 24.1ms total, 0.6 requests/edit (was 34.3ms, 1075.8);
  - accidental-toggle: 33.1ms total, 1.0 request/edit (was 41.8ms, 1793.0);
  - duration-step: 25.2ms total, 1.0 request/edit (was 39.0ms, 1793.0);
  - repeated-key burst: 6.0ms/edit, 0.2 requests/edit (was 3.0ms, 286.8).
- `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 452 tests, 0 failures,
  0 errors.
- `./bin/export_doc.sh` succeeded.
