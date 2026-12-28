---
type: Investigation Log
title: "Editor Zoom Levels, Ctrl+Wheel and Zoom Dialog"
description: "Implementing NWC-compatible predefined zoom levels, Ctrl+mousewheel zoom, and View > Zoom… dialog."
---

# Implementation

- Added `ZoomLevels`: NWC levels 1..25 (33%, 67%, 100%, 133%, ..., 833%),
  default level 3 = 100%, clamping and labels like `4 (133%)`.
- `ScoreEditor` now tracks `zoomLevel`; Zoom In/Out step one NWC level,
  Reset Zoom returns to level 3, and `applyPageSetupChange()` preserves the
  level relative to the new base zoom.
- Added Ctrl+mousewheel listener on `ScoreEditor`: wheel up/down steps zoom
  and consumes the event; viewport restoration uses the mouse point as the
  zoom anchor. Plain wheel behavior is unchanged.
- Added `EditorZoomDialog` (`Editor Zoom`, `Zoom Level:` combo, OK), opened by
  the new `View > Zoom…` action (`VIEW_ZOOM_DIALOG`).
- Fixed note/stem geometry stale after zoom changes: `PositionedMusicalElement`
  now caches the zoom used for its chord/stem layout and recomputes it when the
  zoom differs.
- Cursor horizontal position is now anchored to the element/insertion slot
  (or bar anchor) rather than a raw pixel X, so zoom relayout keeps the cursor
  on the same musical position instead of drifting. Insertion lookup at
  duplicate positions uses the lower-bound index.
- After zoom relayout, viewport restoration ensures the cursor and its focused
  staff remain visible (minimal horizontal/vertical scroll, clamped to the
  viewport), and flashes the same yellow cursor highlight used for automatic
  cursor scrolling.
- Zoom level is a score property: `ScoreEditor` initializes from
  `PageSetup.zoom` (default 3 when absent), updates `PageSetup.zoom` on every
  zoom change, and records the change as an undoable `EditZoom` so the score is
  dirty and undo/redo restore the saved zoom level. `.mgz` persistence already
  stores `PageSetup.zoom` and now round-trips it; Page Setup edits preserve the
  active zoom level.
- Registered tests in `TestZoomLevels` (including zoom-change layout
  recomputation) and updated action registry coverage.

# Verification

- `mvn -q -pl Macchiato-gui -am test`
- **377 tests, 0 failures, 0 errors.**
