---
type: Log
title: "2026-12-31 — Boundary Phase 5: collapsible printed staff sections"
description: "Collapse/EndCollapse instructions now drive per-system printed staff subsets through layout, bands, grouping, labels, and rendering."
---

**Status: PHASE 5 DONE — 2026-12-31**

- `PrintBoundaries` tracks visible `Collapse`/`EndCollapse` instructions per
  staff and computes the included staff list for each system; a leading
  `Collapse` hides the staff until the first `EndCollapse` (or forever when
  absent).
- `PagedScoreLayout` builds time slices and synthetic system-start state only
  for included staves, skips systems with no included staves, and filters
  staff gaps to included staves.
- `PagedSystem` carries its per-system staff list.
- `PageComposer` computes bands, offsets, and staff labels per system subset;
  `PageRenderer` recomputes grouping per system and renders only that subset.
- `BoundaryElement.isLayoutEvent` stays false in print mode so markers do not
  perturb printed time-slice alignment.
- Tests added in `TestBoundaryPrint` for leading collapse, collapse/end-collapse
  across systems, full-score collapse, and empty-system omission. Full suite:
  641 tests, 0 failures.
