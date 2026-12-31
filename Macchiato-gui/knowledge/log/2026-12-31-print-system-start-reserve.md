---
type: Log
title: "2026-12-31 — Reserve synthetic system-start width in printed system breaking"
description: "System breaking now accounts for synthetic clef/key/time elements at system starts, preventing the last measure from overflowing the right edge."
---

**Status: DONE — 2026-12-31**

- Nocturne05 measure 23 overflowed its printed system because the isolated
  system solve prepends synthetic start clef/key/time elements after the
  system has already been broken.
- `SystemBreaker` now computes per-measure system-start reserves from
  `SystemStartElements` and uses them in width/break decisions; systems that
  need synthetic starts get a small additional break safety margin.
- `SystemBreak.naturalWidth` includes the start reserve, so justified systems
  fit within the available width.
- Full suite passes: 640 tests, 0 failures.
