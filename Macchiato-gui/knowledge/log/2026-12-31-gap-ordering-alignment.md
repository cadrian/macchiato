---
type: Log
title: "2026-12-31 — Gaps stay ordered and cross-staff aligned"
description: "Gap layout keeps structural events before the gap and shifts content in the shared slice, preserving alignment across staves."
---

**Status: DONE — 2026-12-31**

- Attempted letting BoundaryElement participate in the print solver, but a gap
  on one staff pushed only that staff's following content and broke cross-staff
  alignment.
- `PagedScoreLayout` keeps the shared-slice gap shift: structural events
  (clef/key/time/bar) stay before the gap, while content events in the same
  slice and all following slices shift together, preserving alignment.
- Full suite passes.
