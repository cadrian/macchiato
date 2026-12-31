---
type: Log
title: "2026-12-31 — Boundary dialog gap-width spinner follows NWC units"
description: "The Gap width field now displays staff spaces with two decimals, defaults to 2.00, steps by 0.5, and has a 0.05 minimum."
---

**Status: DONE — 2026-12-31**

- `BoundaryDialog` stores/loads gap width in hundredths internally while its
  spinner shows staff-space decimals formatted `0.00`.
- Default 2.00, minimum 0.05, increment 0.5; stepping up from the minimum
  lands on 0.5, and arbitrary typed values (e.g. 0.43) are accepted.
- Full suite passes: 640 tests, 0 failures.
