---
type: Log
title: "2026-12-31 — Go to Bar places cursor right of barline"
description: "Ctrl-G target position now uses the next staff position after the measure's bar line."
---

**Status: DONE — 2026-12-31**

- `ScoreEditor.gotoBar` moves to `staff.getNextPosition(barPosition)`.
