---
type: Log
title: "2026-12-30 — Notes toolbar Step 1: item color selector"
description: "Added Notes toolbar item-color selector with selection editing, entry default, and undo/redo."
---

**Status: DONE — 2026-12-30**

- Added `ItemColorCombo` toolbar selector (Default + Highlight 1–7) and `ToolBarActions.getItemColor/setItemColor`.
- Added `EditColor` targeted undoable edit and `ScoreEditor.changeColorOnSelection`, `selectedUniformColorOrNull`, `areSelectedColorsUniform`.
- Applied entry item color to new notes/chords/rests; updated toolbar state on selection/entry changes.
- Added `TestItemColor`; focused tests pass (7).

## Follow-up: compact color combo

- Item color toolbar combo now shows only the color swatch (no text label) and uses a 44px compact width.
- Further compacted item color combo to 30px width with 12px swatch and minimal horizontal padding.

## Rework: popup color button

- Replaced the combo with a compact 26px dashed-rectangle toolbar button that opens a popup menu of Default plus Highlight 1–7, each item showing the colored square and label.
