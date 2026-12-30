---
type: Log
title: "2026-12-30 — Cursor aids Step 1: Show Crosshair toggle"
description: "Added persisted View > Show Crosshair action and cursor-position crosshair rendering."
---

**Status: DONE — 2026-12-30**

- Added `ApplicationOptions.SHOW_CROSSHAIR` default/accessors and persistence through options save.
- Added View > Show Crosshair menu action (`C`), checked-state sync, and startup restore.
- Crosshair is painted at the edit cursor position across the active staff band/score width, using the selection theme color with transparency; hidden in viewer mode and when no active staff.
- Cursor repaint bounds include the crosshair when enabled.
- Verification: `TestApplicationOptions`, `TestNoteEntryShortcuts`, `TestActionRegistry` pass (21 tests).

## Follow-up: crosshair scope

- Crosshair horizontal/vertical guide and repaint bounds are now constrained to the active staff bounds rather than the entire score pane.

## Correction

- Crosshair is intended to span the entire score pane; reverted the staff-bounds restriction so both guide lines extend across the full editor area and repaint the full pane when enabled.
