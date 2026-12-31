---
type: Log
title: "2026-12-31 — StaffSig label and SustainPedal status API"
description: "Implemented nwc.toolbox.drawStaffSigLabel vertical label, genSigName/userObjSigName, StaffSig tear-drop anchor, and objProp('Status') for SustainPedal so PedalLine.fso draws pedal lines."
---

**Status: DONE — 2026-12-31**

- No pedal line was displayed because `PedalLine.fso` checks
  `SustainPedal:objProp('Status')` for `'Down'`/`'Released'`, but
  `PluginEventBridge.objProp` did not expose `Status` for `SustainPedal`.
  Added it (and in `propTable`), plus Clef `Type`/`OctaveShift` labels used by
  other installed plugins.
- Implemented `nwc.toolbox.drawStaffSigLabel(label)`: width pass returns the
  vertical rounded-label box width in notehead units; edit draw pass renders
  the outlined vertical capsule with the rotated label (centered on the staff
  center, to the left of the plugin anchor). Hidden in viewer/print modes.
- Implemented `genSigName` to strip the object type suffix (`PedalLine.fso` ->
  `PedalLine`), and predefine globals `userObjTypeName` / `userObjSigName` for
  plugin sessions (PedalLine relies on the global `userObjSigName`).
- StaffSig user objects now display the same tear-drop anchor as Standard
  objects in edit mode (the width-preserved dashed line remains Standard-only).
- Added a StaffSig/PedalLine integration test checking the vertical label,
  pedal line output, and tear-drop anchor; full suite: 711 tests pass.

Verification: `mvn -pl Macchiato-gui test` — 711 tests, 0 failures/errors.


## Follow-up: dashed width line for StaffSig

- The dashed width anchor line is now drawn for every visible custom object
  whose plugin width is preserved (`reservedPx > 0`), including `StaffSig`
  objects such as `PedalLine.fso`, not only `Standard` objects. Still
  editor-only (hidden in viewer/print).
- Extended the StaffSig/PedalLine integration test to assert the dashed line.
  Full suite: 711 tests pass.

## Follow-up: smaller thin sans-serif StaffSig label

- `drawStaffSigLabel` now uses a smaller plain sans-serif font (`Font.SANS_SERIF`,
  plain, ~0.28× zoom) with reduced padding and a thinner outline instead of
  StaffBold serif. The vertical label box shrinks accordingly.
- Full suite: 711 tests pass.
