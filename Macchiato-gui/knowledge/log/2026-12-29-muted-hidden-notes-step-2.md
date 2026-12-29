---
type: Log
title: "Muted/hidden notes step 2: complete Visibility/Hidden behavior"
description: "Status: DONE — 2026-12-29 (VisibilityResolver covers all modes; editor hidden color/selectability, viewer omission/zero width, notehead override fix, visible-member beam/tuplet rendering)"
---

**Status: DONE — 2026-12-29**

# What changed

- Added public pure `VisibilityResolver` (`Context(viewerMode, staffIndex,
  staffCount)`):
  - `NEVER` never print-visible; `TOP_STAFF` only staff index 0;
    `SINGLE_STAFF_PRINTS` when `staffCount == 1`;
    `MULTI_STAFF_PRINTS` when `staffCount > 1`; `DEFAULT`/`ALWAYS` visible;
  - editor mode always paintable (hidden/conditional items get hidden styling);
    viewer/print mode paints only print-visible items.
- `AbstractMusicalElement` now provides context-aware `isVisible(viewerMode)`,
  `isPrintVisible(viewerMode)`, `getColor()` hidden-style resolution (with
  null-staff guard), and `StaffEditor.isViewerMode()`.
- All element `draw`/`getPreferredWidth` paths use explicit viewer-mode
  visibility: editor keeps hidden items laid out/selectable; viewer omits them
  and returns zero preferred width.
- `NoteHeadItem` accepts parent-color authority so hidden styling overrides
  per-notehead custom colors in editor mode; hidden items remain audible in
  playback.
- `PositionedMusicalElement` counts only visible beam-group members in viewer
  mode and draws tuplet brackets on the last visible group member, so hidden
  members do not break beam/tuplet rendering.
- Added `TestVisibility` (5 tests): resolver table, editor hidden color/notehead
  override/viewer omission, print-mode variants, hidden timeless width collapse,
  mixed hidden beam/tuplet viewer drawing.
- Updated `architecture/rendering-pipeline.md`, `architecture/package-map.md`,
  `context/gap-analysis.md` (Hidden notes/items ✅, Notes & Rests 12/15 = 80%),
  moved the plan to `plans/completed/` with Outcome; updated `_index.md`.

# Verification

- Focused: `TestVisibility` -> 5 tests, 0 failures.
- Full suite: `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 520 tests,
  0 failures, 0 errors.
- `./bin/export_doc.sh` succeeded.
