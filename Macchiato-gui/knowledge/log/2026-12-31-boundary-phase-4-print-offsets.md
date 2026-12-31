---
type: Log
title: "2026-12-31 — Boundary Phase 4: printed staff boundary offsets"
description: "NewSize/Reset Boundary instructions now size printed staff bands per system."
---

**Status: PHASE 4 DONE — 2026-12-31**

- `PrintBoundaries` collects visible `NewSize`/`Reset` instructions per staff and
  computes per-system effective upper/lower boundary offsets (maximum active
  value since reset; reset restores staff defaults).
- `ScoreLayout.computeStaffHeight` has a boundary-override overload.
- `PageComposer` uses per-system offsets for printed staff bands, stores them
  in `PrintStaffLayout`, and `StaffEditor` supports print-only boundary
  overrides consumed by `StaffGeometry`/`PageRenderer`.
- `PageRenderer` applies each system's offsets before painting.
- Tests in `TestBoundaryPrint` cover band expansion, reset, and hidden change.
  Full suite: 638 tests, 0 failures.
