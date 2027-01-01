---
type: Log
title: "2027-01-01 — Split-stem chords"
description: "Completed split-stem chord rendering, playback, editing, round-trip, and layout support."
---

**Status: DONE — 2027-01-01**

Plan: `plans/completed/2027-01-01-gui-split-stem-chords.md`.

# Changes

- Split-stem rendering assigns primary and secondary voices to opposite stem sides,
  preserves per-voice durations, and lays out colliding cross-stem noteheads with
  centered aligned stems.
- `StemDirection.AUTO` orients split-stem chords so the upper-pitched voice has
  the up stem.
- Playback emits secondary notes whenever `Pos2` exists, falls back to `Dur` when
  `Dur2` is absent, and advances by the minimum voice duration.
- Editing supports `Ctrl+Shift+Enter` secondary entry, automatic split creation
  from an opposite stem direction or different entry duration, primary/secondary
  removal, undo/redo, and single-note promotion to a split chord.
- `.mgz` round-trip preserves absent `Dur2` as absent; nwctxt and `.mgz` preserve
  secondary positions, durations, accidentals, and ties.
- Updated `context/gap-analysis.md` and `nwc/objects.md`.

# Verification

- `TestSplitStemChord`, `TestSplitStemChordPlayback`,
  `TestSplitStemChordRoundTrip`, `TestChordNote`, and `TestChordLayout`.
- Full `./ci.sh`: BUILD SUCCESS.
