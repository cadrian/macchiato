---
type: Log
title: "2026-12-30 — Printing: reserve synthetic system-start width so right barlines stay on page"
description: "Fixed missing right-side system barlines: synthetic clef/key/time width is now reserved in paged layout, and filtered time-map edges skip excluded boundary elements."
---

**Status: DONE — 2026-12-30**

Follow-up after review reported right barlines still missing on systems.

# Root causes

- Systems after the first synthesize a running clef/key/time at the left in `PageRenderer`, which shifts their events right by the synthetic width. `PagedScoreLayout` had already justified events to the full available width, so the right closing barline landed beyond the printable right edge and was clipped.
- Filtered time-map next edges were built only between adjacent source elements. When a non-ending element at the system end tick (e.g. a `SustainPedal` before the final `Bar`) was excluded from the system, the chain to the ending barline broke; the final barline stayed at its initial minimum position instead of the right edge.
- Measure numbers are now at measure starts with page-small font; brace/group clip includes the grouping column; printer imageable area uses a 1pt inset.

# Fixes

- Added `SystemStartElements` to build synthetic running clef/key/time elements and their reserved width.
- `PagedScoreLayout` now subtracts synthetic start width from the event justification target and reports visual system width including synthetic width, so events end exactly at the printable content right edge.
- `PageRenderer` draws those synthetic elements and uses visual system width for content/clip bounds.
- `ScoreTimeSolver.buildTimeMap` now builds same-staff next edges from consecutive included time slices instead of adjacent source elements, so excluded boundary elements cannot disconnect the ending barline.
- Regression test added in `TestPagedScoreLayout` for excluded boundary event before forced system break.

# Verification

- `mvn -pl Macchiato-gui -am test` -> `Tests run: 607, Failures: 0, Errors: 0, Skipped: 0`.
- Reprinted `test/Symphoman-0.nwctxt` via Java PDF print service to `~/PDF/MacchiatoPrintCheck.pdf`; pixel check on pages 1 and 2 confirms closed right barlines on all systems.
