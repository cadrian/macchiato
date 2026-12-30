---
type: Log
title: "2026-12-30 — Printing Phase 2c: system breaking and justification"
description: "Extracted reusable time-slice solver and added SystemBreaker for forced/width system breaks, horizontal justification, beam guards, system-start state, and cross-system arcs."
---

**Status: DONE — 2026-12-30**

Commit message: `Break printed scores into forced and fitted systems`

- Solver extraction:
  - Added `ScoreTimeSolver` in `gui.editor.layout`: builds time slices, grouping, group indent, and runs the existing intra/inter-slice relaxation with the same iteration caps and monotonic constraints.
  - `ScoreLayout` delegates natural/all-slice solving to `ScoreTimeSolver`; editor behavior unchanged.
- System breaker (`gui.print`):
  - `SystemBreaker.breakSystems(view, measureIndex, settings)` runs the natural print-zoom solve, measures natural measure widths from bar-line edges (multi-rest groups use their full element span), and subtracts content margins, left margin, group indent, and staff-label indent from the page content width.
  - Breaks systems on forced `sysBreak` or width overflow; never splits a measure; oversized measures/systems stay together and log warnings; automatic width breaks are suppressed when a beam group spans the boundary.
  - Applies horizontal justification to non-last systems (and the last system when `extendLastSystem` is enabled) using `HorizontalJustifier.distribute`, keeping all natural widths as minimums; last system stays ragged otherwise.
  - Records `SystemBreak` (measure range, ticks, natural/final measure widths, ragged flag, start state), `SystemStartState`/`StaffStartState` (running clef, key signature, time signature per staff plus authored-at-boundary flags), and `CrossSystemArc` entries for slurs/ties crossing systems.
  - Added `HorizontalJustifier` as the reusable additive extra-space distributor; exposed `SlurTieArc.getChainElements()` for cross-system arc collection.
- Tests:
  - New `TestSystemBreaker`: justifier distribution, width breaks + non-last justification/extend-last-system, forced breaks, oversized measures and 60-measure no-hang case, system-start running/authored state (changed and unchanged), beam-across-barline guard, and cross-system slur recording.

Verification: `mvn -pl Macchiato-gui -am test` -> `Tests run: 578, Failures: 0, Errors: 0, Skipped: 0`.
