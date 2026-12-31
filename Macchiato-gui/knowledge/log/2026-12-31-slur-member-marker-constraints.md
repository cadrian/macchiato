---
type: Log
title: "2026-12-31 — All slur member markers shape the slur curve"
description: "Slur rendering now applies position constraints from every member note's slur marker, not only the first note's marker."
---

**Status: DONE — 2026-12-31**

- `drawSlurTies` adds a curve constraint for every chain element carrying a
  visible slur marker; nearer positions remain ignored by the min/max curve
  solver and farther positions shape the arc.
