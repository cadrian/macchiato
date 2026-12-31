---
type: Log
title: "2026-12-31 — Parser tolerates Flow and rest Slur tokens"
description: "Nocturne n°5 nwctxt import no longer stops on stubbed Flow elements or Rest Dur:...Slur tokens."
---

**Status: DONE — 2026-12-31**

- `NwcModelBuilder.parseStaffElement` handles `|Flow|` via a no-op stub (Flow
  remains out of scope, like `Marker`/`User`/`RestChord`).
- `parseDurationSpecials` accepts the `Slur` duration token on rests (`Rest|
  Dur:8th,Slur`) instead of throwing `Invalid value`; notes keep setting their
  slur flag.
- Added `TestFlowParsing`; parsing the full supplied
  `nocturne05-score.nwctxt` now completes (7 staves).
- Full `Macchiato-gui` suite passes.
