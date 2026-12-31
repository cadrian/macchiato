---
type: Log
title: "2026-12-31 — Hidden marker rendering color and slur chain flush on rests"
description: "Hidden marker effects draw in invisible notation color in the editor, and open slur chains are flushed before rests/multirests."

**Status: DONE — 2026-12-31**

- Marker visibility `Never` now renders affected articulation/slur/triplet
  elements in hidden-notation color in editor mode (still omitted in
  viewer/print).
- `SlurTieLinker.reset` now flushes an open slur chain before clearing,
  preventing a slur that ends at a rest/multirest from disappearing (Nocturne
  second slur).
