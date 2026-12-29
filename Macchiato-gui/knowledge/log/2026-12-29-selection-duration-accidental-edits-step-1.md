---
type: Log
title: "Note duration/accidental plan step 1: selection edit model and operations"
description: "Status: DONE — 2026-12-29 (safe accidental replace helpers, duration stepping, EditDuration/EditAccidentals, and ScoreEditor uniform-selection edit commands)"
---

**Status: DONE — 2026-12-29**

# What changed

- Added `NoteDuration.longer()` / `shorter()` clamped one-step helpers.
- Added in-place accidental model helpers:
  - `SoundingElement.replaceAccidental` /
    `replaceCourtesyAccidental`;
  - `Chord.replaceAccidental2` / `replaceCourtesyAccidental2`.
  They replace existing slots without shifting sibling noteheads, preserve
  list shapes, and clear courtesy when removing an accidental.
- Added `EditDuration` and `EditAccidentals` extending `AbstractRebuildEdit`;
  both restore model values on undo/redo and preserve selection across rebuild.
- Added `ScoreEditor` selection commands:
  - `isDurationOnSelection`, `areSelectedDurationsUniform`,
    `changeDurationOnSelection`, `stepDurationOnSelection`;
  - `isAccidentalOnSelection`, `areSelectedAccidentalsUniform`,
    `toggleAccidentalOnSelection`.
  Mixed-duration and mixed-accidental selections return null/no-op; no undo
  entry or dirty change is created.
- Added `TestNoteDuration` and `TestSelectionDurationAccidentalEdits` covering
  note/rest/chord durations, chord `duration2`, dots/tuplets preservation,
  accidental add/remove/replacement, chord primary+secondary noteheads,
  courtesy preservation/clearing, uniform/mixed no-ops, undo/redo, selection
  preservation, and model replace helpers.
- Updated `architecture/parsing-pipeline.md` and `architecture/package-map.md`.

# Verification

- `mvn -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestSelectionDurationAccidentalEdits,TestNoteDuration test` -> 8 tests, 0 failures.
- `mvn -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestEditModelSync,TestAttributeMidiRendering,TestScorePlayerVisitor test` -> 37 tests, 0 failures.
- `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 444 tests, 0 failures, 0 errors.
- `./bin/export_doc.sh` succeeded.
