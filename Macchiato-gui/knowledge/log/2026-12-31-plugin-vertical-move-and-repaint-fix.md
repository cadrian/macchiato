---
type: Log
title: "2026-12-31 — Plugin vertical move and rebuild repaint fix"
description: "Fixed plugin Pos movement being cancelled by top padding, avoided painting unlaid-out rebuilt staves, and made ScoreFonts cache thread-safe."
---

**Status: DONE — 2026-12-31**

- Root cause of Ctrl+Shift+Up/Down not moving the plugin: `UserObjectElement.getVerticalDrawExtent` used an 8×zoom pad, so the plugin's extent controlled the global top padding; moving `Pos` changed `topPad` by the same amount and shifted the whole staff, cancelling the visual movement. Reduced the symbol extent pad to 2×zoom so normal `Pos` changes move the plugin without reflowing the staff.
- Also fixed the garbled repaint during selection movement:
  - `ScoreEditor.rebuild` now sets focused staff directly without repainting unlaid-out (height 0) staves, and suppresses cursor/selection repaints while a rebuild layout is pending.
  - Layout scheduler now snapshots the staff list and `layoutGeneration` on EDT, discards stale layout results, catches worker solve failures instead of wedging `layoutRunning`, and keeps the pre-rebuild viewport anchor.
  - `ScoreFonts.cache` is a `ConcurrentHashMap` (worker layout and EDT both resolve fonts; a plain `HashMap` caused `ConcurrentModificationException` in worker layout, leaving the score unlaid out/garbled).
- Added regression coverage for Ctrl+Shift+Up via the editor key binding: moving a plugin changes `Pos` by ±1 and shifts its visual anchor by one staff position while staff Y stays unchanged; full suite 705 tests pass.

Verification: `mvn -pl Macchiato-gui test` — 705 tests, 0 failures/errors.
