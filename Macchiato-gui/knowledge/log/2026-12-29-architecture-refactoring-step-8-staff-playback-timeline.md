---
type: Log
title: "Architecture refactoring step 8: shared staff playback timeline"
description: "Status: DONE — 2026-12-29 (single-pass staff timing/context projection, not yet wired to planners/visitor)"
---

**Status: DONE — 2026-12-29**

# What changed

- Added package-private `StaffPlaybackTimeline` in `midi.player`:
  - walks a model `Staff` once in element order;
  - exposes per-element written `startTick`/`endTick` matching
    `PlaybackTiming.writtenDuration`;
  - exposes immutable per-element context snapshots: applied `Clef`, current
    `KeySignature`, bar accidental `KeySignature` (including simulated note/
    chord accidentals), and current `barLength`.
- Added `TestStaffPlaybackTimeline` covering timing parity with
  `PlaybackTiming.writtenDuration` (including grace and two-duration chords)
  and context tracking for clef changes, key signatures, bar accidental resets,
  and time-signature bar length.
- Updated `architecture/playback-pipeline.md` and
  `architecture/package-map.md`.
- Planners and `ScorePlayerVisitor` are still unchanged and continue their
  existing walks, so MIDI output is unchanged.

# Verification

- `mvn -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestStaffPlaybackTimeline test` -> 2 tests, 0 failures.
- `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 422 tests, 0 failures,
  0 errors on rerun (initial run hit the existing transient EDT/layout focus
  race in `TestSustainPedalInsert`, which passed standalone).
- `./bin/export_doc.sh` succeeded.
