---
type: Log
title: "2026-12-31 — Flow Phase 1: model, parser, mgz"
description: "Added Flow model with all ten NWC styles, nwctxt parsing, mgz round-trip, fixtures, and tests."
---

**Status: PHASE 1 DONE — 2026-12-31**

- Added `Flow` and `FlowStyle` with exact tokens `Coda`, `Segno`, `Fine`,
  `ToCoda`, `DaCapo`, `DCalCoda`, `DCalFine`, `DalSegno`, `DSalCoda`,
  `DSalFine`; justify/position/visibility/color/wide.
- Implemented `parseFlow` and `.mgz` `type: "flow"` round-trip.
- Added visitor no-ops in builder/player.
- Added `flow-styles.nwctxt` fixture and `TestFlowParsing`/`TestFlowMgz`.
- Full suite passes.
