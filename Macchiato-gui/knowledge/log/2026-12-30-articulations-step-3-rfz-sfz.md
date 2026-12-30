---
type: Log
title: "2026-12-30 — Articulations Step 3: rfz/sfz playback accents"
description: "Implemented one-note velocity accents for Rinforzando and Sforzando dynamic variances."
---

**Status: DONE — 2026-12-30**

- `DynamicAutomationPlanner` now adds a single-note velocity accent at the next sounding element for `RINFORZANDO` (1.25x) and `SFORZANDO` (1.5x), using the preceding dynamic baseline or base velocity 64.
- Accent curves are added after ramps so they apply to the accented note only.
- Updated MIDI rendering tests; `TestDynamicMidiRendering` and `TestTempoVarianceMidi` pass (13 tests).
