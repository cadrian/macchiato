---
type: Log
title: "2026-12-31 — Flow Phase 4: playback navigation"
description: "Added flow-aware playback segment planning for Segno/Coda/ToCoda/D.C./D.S./Fine and wired it into sequencing."
---

**Status: PHASE 4 DONE — 2026-12-31**

- Added `FlowPlaybackPlanner`: derives playback segments from the first staff
  carrying Flow instructions, handles D.C./D.S. redirects, To Coda, Fine,
  Segno/Coda targets, bounded loop guard, and expands staff playback timelines.
- Wired `PlayerSequencerImpl` to use the expanded timeline.
- Added `TestFlowPlayback` for D.S. al Coda.
