---
type: Log
title: "Selection key performance step 1: benchmark and request-count baseline"
description: "Status: DONE — 2026-12-29 (diagnostic selection edit benchmark and layout request counter established the rebuild-storm baseline)"
---

**Status: DONE — 2026-12-29**

# What changed

- Added a `layoutRequestCount` to `ScoreEditorLayoutScheduler`, incremented for
  every `computePreferredSize` request (including locked/coalesced requests),
  with package-private `ScoreEditor.getLayoutRequestCount()` /
  `resetLayoutRequestCount()` test hooks.
- Added `TestSelectionEditBenchmark` using `tmp/sol-score.nwctxt` (skipped when
  absent), measuring EDT action time and `awaitLayout` settle time for:
  - selection duration change;
  - selection accidental toggle;
  - selection duration step (`+/-`);
  - a repeated-key burst on a uniform selection.
- The benchmark prints wall-clock timings as diagnostics and reports average
  layout requests per edit; no flaky timing assertions.
- Updated `architecture/layout-engine.md` with the scheduler counter/benchmark
  note.

# Baseline observed (sol-score, 5 edits each)

- duration-change: avgAction=15.2ms avgSettle=19.2ms avgTotal=34.3ms,
  layoutRequests/edit=1075.8.
- accidental-toggle: avgAction=20.8ms avgSettle=20.9ms avgTotal=41.8ms,
  layoutRequests/edit=1793.0.
- duration-step: avgAction=18.2ms avgSettle=20.8ms avgTotal=39.0ms,
  layoutRequests/edit=1793.0.
- repeated-key-burst: avgAction=2.3ms avgSettle=0.8ms avgTotal=3.0ms,
  layoutRequests/edit=286.8.

The very high layout-request counts confirm the expected rebuild-storm hotspot
(each element/property refresh queues a relayout request during full rebuild).

# Verification

- `mvn -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestSelectionEditBenchmark test` -> 1 test, 0 failures.
- `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 451 tests, 0 failures, 0 errors.
- `./bin/export_doc.sh` succeeded.
