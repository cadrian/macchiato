---
type: Log
title: "2026-12-31 — Large cursor jumps keep cursor out of the right third"
description: "Cursor scrolling now positions far jumps at the left sixth instead of leaving the cursor against the right edge."
---

**Status: DONE — 2026-12-31**

- `Cursor.scrollViewportEarly` handles far jumps beyond the viewport by
  placing the cursor near the left sixth; incremental moves still use the
  existing one-third jump rule.
