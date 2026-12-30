---
type: Log
title: "2026-12-30 — Printing: space between left barline and clef"
description: "Added a reserved 0.25-zoom gap after the bare left system barline before the clef (authored or synthetic) in print/PDF output."
---

**Status: DONE — 2026-12-30**

- `SystemStartElements` reserves a `START_GAP_FACTOR = 0.25` staff-zoom gap at the start of every system (included in `maxWidth`/layout width so the right barline stays anchored to the content right edge).
- `PagedScoreLayout` now passes that gap as the `startX` to `ScoreTimeSolver.solveSlices(...)`, so the layout resolution engine itself positions the clef, key signature, time signature, notes, bars, lyrics, hairpins and bar numbers after the left barline — relative spacing and reflow come from the same solver as the editor.
- `PageRenderer` renders solved event positions from that origin, draws synthetic system-start elements after the same gap, and keeps the first system's authored start barline on the bare left barline position; connected bars and bar numbers follow the solved coordinates.
- `SystemBreaker` subtracts the same gap from measure-break budget and includes it in system natural/stretched widths so right-edge barline alignment and justification remain intact.

Verification: `mvn -o -pl Macchiato-gui -am test` -> `Tests run: 614, Failures: 0, Errors: 0, Skipped: 0`; regenerated `~/PDF/Symphoman-0.pdf` and checked pages 1/2 left system edges.
- Also made `MusicFont.fontCache` a `ConcurrentHashMap` to avoid a concurrent warm-up/layout `HashMap` race seen intermittently in the editor test suite.
