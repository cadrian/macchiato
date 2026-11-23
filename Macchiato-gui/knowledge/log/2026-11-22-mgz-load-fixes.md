---
type: Log
title: ".mgz load fixes"
description: "Status: DONE — 2026-11-22"
---


**Status: DONE — 2026-11-22**

# Issues fixed

1. `VisibleElement.setPosition(index, value)` used `List.add(index, value)`,
   which **inserts** and shifts when index is already present. Some NWC parser
   paths call `setPosition(0, ...)` more than once, producing two entries on
   elements whose capacity is one (Tempo). The first save wrote those extra
   positions; reloading then hit `too many positions`.

   Fixed `setPosition` to **replace** when the index exists and only append
   when it is the next slot.

2. `MgzElementCodec.readPositions` now clamps to `element.getMaxPositionSize()`
   so legacy/overfull files load instead of throwing.

3. Old `.mgz` files wrote empty `duration2` objects for chords without a second
   voice; the duration reader assumed `dotted`/`tupletDivisor` keys were always
   present. The reader is now tolerant of missing/null duration fields.

# Verification

- New loading check against `test/sol-score.mgz` → `loaded staves=5`.
- `mvn -pl Macchiato-gui clean test` → `Tests run: 232, Failures: 0, Errors: 0`.