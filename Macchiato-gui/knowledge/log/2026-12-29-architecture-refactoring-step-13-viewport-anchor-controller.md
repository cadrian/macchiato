---
type: Log
title: "Architecture refactoring step 13: extract viewport anchor controller"
description: "Status: DONE — 2026-12-29 (ViewportAnchor snapshot/restore, pinned-bar restoration, mouse zoom anchor and cursor-visibility scrolling moved into ViewportAnchorController)"
---

**Status: DONE — 2026-12-29**

# What changed

- Added package-private `ViewportAnchorController` in `gui.editor`.
- Moved `ViewportAnchor`, since moved snapshot/restore logic, pending mouse-zoom
  anchor state, pinned-bar restoration, and
  `ensureCursorAndFocusedStaffVisible` out of `ScoreEditor`.
- `ScoreEditor` delegates `prepareZoom`, layout state snapshot, and layout apply
  viewport restoration to the controller; added package-private
  `getFocusedStaffIndex()` and `getBarsHeaderComponent()` accessors for it.
- Preserved scrolling behavior exactly, including clamp rules, viewport size
  growth, cursor highlight flash, and focused-staff visibility.
- Added `TestViewportAnchorController` covering snapshot/restore, pinned bar
  retention, pending zoom anchor consumption, and cursor visibility.
- Updated `architecture/rendering-pipeline.md` repaint/scrolling and layout
  handoff notes, and `architecture/package-map.md`.

# Verification

- `mvn -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestViewportAnchorController,TestZoomLevels,TestCursorScrolling,TestCursorMouse,TestDirtyScore,TestStaffPlaybackStart test` -> 26 tests, 0 failures.
- `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 426 tests, 0 failures,
  0 errors on rerun (initial run hit the existing transient EDT/layout focus
  race in `TestZoomLevels.noteLayoutIsRecomputedAfterZoomChange`).
- `./bin/export_doc.sh` succeeded.
