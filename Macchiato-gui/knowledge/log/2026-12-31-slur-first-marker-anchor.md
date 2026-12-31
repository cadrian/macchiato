---
type: Log
title: "2026-12-31 — First slur marker controls starting arc position"
description: "The source note's slur marker position now adjusts the slur start anchor when it is farther from the note."
---

**Status: DONE — 2026-12-31**

- `drawSlurTies` applies the source note marker position to the slur source
  anchor (only when farther than the automatic clearance).
