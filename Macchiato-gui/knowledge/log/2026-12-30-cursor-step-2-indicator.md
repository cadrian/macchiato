---
type: Log
title: "2026-12-30 — Cursor aids Step 2: ledger position indicator"
description: "Added active-staff left-margin position indicator with ledger lines driven by the cursor pitch."
---

**Status: DONE — 2026-12-30**

- Added `ScoreEditor.drawPositionIndicator` and `positionIndicatorBounds`: draws a compact notehead at the cursor staff position in the active staff left margin, with ledger lines above/below the staff; hidden in viewer mode.
- Cursor repaint bounds include the indicator so pitch/focus changes repaint correctly.
- Added `TestPositionIndicator`; focused tests pass.
