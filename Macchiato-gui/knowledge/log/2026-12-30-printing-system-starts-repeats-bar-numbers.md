---
type: Log
title: "2026-12-30 — Printing: far-left bar numbers, bare left system bar, deferred open repeats"
description: "Matched NWC system-start conventions: bar numbers at the far left, a bare single barline at every system's left edge, and open repeats at a system end moved to the next system after clef/key/time with a single closing bar."
---

**Status: DONE — 2026-12-30**

Based on review against `~/PDF/Symphoman-0-TEST.pdf` (NWC print):

- **Bar numbers at system starts** are now centered at the system/staff left edge (`contentX`), not after the synthetic clef.
- **Bare left system barline**: every system renders a single `barlineSingle` glyph at the far left, stretched across connected staff groups (and per separate staff), before the synthetic clef/key/time.
- **Open repeat at system right edge**: when a system ends on a `MasterRepeatOpen`/`LocalRepeatOpen` barline and another system follows:
  - the right edge is drawn as a single barline (`BarStyle.SINGLE`);
  - the next system reserves and renders the open repeat glyph after its left bar, clef, key and time signature;
  - connected-bar continuation for the synthetic open-repeat glyph is drawn between staves.
- `PagedSystem` records `openRepeatAtStart` and `openRepeatDeferredAtEnd`; `SystemStartElements` can append a synthetic open-repeat bar with reserved width.
- Regression test `openRepeatAtSystemEndIsDeferredToNextSystemStart` added to `TestPagedScoreLayout`.

Verification: full `mvn -pl Macchiato-gui -am test` suite; reprinted `test/Symphoman-0.nwctxt` through the Java PDF print service to `~/PDF/MacchiatoPrintCheck.pdf`; checked pages 1/2 (bar numbers and left barline) and pages 17/18 (page 17 closes with single bar; page 18 starts with left bar, clef, then open repeat).
