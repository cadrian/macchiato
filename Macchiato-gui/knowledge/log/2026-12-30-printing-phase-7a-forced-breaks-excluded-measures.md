---
type: Log
title: "2026-12-30 — Printing phase 7a: forced system breaks and excluded measures"
description: "Verified and tested Bar.sysBreak/XBarCnt through nwctxt parsing, .mgz round-trip, BarDialog editing, MeasureCounter, and print system breaking/measure numbering; updated gap analysis."
---

**Status: DONE — 2026-12-30**

Plan step: `Honor forced system breaks and excluded measures`.

- Verified existing implementation path:
  - `NwcModelBuilder.parseBar` parses `SysBreak:Y` and `XBarCnt:Y`;
  - `.mgz` codec round-trips `sysBreak` / `excludeFromBarCount`;
  - `BarDialog` edits both flags;
  - `MeasureIndex` derives `forcedSystemBreak` from the top printed staff (or multi-rest) only and skips excluded bars via the shared `MeasureCounter`;
  - `SystemBreaker` starts a new system after a forced-break measure;
  - `ScoreEditorBarsHeader` and printed measure numbers both use `MeasureCounter`.
- Added coverage:
  - `TestTextAndPageSetupParsing.parsesBarSysBreakAndXBarCnt`;
  - explicit `.mgz` assertions in `TestMgzScore.fullRoundTrip`;
  - `TestDialogPanels.barDialogPreservesAndDefaultsSysBreakAndExcludeFromBarCount`;
  - `TestSystemBreaker.parsedSysBreakAndXBarCntDriveBreaksAndMeasureNumbers` (nwctxt -> MeasureIndex -> SystemBreaker).
- Updated gap-analysis rows and summary counts:
  - Staff & System Features `Force system break` -> ✅;
  - Bar Lines & Repeats `Force system break on bar`, `Exclude bar from measure counter` -> ✅;
  - Page & Score Layout `System breaks` -> ✅;
  - updated Full counts/percentages for those categories.

Verification: `mvn -o -pl Macchiato-gui -am test -Dsurefire.rerunFailingTestsCount=3` -> `Tests run: 617, Failures: 0, Errors: 0, Skipped: 0`.
