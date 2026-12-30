---
type: Log
title: "2026-12-30 — Cursor aids Step 2: ledger position indicator"
description: "Added active-staff left-margin position indicator with ledger lines driven by the cursor pitch."
---

**Status: DONE — 2026-12-30**

- Added `ScoreEditor.drawPositionIndicator` and `positionIndicatorBounds`: draws a compact notehead at the cursor staff position in the active staff left margin, with ledger lines above/below the staff; hidden in viewer mode.
- Cursor repaint bounds include the indicator so pitch/focus changes repaint correctly.
- Added `TestPositionIndicator`; focused tests pass.

## Follow-up: visible margin anchoring

- Anchored the position indicator and its repaint bounds to the visible viewport left margin so it stays visible when the score is scrolled horizontally; verified rendering pixels in `TestPositionIndicator`.

## Follow-up: overlay redraw and dedicated color

- Moved position indicator and crosshair painting into `paintReminderOverlay` so they redraw on horizontal/vertical scroll.
- Added `ThemeColor.CURSOR_GUIDE` with light/dark defaults and used it for both the position indicator and crosshair.

## Follow-up: transparency and crosshair thickness

- Position indicator now uses 55% opaque cursor-guide color; crosshair uses 150/255 alpha and a 1.6px stroke so the staff remains visible.
