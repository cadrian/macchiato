---
type: Log
title: "Muted notes step 1: correct playback timing"
description: "Status: DONE — 2026-12-29 (muted notes/chords are silent but advance written time, clear grace delay, break ties, and emit UI triggers; visuals unchanged)"
---

**Status: DONE — 2026-12-29**

# What changed

- `ScorePlayerVisitor`:
  - muted normal notes/chords no longer return before timeline handling:
    written duration advances `timestamp` (chord uses `min(duration, duration2)`),
    pending grace delay is cleared at the muted main event, tie chains are
    finalized/broken at its boundary, and UI-only messages are emitted at
    start/end so highlighting advances through silent spans;
  - muted grace notes/chords remain silent and contribute no grace delay;
  - muted elements still skip bar-accidental updates (existing
    `StaffPlaybackTimeline` behavior preserved);
  - unmuted playback and hidden (`Visibility.NEVER`) notes remain audible and
    unchanged.
- No visual change for muted notes: they paint identically to unmuted notes
  (NWC parity; no bar-number badge or hidden-notation tint).
- Added `TestScorePlayerVisitor` coverage for muted note timing/UI triggers,
  muted chord `duration2`, muted grace, muted main after grace, muted tie-chain
  break, and hidden-note audibility.
- Added `TestMutedNoteDisplay` for pixel parity between muted/unmuted views and
  mute preservation across duration/stem edits/undo.
- Corrected the stale gap-analysis muted-indicator claim; updated
  `architecture/playback-pipeline.md`.

# Verification

- Focused: `TestScorePlayerVisitor`, `TestMutedNoteDisplay` -> 26 tests,
  0 failures.
- Full suite: `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 515 tests,
  0 failures, 0 errors.
- `./bin/export_doc.sh` succeeded.
