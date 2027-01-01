---
type: Plan
title: "Split-Stem Chords"
description: "Plan to complete NWC split-stem chord support across rendering, playback, editing, and round-trip persistence."
---

# Goal

Support NWC split-stem chords: a `Chord` with a primary voice (`Dur`/`Pos`)
and a secondary voice (`Dur2`/`Pos2`) rendered with opposite stem directions,
with each voice using its own duration and noteheads.

# Current-state findings

- `Chord` already models secondary positions, duration, ties, accidentals, and
  courtesy accidentals (`duration2`, `positions2`, `ties2`, `accidentals2`,
  `courtesyAccidentals2`).
- The nwctxt parser/writer and `.mgz` codec already preserve `Dur2` and `Pos2`.
- Rendering is incomplete: `NoteEditorBuider.visitChord` creates secondary
  `NoteHeadItem`s with the same stem position and direction as the primary
  voice, so both voices share one stem side.
- `PositionedMusicalElementConstraintsSolver` and `ChordLayout` already partition
  noteheads by side (`itemsUp`/`itemsDown`) and lay out each side independently;
  `PositionedMusicalElement` already draws stems, flags, and beams per side.
- Playback is incomplete: `ScorePlayerVisitor.visitChord` only emits secondary
  notes when `getDuration2() != null`; a chord with `Pos2` and no `Dur2` loses
  its secondary voice. Written duration and tie tracking make the same
  assumption in `PlaybackTiming` and `StaffPlaybackTimeline`.
- Editing only adds/removes primary chord notes. `NoteDialog` preserves
  secondary data but exposes no split-stem controls. Tie, accidental, movement,
  and slur helpers already partially cover secondary noteheads.
- The gap analysis currently marks Split-stem chords as not implemented.
- The existing NWC fixture `xyAnalyzer.demo.nwctxt` contains real split-stem
  examples with both `Dur2` and `Pos2`.

# Design

## Semantics

- A `Chord` is a split-stem chord when `getPosition2Count() > 0`.
- Primary voice: `Pos` noteheads with `Dur`, using the chord's `StemDirection`
  as the primary stem direction.
- Secondary voice: `Pos2` noteheads with `Dur2` when present, otherwise `Dur`,
  using the opposite stem direction.
- `StemDirection.AUTO` chooses the primary stem side from the primary voice (and
  its beam group when applicable); the secondary voice takes the opposite side.
- Like `RestChordElement`, the chord element's layout duration is
  `min(Dur, Dur2)`. When `Dur2` is absent, the secondary voice uses `Dur`, so
  the layout duration is `Dur`. Each voice still sustains its own duration on
  playback. A whole-note voice has no stem; only the stemmed voice draws a
  stem/flag.
- Chord-level beam state applies to the stemmed primary voice for now. Separate
  per-voice beams are out of scope unless a concrete NWC fixture requires them.

## Rendering

- In `NoteEditorBuider.visitChord`, compute primary and secondary stem sides
  separately:
  - primary side from the chord's resolved stem direction (or auto rule over
    primary positions),
  - secondary side as the opposite side.
- Build primary `NoteHeadItem`s with the primary stem position/direction and
  secondary items with the opposite stem position/direction.
- Keep secondary durations from `Dur2`/`Dur` so each side gets its own flags and
  duration in `PositionedMusicalElement`.
- Keep per-side chord layout, accidentals, voicing offsets, and ledger lines
  working unchanged.
- Ensure grace split-stem chords preserve small notehead scaling and opposite
  stems.

## Playback

- Play secondary positions whenever `getPosition2Count() > 0`, using `Dur2` when
  present, otherwise the primary duration.
- Advance the cursor by the minimum of the two voice durations for split chords.
- Apply the same rule in `PlaybackTiming`, `StaffPlaybackTimeline`, and tie
  tracking so ties, accidentals, grace, and muted behavior stay consistent.
- Keep RestChord behavior unchanged; its secondary voice is already handled.

## Editing

- Add a user-facing way to create/remove secondary-voice notes on a chord
  without breaking existing primary `Ctrl+Enter`/`Ctrl+Backspace` flows.
  - Proposed: an armed/context action for adding a chord note to the secondary
    voice and moving a selected chord member to/from the secondary voice.
  - Final shortcut/menu placement must be checked against `ActionRegistry` to
    avoid conflicts before implementation.
- `EditRemoveChordNote` must remove the right voice's model note and restore it
  on undo.
- `EditAddChordNote` and articulated chord-note edits must append to the correct
  voice.
- `NoteDialog` continues to preserve secondary data; expose a read-only or
  summary indication if useful during implementation.
- `Shift+Up/Down` changes the primary stem direction; secondary remains opposite.

# Phases

## Execution protocol

- At the start of each phase, remind the owner of that phase's one-line commit
  message.
- Before starting the next phase, run `git status --short` and check that the
  previous phase has no uncommitted files. Do not start the next phase until
  the owner has committed it; report any remaining changes.
- Never commit, amend, tag, rebase, or push; the owner commits.

## Phase 1 — Split-stem rendering

- Assign secondary chord noteheads to the opposite stem side in
  `NoteEditorBuider`.
- Ensure stems, flags, notehead layout, accidentals, and grace styling render per
  side.
- Add focused rendering tests covering opposite stems, different durations, and
  a whole-note voice.
- Commit checkpoint message: `Render split-stem chords with opposite stems`

## Phase 2 — Secondary voice playback

- Play secondary notes whenever `Pos2` is present, with `Dur2` or primary
  duration fallback.
- Use minimum voice duration for written time in playback and timeline code.
- Add tests for secondary playback with and without `Dur2`, ties, and mute.
- Commit checkpoint message: `Play secondary voice in split-stem chords`

## Phase 3 — Editing and round-trip

- Add secondary-voice chord note creation/removal or member transfer with
  undo/redo.
- Preserve secondary notes through move, tie, accidental, and property edits.
- Add parser/writer/`.mgz` round-trip tests for `Pos2` with and without `Dur2`.
- Commit checkpoint message: `Edit split-stem chord secondary voices`

## Phase 4 — Documentation and verification

- Update `context/gap-analysis.md` and `nwc/objects.md` split-stem status.
- Append the knowledge log entry and run `bin/export_doc.sh`.
- Run `./ci.sh` and confirm it passes.
- Commit checkpoint message: `Document split-stem chord support and verify`

# Acceptance

- A chord with `Pos2` renders primary and secondary voices with opposite stems
  and independent durations/flags.
- Secondary notes play even when `Dur2` is absent.
- Users can create/edit/remove secondary-voice chord notes with undo/redo.
- `.nwctxt` and `.mgz` round-trip secondary positions, duration, ties,
  accidentals, and courtesy accidentals.
- `./ci.sh` passes.

# Outcome (2027-01-01)

Implemented all four phases across rendering, playback, editing, round-trip,
layout, and documentation. Split-stem layout now offsets colliding opposite-stem
noteheads and aligns the stems between them; auto stem direction assigns the up
stem to the upper-pitched voice. See `log/2027-01-01-split-stem-chords.md`.
