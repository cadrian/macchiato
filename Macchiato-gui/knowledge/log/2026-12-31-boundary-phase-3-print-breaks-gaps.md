---
type: Log
title: "2026-12-31 — Boundary Phase 3: print forced breaks and staff gaps"
description: "Printed layout now honors Boundary NewSystem/NewPage instructions and gap widths while preserving cross-staff alignment."
---

**Status: PHASE 3 DONE — 2026-12-31**

- Added `PrintBoundaries`: projects visible Boundary instructions from the
  print view into top-staff forced-system/page ticks and per-staff gap widths.
- `MeasureIndex` now records `forcedSystemBreak` from top-staff `NewSystem`
  boundaries and `forcedPageBreak` from `NewPage:Y` instructions; hidden
  boundaries are ignored via print visibility.
- `SystemBreaker` includes shared gap widths in natural measure widths and
  carries `startNewPage` on `SystemBreak`.
- `PagedScoreLayout` reserves gap widths in the shared time-slice spacing so
  simultaneous events on every staff stay aligned and all following slices
  shift together; stores `PrintStaffGap` spans on `PagedSystem`.
- `PageComposer` starts a new page for `startNewPage` systems.
- `PageRenderer` punches the gap hole out of the affected staff's lines.
- Tests: `TestBoundaryPrint` (forced system/page breaks, hidden boundary,
  multi-staff gap alignment and extra width). Full suite: 636 tests, 0 failures.
