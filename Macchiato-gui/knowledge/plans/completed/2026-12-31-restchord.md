---
type: Plan
title: "RestChord objects: model, rendering, and playback"
description: "Plan for implementing NWC RestChord elements (simultaneous rest and secondary-voice chord) so bars and notes stay aligned across staves."
---

# Status

**COMPLETED** (2026-12-31) — all phases implemented, verified, documented, and logged.

# Goal

Implement the NWC `RestChord` object end-to-end. It represents a rest in the
primary voice plus a chord in a secondary voice at the same time position.
Currently the parser discards it, causing missing durations and bar
desynchronization.

Observed Nocturne05 example:
```
|RestChord|Dur:4th,Dotted|Opts:Stem=Up,ArticulationsOnStem|Dur2:Half,Dotted|Pos2:#2
```

# Expected semantics

- `Dur`: primary-voice rest duration (same duration syntax as Rest/Note).
- `Dur2`: secondary-voice chord duration.
- `Pos2`: secondary-voice chord positions (same position/accidental syntax as
  Chord secondary positions).
- `Opts`: common note options (stem, articulations, ties, slurs, etc.).
- The element's layout/time duration is the **minimum** of the two voices'
  durations, not their sum or maximum. Nocturne05 measure 96 in the first
  piano staff confirms the resulting measure duration matches the other staves.
- The primary voice is silent; the secondary voice chord sounds normally.
- Visibility/color and common VisibleElement properties apply.

Exact interaction with remaining secondary-voice properties and special cases
must be confirmed from additional NWC exports.

# Current state (verified)

- `NwcModelBuilder.parseRestChord()` is an empty stub; all RestChord data is
  discarded.
- No `RestChord` model, visitor method, `.mgz` codec, editor element, or
  playback handling exists.
- The supplied Nocturne05 score contains a RestChord in the flute staff; dropping
  its duration causes subsequent bar/note timing mismatches.
- Existing `Chord` already supports a secondary voice (`duration2`,
  `positions2`, `accidentals2`, `ties2`) and `PositionedMusicalElement` already
  handles multiple voices/items; these should be reused rather than duplicated.

# Implementation phases

Each phase carries a one-line commit message.

## Phase 1: Model, parser, mgz, fixtures — DONE (2026-12-31)

**Commit message:** `Add RestChord model, parser, and mgz round-trip`

- Add `RestChord extends VisibleElement` (or compose `Rest` + `Chord`/secondary
  voice fields) with primary duration, secondary duration/positions/accidentals/
  ties/articulations and common element style.
- Add `visitRestChord` to `VisitableElementVisitor`, no-op in
  `NoteEditorBuider` until rendering, and no-op in `ScorePlayerVisitor` until
  playback.
- Implement `parseRestChord`: parse `Dur`, `Dur2`, `Pos2`, and `Opts` using the
  existing duration/position/option helpers; parse visibility/color/wide.
- Add `.mgz` codec `type: "restChord"` with backward-compatible defaults.
- Capture trimmed fixtures for multiple RestChord configurations; tests for
  parser fields and `.mgz` round-trip.

## Phase 2: Editor element and UI — DONE (2026-12-31)

**Commit message:** `Render RestChord as simultaneous rest and secondary chord`

- Add `RestChordElement`/builder support that lays out the primary rest and
  secondary chord together at the same start time, with duration = min(primary,
  secondary).
- Reuse `RestItem` and `NoteHeadItem`/chord layout rather than duplicating
  notation geometry; ensure stems, beams, ties, slurs, and articulations behave
  consistently with chord rules.
- Ensure editor/viewer/print rendering uses normal visibility/color rules and
  includes the element in print layout.
- Add Properties/edit support using a `RestChordDialog` (or shared note/rest
  dialog fields) if editing is exposed; keep entry/creation path separate unless
  explicitly required.

## Phase 3: Playback and timing — DONE (2026-12-31)

**Commit message:** `Play RestChord secondary voice and use minimum voice duration`

- Emit the secondary chord notes through `ScorePlayerVisitor`; remain silent
  for the primary rest.
- Advance playback/layout time by `min(primary duration, secondary duration)`
  and ensure multi-voice timing no longer causes bar desync.
- Preserve tie/slur/pitch-key-signature behavior through the existing
  `TiePitchTracker`/`SlurTieLinker` paths.
- Add playback test with the Nocturne05 RestChord fixture/chord excerpt.

## Phase 4: Tests and documentation — DONE (2026-12-31)

**Commit message:** `Document and verify RestChord support`

- Rendering/timing tests for RestChord in editor, print, and playback.
- Update `knowledge/nwc/objects.md`, `nwc/file-formats.md`,
  `knowledge/context/gap-analysis.md`, and architecture notes.
- Append dated log entry and export docs.

# Risks

- Exact `Opts` and secondary-voice property semantics need confirmation from
  NWC fixtures; do not guess parser keys.
- Reusing `Chord` secondary-voice layout should avoid duplicate chord logic but
  must preserve rest-specific rendering and duration behavior.
- RestChord affects both model timing and playback; test cross-staff bar
  alignment after the change.
