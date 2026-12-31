---
type: Log
title: "2026-12-31 — Marker defaults to all targets and adjusts slur distance"
description: "Unqualified markers now apply to articulation, slur, and triplet; slur marker positions can push slurs farther but never nearer."
---

**Status: DONE — 2026-12-31**

- `Marker` default target set is now all three targets when `Target` is
  omitted, matching NWC marker behavior; explicit `Target:Articulation` still
  restricts.
- Slur rendering adds the first-note marker position as a one-sided curve
  constraint: it can push the slur farther from the note, while a nearer
  position is ignored by the existing min/max curve solver.
- Removed marker binding on rests so pending markers reach the next note/chord.
- Full suite passes.
