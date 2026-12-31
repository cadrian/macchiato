---
type: Log
title: "2026-12-31 — Full-measure rest spans the bar in non-4/4 time"
description: "Plain whole rests now use the current time signature's bar length in editor layout and playback."
---

**Status: DONE — 2026-12-31**

- Added `DurationTiming.isFullMeasureRest`, `fullBarTicks`, and signature-aware
  `ticks(Duration, TimeSignature)`.
- `NoteEditorBuider.visitRest` overrides a plain whole rest's view duration to
  the current bar length (e.g. 3 quarters in 3/4).
- `ScorePlayerVisitor.visitRest` advances playback by the current bar length
  for a plain whole rest.
- Added `TestFullMeasureRest` (3/4 and 4/4).
- Full `Macchiato-gui` suite passes: 633 tests, 0 failures.
- Boundary plan updated: gap width must be reserved in shared time-slice
  spacing so cross-staff alignment is preserved.
