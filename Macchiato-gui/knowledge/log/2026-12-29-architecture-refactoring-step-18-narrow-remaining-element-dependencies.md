---
type: Log
title: "Architecture refactoring step 18: narrow remaining timeless element dependencies"
description: "Status: DONE — 2026-12-29 (timeless notation/expression element constructors take MusicFont directly; MultiBarRestStartElement remains app-scoped)"
---

**Status: DONE — 2026-12-29**

# What changed

- Narrowed the timeless notation/expression element family from
  `ApplicationContext` to `MusicFont`:
  `BarElement`, `ClefElement`, `KeySignatureElement`, `TimeSignatureElement`,
  `TempoElement`, `DynamicElement`, `TempoVarianceElement`,
  `DynamicVarianceElement`, `MpcElement`, `SustainPedalElement`, `TextElement`,
  `EndingElement`, `InstrumentChangeElement`, `MultiBarRestEndElement`.
- Added a cached `MusicFont` field to `NoteEditorBuider` and updated its
  element construction calls and `MultiBarRestStartElement` child construction.
- Updated affected element tests to pass the music font.
- Left `MultiBarRestStartElement` on `ApplicationContext` because it genuinely
  uses viewer-mode toolbar state and constructs nested multi-bar elements;
  stopped narrowing rather than mechanically churning remaining app-scoped
  uses.
- Preserved rendering output exactly.
- Updated `architecture/rendering-pipeline.md` fonts/glyphs and
  `architecture/package-map.md` context/view dependency notes for each
  converted family.

# Verification

- `mvn -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestBarElementStrokes,TestNonWideAnchor,TestStaffReminder,TestTextAndPageSetupEditing,TestStaffClipCulling,TestBackgroundPainting,TestMusicFont,TestScoreFonts test` -> 55 tests, 0 failures.
- `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 428 tests, 0 failures,
  0 errors on rerun (initial run hit the existing transient EDT/layout focus
  race in `TestScoreEditorEditing.armedDotsAndArticulationsApplyToNextEnteredNote`).
- `./bin/export_doc.sh` succeeded.
