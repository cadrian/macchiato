---
type: Log
title: "2026-12-31 — Boundary Phase 2: editor markers and editing UI"
description: "Added the edit-only Boundary marker element, style-specific marker drawing, Boundary Dialog, and insert/edit action wiring."
---

**Status: PHASE 2 DONE — 2026-12-31**

- Added `gui.editor.element.BoundaryElement`: zero-width non-layout marker
  (`isLayoutEvent() == false`) so it never affects the horizontal solver; paints
  edit-only markers in hidden-notation color and is suppressed in viewer/print
  modes.
- Marker visuals: inward/outward double vertical arrows for `Collapse` /
  `EndCollapse`; outward arrows elongated by the `NewSize` offset (or staff
  defaults for `Reset`); staff-line hole plus invisible ruler for `Gap`;
  invisible `¶` for `NewSystem`.
- Added `BoundaryStyle` display labels and `BoundaryDialog` (style, gap width,
  system connections, new page, upper/lower, visibility).
- Replaced the `INSERT_BOUNDARY_CHANGE` stub with `InsertBoundaryAction`;
  `ScoreEditor.insertBoundary()` inserts through the dialog, and
  `createElementDialog` edits existing boundaries through the same dialog.
- `MusicalEvent.isLayoutEvent()` skips boundary markers in solver constraints
  and `TimeSlice` width calculations; `MusicalEventVisitor.visitBoundaryElement`
  wired through solver/header visitors.
- Tests: `TestBoundaryElement` (no layout shift, all markers paint in editor
  and hide in viewer mode, insert/replace) and `BoundaryDialog` coverage in
  `TestDialogPanels`. Full suite: 631 tests, 0 failures.
