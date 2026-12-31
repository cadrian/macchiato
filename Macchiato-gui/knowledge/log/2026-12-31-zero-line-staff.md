---
type: Log
title: "2026-12-31 — Zero-line staff rendering"
description: "Explicit StaffProperties Lines:0 now draws no staff lines or barlines instead of falling back to 5 lines."
---

**Status: DONE — 2026-12-31**

# Problem

`StaffGeometry.getLines()` treated any `Lines <= 0` as the default 5, and
`StaffProperties` could not distinguish an omitted `Lines` field from an
explicit `Lines:0`. `test/sol-score.nwctxt` has a `Lines:0` Pedal staff for
the `PedalLine.fso` StaffSig / `Pianoteq_Pedals.nw` staff, which Macchiato
rendered with 5 staff lines.

# Changes

- `StaffProperties` now defaults to 5 lines, tracks whether `Lines` was
  explicitly specified, and copies that flag. `NwctxtModelWriter` emits
  `Lines` only when explicitly specified (including `Lines:0`).
- `.mgz` `MgzStaffProperties` persists `linesSpecified`; old `.mgz` files
  without the field treat their stored `Lines` value as explicit, so
  `test/sol-score.mgz` staff 4 loads as zero lines.
- `StaffGeometry` preserves explicit 0 (`getLines() == 0`), returns an empty
  staff glyph name, and skips `drawStaff()` for zero-line staves. Geometry
  (staff top/bottom, position 0 grid, element origin) keeps the 5-line
  reference grid so plugin/hidden element positions do not shift.
- `BarElement.draw`, `PageRenderer.drawStaffLines`, `PageRenderer`
  connect-bars/system-start bars, and editor `drawConnectBars` skip
  zero-line staves.
- `StaffPropertiesDialog` allows 0-6 staff lines instead of coercing 0 to 5.

# Tests

- Added `TestZeroLineStaff`:
  - explicit `Lines:0` preserved through parse/nwctxt writer, `getLines() == 0`,
    empty staff glyph, and zero rendered ink for staff lines/bars;
  - omitted `Lines` defaults to 5 and is not written as an explicit field.
- `mvn -pl Macchiato-gui test`: 713 tests, 0 failures/errors.
