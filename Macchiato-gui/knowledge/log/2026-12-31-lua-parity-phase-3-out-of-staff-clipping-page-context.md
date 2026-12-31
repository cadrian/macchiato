---
type: Log
title: "2026-12-31 — Lua parity Phase 3: out-of-staff clipping and page drawing foundation"
description: "Fixed vertical culling and print/PDF system clipping, added vertical draw-extent reporting and dirty-rect coverage, and exposed page-level render context for print drawing."
---

**Status: DONE — 2026-12-31**

Phase 3 of `plans/completed/2026-12-31-lua-scripting-nwc-parity.md`.

- Added vertical draw-extent reporting (`getVerticalDrawExtent`) to
  `MusicalEvent` with conservative defaults, model-position-aware defaults in
  `AbstractMusicalElement`, exact `TextElement` bounds, staff-position-based
  `PositionedMusicalElement` bounds for ledgers/stems/beams/articulations/slurs,
  hairpin bounds, and ending bracket bounds.
- Added `StaffEditor.getVerticalPaintBounds()` and vertical culling in
  `StaffEditor.drawContent` / `ScoreEditor.paintComponent`; `ScoreLayout`
  now reserves top/bottom canvas padding for elements extending outside staff
  bands.
- Updated selection and playback dirty rectangles to include element vertical
  extents (`PlayHighlight.dirtyRectBounds`, `StaffEditor.selectionDirtyRect`).
- Removed the print/PDF system-band clip in `PageRenderer` in favor of full-page
  clipping; added `PageRenderContext` on `ScoreDrawContext` with page/content
  geometry, page/system counters, and mirror-margin state for future page-level
  object drawing and `PageTxt` support.
- Tests added: `TestVerticalClipping` (editor ink above/below staff band and
  clipped-vs-full pixel parity), `TestPrintClipping` (print ink outside old
  system clip + page render context values), and vertical dirty-rect coverage in
  `TestPlayHighlight`.

Verification: `mvn -pl Macchiato-gui test` — 680 tests, 0 failures/errors.
