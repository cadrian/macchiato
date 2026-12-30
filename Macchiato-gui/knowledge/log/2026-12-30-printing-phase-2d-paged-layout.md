---
type: Log
title: "2026-12-30 — Printing Phase 2d: per-system paged layout"
description: "Added per-system constraint solving and post-solve horizontal justification on filtered system time slices, reusing the extracted solver core."
---

**Status: DONE — 2026-12-30**

Commit message: `Solve paged systems with existing layout constraints`

- Solver reuse:
  - `ScoreTimeSolver` now exposes `buildTimeMap(staves, viewerMode, zoom, predicate)` with the same adjacent-element `next` edge construction, and `solveSlices(slices, startX, viewerMode, zoom)` using the existing intra/inter-slice relaxation, monotonic spacing, and iteration caps.
  - Editor full-score solving delegates to the same `solveSlices` path with its existing indentation.
- Paged layout (`gui.print`):
  - Added `PagedScoreLayout.layout(view, measureIndex, settings)` and overload accepting a `SystemBreaker.Result`.
  - Builds per-system time slices from events owned by that system's measure range; boundary `BarElement`/`MultiBarRestEndElement` events stay with the previous system while clef/key/time/note events at the boundary start the next system, preventing shared event positions between systems.
  - Solves each system with the existing constraint solver at local origin 0, then applies horizontal justification only to non-ragged systems by distributing extra width across time-slice gaps and shifting later slices; natural spacing remains the minimum.
  - Computes content width including lyric right extent.
  - Added `PagedSystem` (break info, time slices, natural width, final width) and `Result` (systems plus `SystemBreaker.Result`).
- Tests:
  - New `TestPagedScoreLayout`: per-element position parity with editor layout for single-staff and two-staff grouped scores, width-based system justification plus ragged/extended last system, boundary event ownership between systems, and same-time bar alignment across staves.

Verification: `mvn -pl Macchiato-gui -am test` -> `Tests run: 582, Failures: 0, Errors: 0, Skipped: 0`.
(One earlier full run had a transient `TestSustainPedalInsert` EDT `InvocationTargetException`; the test passed in isolation and on rerun.)
