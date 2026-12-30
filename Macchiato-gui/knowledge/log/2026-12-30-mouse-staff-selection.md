---
type: Log
title: "2026-12-30 — Mouse drag selection on a staff"
description: "Added single-staff click-drag selection of element ranges with no cross-staff selection."
---

**Status: DONE — 2026-12-30**

- `StaffEditor.selectByMouseRange` selects all visible element spans touched by a horizontal drag on one staff (excluding the synthetic start bar).
- `ScoreEditor` tracks mouse press/drag/release in edit mode; dragging uses the initially clicked staff only, while single-click cursor placement is unchanged.
- Added `TestMouseSelection`; `TestMouseSelection` and `TestScoreEditorEditing` pass (22 tests).
