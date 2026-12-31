---
type: Log
title: "2026-12-31 — Boundary markers reserve editor layout width"
description: "Boundary elements now have their own editor width and participate in normal layout instead of overlapping notation."
---

**Status: DONE — 2026-12-31**

- `BoundaryElement.getPreferredWidth` now returns the marker width in editor
  mode: a small arrow/paragraph width for most styles and the full gap width
  for `Gap`; viewer/print widths remain zero (gap spacing is handled by print
  layout).
- Removed the `isLayoutEvent() == false` override so boundary markers
  participate in normal editor horizontal layout and no longer overlap other
  elements.
- Marker drawing is centered within the reserved width.
- Updated `TestBoundaryElement`; full suite passes: 636 tests, 0 failures.
