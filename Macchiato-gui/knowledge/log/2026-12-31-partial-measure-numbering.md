---
type: Log
title: "2026-12-31 — Partial mid-score measures no longer skew printed bar numbers"
description: "Printed measure numbering skips number allocation for incomplete pickup-like measures once an explicit time signature is present."
---

**Status: DONE — 2026-12-31**

- Nocturne05's two one-beat measures (after the 10-bar multirests) were
  consuming measure numbers, shifting later numbers by two and causing the
  adjacent double numbers.
- `MeasureIndex` now detects incomplete measures relative to the active
  `TimeSignature` (only when an explicit time signature exists, and not for a
  first-measure pickup) and allocates no measure number for them.
- Result: Nocturne05 measure 23 is now numbered 21 as in NWC.
- Full suite passes: 640 tests, 0 failures.
