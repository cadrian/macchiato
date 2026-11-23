---
type: Log
title: "2026-08-29 — Performance Optimization Plan (partial)"
description: "Caching computeMaxWidth/computeMinWidth in TimeSlice, optimizing constraint creation in MusicalEventsConstraintsSolver, and general solver optimizations."
---


# Scope
Caching `computeMaxWidth`/`computeMinWidth` in `TimeSlice`, optimizing constraint creation in `MusicalEventsConstraintsSolver`, and general solver optimizations.

# Status
Design documented; implementation deferred — no performance bottleneck reported yet. Key insight: `TimeSlice.computeMaxWidth()` recalculates every call; caching with invalidation on layout change would reduce repeated work.

# Files touched (design only)
- `ScoreLayout.java`, `TimeSlice.java`, `MusicalEventsConstraintsSolver.java` — no changes applied yet.

---
