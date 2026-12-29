---
type: Log
title: "Architecture refactoring step 21 increment 2: named geometry and draw-helper records"
description: "Status: DONE — 2026-12-29 (ViewportBounds, StaffGroupGraphics, PreviewFrame, Stem/Arc/Beam geometry records and StemPresence/StemSide replace long draw helper primitive lists)"
---

**Status: DONE — 2026-12-29**

# What changed

- Added `ViewportBounds` and changed `PlayHighlight.clampView` to take a
  `Point` + `ViewportBounds`; updated viewport/playback callers and tests.
- Added `StaffGroupGraphics` in `ScoreEditor` and reduced
  `drawBrace`/`drawBracket` to graphics context + group.
- Added `InsertChoices.PreviewFrame` for preview graphics/font/dimensions/color;
  `paintClef`, `paintKeySignature`, `paintTimeSignature`,
  `paintCustomTimeSignature`, `drawVisualCentered`, and `drawTimePair` now use
  the frame record with named arguments.
- In `PositionedMusicalElement`:
  - `drawStem` takes `StemGeometry` + `StemFlags`;
  - `drawArc` takes `ArcDrawRequest`;
  - `BeamPosition` is now a record with named accessors;
  - `drawArticulations` takes `StemPresence` instead of two stem booleans.
- Added `StemSide` and `StemPresence` and updated `ArticulationItem.isAbove`
  and its tests.
- Preserved all geometry, paint output, clipping, and behavior.
- Updated `architecture/rendering-pipeline.md` and `architecture/package-map.md`.

# Verification

- `mvn -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestBeamStraighter,TestArticulationItem,TestSlurTieDraw,TestSlurTieArc,TestNoteHeadItem,TestPlayHighlight test` -> 74 tests, 0 failures.
- `mvn -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestPlayHighlight,TestBackgroundPainting,TestStaffLabels,TestStaffClipCulling,TestArticulationItem,TestBeamStraighter test` -> 76 tests, 0 failures.
- `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 433 tests, 0 failures, 0 errors on rerun (initial run hit the existing transient EDT/layout focus race in `TestSustainPedalInsert.releasedPedalKeepsStatus`).
- `./bin/export_doc.sh` succeeded.
