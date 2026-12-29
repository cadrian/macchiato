---
type: Log
title: "Architecture refactoring step 1: edit-sync characterization tests"
description: "Status: DONE — 2026-12-29 (test-only safety net and architecture boundary docs)"
---

**Status: DONE — 2026-12-29**

# What changed

- Added `TestEditModelSync` with six characterization tests covering model and
  view synchronization across execute, undo, and redo:
  - incremental add/remove paths: `EditAddNote`, `EditRemoveElement`;
  - model-mutate-then-rebuild paths: `EditDots`, `EditArticulation`;
  - structural rebuild paths: `EditElement` insert, `EditStaff` append.
- View assertions include element counts, restored view/model links, rebuilt
  notehead duration, painted articulation pixels, rest view state, and
  staff-model links.
- Updated `architecture/parsing-pipeline.md` with the protected edit-sync
  contract and the current incremental versus full-rebuild class boundaries.
- No production code or feature behavior changed.

# Verification

- `mvn -pl Macchiato-gui -Dtest=TestEditModelSync test` -> 6 tests, 0 failures.
- `mvn -pl Macchiato-gui test` -> 408 tests, 0 failures, 0 errors.
- `./bin/export_doc.sh` succeeded.
