---
type: Log
title: "2026-12-31 — Boundary Phase 1: model, parser, mgz"
description: "Added the Boundary model with all six NWC 2.75a styles, nwctxt parsing, mgz round-trip, fixtures, and tests."
---

**Status: PHASE 1 DONE — 2026-12-31**

- Added `nwc.model.Boundary` and `BoundaryStyle` with the verified NWC 2.75a
  tokens: `Collapse`, `EndCollapse`, `Gap`, `NewSystem`, `NewSize`, `Reset`;
  fields `width`, `systemConnections`, `newPage`, `upper`, `lower`, plus common
  visibility/color.
- Implemented `NwcModelBuilder.parseBoundary` using `Style`, `Width`,
  `SystemConnections`, `NewPage`, `Upper`, `Lower`, `parseVisibility`.
- Added `visitBoundary` to `VisitableElementVisitor`; temporary no-ops in
  `NoteEditorBuider` and `ScorePlayerVisitor`.
- Added `type: "boundary"` read/write to `MgzElementCodec`.
- Added trimmed NWC fixture `src/test/resources/nwc/boundary-styles.nwctxt`
  derived from `nocturne05-score.nwctxt`.
- Tests: `TestBoundaryParsing` (all styles, hidden visibility, invalid style)
  and `TestBoundaryMgz` (round-trip). Full `Macchiato-gui` suite passes:
  626 tests, 0 failures.
