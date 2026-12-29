---
type: Log
title: "Playback countdown step 1: tempo timing and countdown plan"
description: "Status: DONE — 2026-12-29 (shared TempoTiming math and first-tempo PlaybackCountdown plan, no UI yet)"
---

**Status: DONE — 2026-12-29**

# What changed

- Added package-private `TempoTiming` in `midi.player`: converts a `Tempo`
  (BPM + base duration, including dotted/tuplet base) to quarter BPM, MIDI
  `microsPerQuarter`, and real `nanosPerBeat`.
- Refactored `TempoAutomationPlanner` and `PlayerSequencerMessageVisitor` to
  use `TempoTiming`, removing duplicated tempo-base math while preserving MIDI
  output.
- Added public `PlaybackCountdown` with nested `CountdownPlan`:
  - resolves the earliest `Tempo` by written start tick across all staves
    (staff order then element order tie-break);
  - falls back to the model default tempo (`60` BPM quarter) when absent;
  - computes `nanosPerTick` and `totalNanos` for any positive tick count
    (including values above 60);
  - returns `CountdownPlan.NONE` for zero/negative count.
- Added `TestPlaybackCountdown` covering default tempo, 0/negative disable,
  large counts, cross-staff first-tempo selection and tie-break, dotted/tuplet
  base conversion, and MPQN parity with `PlayerSequencerMessageVisitor`.
- Updated `architecture/playback-pipeline.md` and
  `architecture/package-map.md`.

# Verification

- Focused tests: `TestPlaybackCountdown`, `TestTempoVarianceMidi`,
  `TestPlaybackStartSetup` -> 14 tests, 0 failures.
- Full suite: `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 463 tests,
  0 failures, 0 errors.
- `./bin/export_doc.sh` succeeded.
