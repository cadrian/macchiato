---
type: Log
title: "2026-12-31 — Gap placement follows staff element order"
description: "On the staff carrying a Gap, elements before the BoundaryElement stay before the gap and elements after shift after it; text before the gap is preserved."
---

**Status: DONE — 2026-12-31**

- `PagedScoreLayout` now locates the Gap `BoundaryElement` index in its
  staff's element list and classifies events at that tick by staff element
  order: earlier elements stay before the gap, later elements shift.
- Elements with no gap on their staff still keep structural signatures before
  the shared gap while content shifts, preserving cross-staff alignment.
- Full suite passes: 641 tests, 0 failures.
