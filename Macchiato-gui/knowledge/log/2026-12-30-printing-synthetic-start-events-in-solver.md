---
type: Log
title: "2026-12-30 — Printing: solve synthetic system-start elements with the layout engine"
description: "Fixed first-note accidental colliding with the synthetic clef (e.g. measure 37): synthetic clef/key/time/open-repeat are now prepended to the system's first time slice and solved with normal events, so left overhang constraints apply."
---

**Status: DONE — 2026-12-30**

- User review of page 13 / measure 37: first chord's accidental (flat/sharp) overlapped the system-start clef.
- Cause: synthetic system-start clef/key/time/open-repeat elements were drawn separately in `PageRenderer` and events were shifted by their estimated width. The layout solver therefore never saw the clef/key/time as left neighbours of the first measure events, so `PositionedMusicalElement.getLeftOverhang(...)` (accidentals/lyrics) was not reserved.
- Fix:
  - `TimeSlice.addEventsFirst(...)` inserts synthetic start events before existing events in a slice.
  - `ScoreTimeSolver.addStartEvents(...)` prepends the synthetic per-staff start elements to the slice at the system start tick before solving.
  - `PagedScoreLayout` now builds synthetic start elements before solving, adds them to the first time slice, then solves with the normal `ScoreTimeSolver.solveSlices(...)` starting at the system start gap.
  - `PageRenderer` no longer draws synthetic start elements/synthetic bars separately; they flow through normal event rendering, connected-bar drawing, and bar-number coordinates.
  - Updated the open-repeat regression test: the deferred open-repeat bar now appears as a solved event in the next system's start slice.
- Verified page 13 / measure 37: accidental is clear of the clef; all start elements remain shifted together by the solver gap.

Verification: `mvn -o -pl Macchiato-gui -am test -Dsurefire.rerunFailingTestsCount=3` -> `Tests run: 613, Failures: 0, Errors: 0, Skipped: 0`; regenerated `~/PDF/Symphoman-0.pdf`.
