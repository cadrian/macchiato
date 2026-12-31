---
type: Log
title: "2026-12-31 — Implement Ctrl-G Go to Bar"
description: "Replaced the Go to Bar stub with a working action that moves the cursor to the requested measure."
---

**Status: DONE — 2026-12-31**

- Added `GotoBarAction` bound to `Ctrl+G` and `ScoreEditor.gotoBar()`.
- Looks up the requested measure in the bars header and places the cursor at
  the measure start; invalid input shows a warning and unknown bars are ignored.
- Added `TestGotoBar`; full suite passes.
