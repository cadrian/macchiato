---
type: Log
title: "2026-12-31 — System-start gaps are inserted after clef/key/time signatures"
description: "A tick-zero Gap now shifts only the content after the system-start signatures, preserving the gap without adding a blank leading band."
---

**Status: DONE — 2026-12-31**

- `PagedScoreLayout.applyGaps` handles a gap at the system start tick by
  shifting the non-signature events of the start slice (and all later slices)
  after the clef/key/time/barline events, then records the gap span for
  rendering.
- Full suite passes: 640 tests, 0 failures.
