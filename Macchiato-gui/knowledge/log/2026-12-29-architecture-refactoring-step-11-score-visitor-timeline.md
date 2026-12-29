---
type: Log
title: "Architecture refactoring step 11: score visitor uses shared timeline"
description: "Status: DONE — 2026-12-29 (ScorePlayerVisitor consumes StaffPlaybackTimeline entries and context, MIDI output unchanged)"
---

**Status: DONE — 2026-12-29**

# What changed

- Added `ScorePlayerVisitor.visitStaff(StaffPlaybackTimeline)`, which consumes
  timeline entry order, start/end ticks, and clef/key/bar-accidental/bar-length
  context snapshots.
- Updated `PlayerSequencerImpl` to drive playback from
  `StaffPlaybackTimeline.of(staff)` instead of walking model elements directly.
- Reconciled timeline ticks with existing visitor timestamp behavior for muted
  notes/chords, grace-note delay, and multi-rest bar advancement; no MIDI
  output or user-visible behavior changed.
- Kept the existing octave-insensitive bar-accidental approximation unchanged.
- Added `TestScorePlayerVisitor.testTimelineVisitMatchesDirectStaffWalk`
  covering direct walk vs timeline-driven playback across clef, key, time
  signature, notes, muted note, grace+main, rest, bar, and multi-rest.
- Updated `architecture/playback-pipeline.md` diagrams and score conversion
  notes.

# Verification

- `mvn -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestScorePlayerVisitor,TestAttributeMidiRendering,TestPlaybackStartSetup,TestStaffPlaybackTimeline test` -> 30 tests, 0 failures.
- `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 423 tests, 0 failures, 0 errors.
- `./bin/export_doc.sh` succeeded.
