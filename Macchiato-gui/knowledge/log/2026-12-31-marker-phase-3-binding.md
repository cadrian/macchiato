---
type: Log
title: "2026-12-31 — Marker Phase 3: binding to following elements"
description: "NoteEditorBuider now binds pending articulation/slur/triplet markers to the next positioned note, chord, or rest."
---

**Status: PHASE 3 DONE — 2026-12-31**

- Added marker binding fields/getters on `PositionedMusicalElement` for
  articulation, slur, and triplet markers.
- `NoteEditorBuider` tracks pending markers per target in staff order and
  consumes them on the next note/chord/rest without changing timing or layout.
- Added `markerBindsToFollowingNote` test.
- Full suite passes: 649 tests.
