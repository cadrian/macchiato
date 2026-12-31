---
type: Log
title: "2026-12-31 — Gap width uses NWC hundredths-of-staff-space units"
description: "Boundary Gap widths are converted from NWC Width units (100 = one staff space) to printed pixels correctly."
---

**Status: DONE — 2026-12-31**

- `BoundaryElement.getGapWidthPixels` now converts `Width` as
  hundredths of a staff space (`width / 100 * pixelsPerStaffSpace`) instead
  of scaling the raw value by zoom, making a `Width:200` gap render as 2.00
  staff spaces like NWC.
- Updated `PrintBoundaries` to pass the staff music font for the conversion.
- Full suite passes: 641 tests, 0 failures.
