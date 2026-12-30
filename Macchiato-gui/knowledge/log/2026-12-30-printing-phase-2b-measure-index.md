---
type: Log
title: "2026-12-30 — Printing Phase 2b: measure indexing and shared measure counter"
description: "Added shared MeasureCounter and print MeasureIndex for measure boundaries, numbering, forced breaks, and multi-rest grouping; wired editor bars header to the same counter."
---

**Status: DONE — 2026-12-30**

Commit message: `Index measures for print numbering and breaks`

- Shared numbering:
  - Added `MeasureCounter` in `gui.editor`: starts at `PageSetup.startingBar` (`0` supports pickup measure numbering), allocates sequential numbers, returns `NUMBER_NONE` and does not advance for `excludeFromBarCount` bars.
  - `PageSetup.startingBar` now defaults to `1` (explicit `0` is pickup numbering).
  - `ScoreEditorBarsHeader` now stores each bar's model element and computes visible bar numbers with `MeasureCounter`, skipping excluded bars. Added package-private `getBarNumbers()` for tests.
- Print measure index (`gui.print`):
  - Added `Measure`: index, start/end ticks, representative bar model element, measure number, excluded flag, forced system break, optional `MultiRestGroup`.
  - Added `MultiRestGroup`: group id, tick span, `MultiRestBar`, first measure index, measure count.
  - Added `MeasureIndex.build(PrintView)` / `build(PrintView, startingBar)`: collects bar-line boundaries and multi-rest spans from the printed visible staves; expands multi-rest groups into consecutive measures; derives bar/exclude info from the topmost staff that provides a bar; forced system break comes from the top printed staff only; closing bars supply missing end boundaries; hidden staves are ignored by construction.
- Tests:
  - New `TestMeasureIndex`: starting measure (`1` and `5`), excluded bars skipping numbering, pickup measure at `0`, top-staff-only forced break, hidden-staff barline exclusion, multi-measure-rest grouping/ticks/numbering.
  - New `TestMeasureCounter`: counter behavior including negative start flattening, editor bars header excluded-bar numbering, and starting measure `0`.

Verification: `mvn -pl Macchiato-gui -am test` -> `Tests run: 571, Failures: 0, Errors: 0, Skipped: 0`.
