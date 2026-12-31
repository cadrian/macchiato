---
type: Log
title: "2026-12-31 — Printed bar numbers only at each system's left bar"
description: "Measure numbers are now printed once at the left edge of each system, omitting the first system's start number."
---

**Status: DONE — 2026-12-31**

- `PageRenderer.paintBarNumbers` now draws only the first measure number of
  each system at the left bar; the first system emits no bar number.
- Circled/boxed bar-number styling is retained for those system-start numbers.
- Full suite passes: 641 tests, 0 failures.
