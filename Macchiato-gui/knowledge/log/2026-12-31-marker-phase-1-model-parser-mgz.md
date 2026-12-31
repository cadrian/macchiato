---
type: Log
title: "2026-12-31 — Marker Phase 1: model, parser, mgz"
description: "Added Marker model with Articulation/Slur/Triplet targets, nwctxt parsing, mgz round-trip, fixtures, and tests."
---

**Status: PHASE 1 DONE — 2026-12-31**

- Added `Marker` + `MarkerTarget` (`Articulation`, `Slur`, `Triplet`), with
  default target `Articulation` and visible-element position/visibility/color.
- Implemented `NwcModelBuilder.parseMarker`: parses comma-separated `Target`
  list, `Pos`, and common visibility/color through `parseVisibility`.
- Added `.mgz` write/read for `type: "marker"` with target array.
- Added `visitMarker` visitor and temporary no-ops in `NoteEditorBuider` and
  `ScorePlayerVisitor`.
- Fixture `nwc/marker-targets.nwctxt`; tests `TestMarkerParsing` and
  `TestMarkerMgz`.
- Full suite passes: 646 tests.
