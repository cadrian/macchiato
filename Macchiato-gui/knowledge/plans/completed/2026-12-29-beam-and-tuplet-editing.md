---
type: Plan
title: "Beam edit (Ctrl+B) and tuplet edit (Ctrl+T)"
description: "Status: COMPLETED — implemented beam editing (Ctrl+B), NWC 3-on-2 triplet editing, and non-NWC 2-on-3 duplet editing on the same Ctrl+T shortcut."
---

# Status

**COMPLETED** — all three steps implemented and verified; see Outcome below.

# Goal

Implement the two remaining NWC selection commands:

- **Ctrl+B — Beam**: group selected flagged notes/chords into a beam, or
  remove/adjust beams on the selection, with marker normalization so existing
  beam groups stay valid.
- **Ctrl+T — Tuplet**: apply/remove an NWC-style triplet (3 in the time of 2)
  on a valid 3-element selection, including rests, with durable model markers,
  correct timing/layout/rendering, undo/redo, and tests (Step 2).
- **Ctrl+T — Duplet** (non-NWC extension, Step 3): apply/remove a 2-on-3 duplet
  (2 in the time of 3) on a valid 2-element selection, with explicit ratio
  persistence in `.mgz`, correct timing/layout/rendering, undo/redo, and tests.

Design the tuplet edit/runtime seam around an explicit ratio-aware
`TupletSpec` so both 2-on-3 and 3-on-2 use the same shortcut and future
n-uplets can reuse the selection validation, edit, and rendering without
rewriting the feature.

# Current state

- `BeamPosition` (`FIRST`, `MIDDLE`, `END` or `null`) lives on
  `SoundingElement` (notes/chords). `NoteEditorBuider.analyzeBeamGroups`
  validates FIRST..END chains, picks one shared stem direction per group, and
  treats malformed groups as unbeamed; `PositionedMusicalElement.drawBeams`
  renders the group. `NoteDialog` only exposes "Beam group start" (sets
  `FIRST`); there is no selection beam edit.
- `Duration` carries `tupletDivisor` (int, default `1`) and
  `TupletPosition` (`FIRST`, `MIDDLE`, `END` or `null`). Parser reads NWC
  `Triplet` (divisor 3, position `Middle`) and
  `Triplet:First|Middle|End`; `.mgz` round-trips both fields. Layout
  (`AbstractPositionedMusicalItem`) and playback (`PlaybackTiming`) already
  scale duration from the divisor using the existing NWC formula.
- `NoteEditorBuider` attaches tuplets for notes/chords only; `visitRest` does
  not attach rest durations to tuplet view groups. `PositionedMusicalElement`
  draws the bracket/number from stem drawing, so rest-containing/mixed tuplets
  are not yet robust, and `MIDDLE` without an open `FIRST` group can NPE.
- `ActionInitializer` registers `EDIT_BEAM` and `EDIT_TRIPLET` as disabled
  stubs with the existing `Ctrl+B`/`Ctrl+T` accelerators; `EditMenu` already
  contains both items. No `BeamAction`/tuplet action exists.
- Selection support already provides `selectedSoundingElements`, selection
  ranges, staff-scoped rebuild (`AbstractRebuildEdit.rebuildStaff`), and
  undo/dirty semantics used by duration/accidental/stem/slur/tie edits.

# Interpretation and selection rules to confirm

## Beam (`Ctrl+B`)

- Operates on the **selected sounding elements** (notes/chords) on the focused
  staff, in staff order. Selected rests are allowed as gaps; non-sounding
  selected elements (clefs, barlines, tempos, etc.) are ignored.
- Requires at least **two** selected sounding elements, all with a flag
  duration (`EIGHTH` or shorter: 8th/16th/32nd/64th). Grace notes are skipped
  in a mixed selection: if the selection contains normal (non-grace)
  notes/chords, those are used and selected grace notes are ignored; a
  grace-only selection still beams its grace notes as a grace group. The
  command is only a no-op when fewer than two eligible notes remain after
  filtering.
- Toggle semantics:
  - If every selected sounding element already belongs to the **same existing
    beam group**, remove their beam markers and normalize the remaining parts
    of that old group (contiguous remaining runs of length >=2 are re-encoded
    `FIRST..END`; singleton/empty runs are cleared).
  - If the selected elements involve **several existing beam groups**, first
    clear all selected elements' markers (normalizing affected old groups into
    valid leftover runs or clearing them) without creating a new group; a
    subsequent `Ctrl+B` on the now-unbeamed selection creates the merged group.
  - Otherwise (zero or one existing beam group involved without the complete
    same-group toggle-off case), clear any old markers on the selected elements,
    normalize old groups affected by that removal into valid runs (>=2) or clear
    them, then create one new beam group over the selected sounding elements
    (`FIRST`, `MIDDLE`..., `END`). Selecting a sub-range of one group un-beams
    that sub-range.
- Beam groups may span selected rests (the model/parser already allows gaps
  between beamed notes); rests themselves never receive beam markers.
- Any invalid selection or no-op returns `null` without creating undo/dirty
  state; one edit = one undo entry.

## Tuplet (`Ctrl+T`)

Operates on selected rhythmic elements (notes/chords/rests), in staff order;
non-rhythmic selected elements are ignored. Grace notes are always skipped
rather than invalidating a mixed selection: if normal rhythmic elements exist,
only those are considered (a grace-only selection is a no-op because tuplets
are not attached to grace notes).

The **number of eligible normal rhythmic elements selected is the sole rule**
that chooses between 2-on-3 and 3-on-2 (no meter, beat-position, or
selected-total-duration heuristic):

| Eligible selected normal rhythmic elements | Resulting tuplet | Duration factor per note | Positions in selection order | Glyph |
|---|---|---|---|---|
| Exactly **2**, same written duration (`NoteDuration` + dots) | **2-on-3 duplet** (`TupletSpec(notes=2, time=3)`) | `3/2` (two notes occupy the time of three) | `FIRST`, `END` | `2` |
| Exactly **3**, same written duration | **3-on-2 triplet** (`TupletSpec(notes=3, time=2)`) | `2/3` (three notes occupy the time of two) | `FIRST`, `MIDDLE`, `END` | `3` |
| Any other count, mixed written durations, grace-only, or ambiguous/partial existing tuplet metadata | No-op | — | — | — |

- **2-on-3 vs 3-on-2 is selected by element count**: choosing 2 notes always
  means `2-on-3` (duplet), choosing 3 notes always means `3-on-2` (triplet).
  For example, two selected eighth notes become a duplet occupying three
  eighths (each has value 3/2 eighth), while three selected eighth notes
  become a triplet occupying two eighths (each has value 2/3 eighth).
- Toggle semantics:
  - If the selected elements form exactly one **complete existing tuplet
    group** (same positions chain for the selected member count and uniform
    ratio/divisor; e.g. 2 selected `FIRST..END` duplet or 3 selected
    `FIRST..MIDDLE..END` triplet), clear their tuplet metadata back to
    divisor `1`/time `1`/position `null`.
  - Otherwise, if any selected element already carries tuplet metadata that
    is not exactly that complete selected group (partial selection, foreign
    group, mixed metadata), no-op to avoid corrupting neighboring groups.
  - Otherwise apply the spec chosen above: 2 -> `TupletSpec(2,3)` with
    `FIRST, END`; 3 -> `TupletSpec(3,2)` with `FIRST, MIDDLE, END`.
- For chords, apply the tuplet ratio/position to the primary `Duration` and
  keep `duration2` consistent if present (so secondary/chord timing does not
  drift).
- Rests are first-class tuplet members for timing and bracket rendering.

# Design

## Shared editing helpers

- Add a small package-private selection helper (e.g.
  `RhythmicSelection`/`SelectedRhythm`) returning the focused staff, model, and
  selected rhythmic elements in staff order, with explicit predicates for
  sounding vs sounding+rest and grace filtering. Avoid duplicating selection
  walks in `ScoreEditor`/edits.
- Keep mutation logic in pure planners (`BeamEditPlanner` /
  `TupletEditPlanner` or equivalent) producing an immutable marker-change plan;
  edits only apply and reverse those plan entries. This makes marker
  normalization and no-op rules unit-testable without Swing.

## Beam edit

- **`BeamGroupPlanner` / `BeamEditPlan`**:
  - parse current staff sounding elements' `BeamPosition` markers into valid
    groups using the same rules as `NoteEditorBuider.analyzeBeamGroups`
    (malformed groups treated as unbeamed/normalizable);
  - implement toggle/split/merge normalization over the selected sounding
    elements and return all changed `(SoundingElement, oldBeam, newBeam)`
    entries in deterministic order.
- **`EditBeam` extends `AbstractRebuildEdit`**:
  - snapshot old/new markers for all changed elements (including affected old
    group members, not only selected ones);
  - apply model changes and call `rebuildStaff()` so `NoteEditorBuider` rebuilds
    beam view groups/shared stem directions for that staff while preserving
    other staff views, focus, cursor, and selection;
  - undo/redo restore exact old/new markers and rebuild that staff.
- **`ScoreEditor.toggleBeamOnSelection()`**:
  - resolve focused staff/model + selection, ask planner, return `null` on
    empty plan; otherwise execute `EditBeam`, add undo, set active editor.
- **Action wiring**:
  - replace `EDIT_BEAM` stub in `ActionInitializer` with a real
    `BeamAction` (preserve `Ctrl+B`, menu label “Beam”); action calls
    `editor.toggleBeamOnSelection()`.
  - no-op without selection/invalid selection; no undo/dirty change.

## Tuplet edit and rest-safe rendering

- **`TupletSpec`** (package-private record in `gui.editor` or a small
  `model`-neutral helper): **ratio-aware** `(notes, time)`;
  `TRIPLET = new TupletSpec(3, 2)` (3 notes in the time of 2) and
  `DUPLET = new TupletSpec(2, 3)` (2 notes in the time of 3).
  `notes` is the group member count/glyph number; `time` is the normal-note
  count replaced. Step 2 introduces the spec for triplet and Step 3 makes the
  ratio explicit in the model/persistence and enables the duplet selection
  rule; future n-uplets extend the same spec shape.
- **`TupletEditPlan` / `EditTuplet`**:
  - snapshot each `(Duration, oldNotes/divisor, oldTime, oldPosition)` for
    selected durations and any consistent chord secondary duration;
  - apply `TupletSpec` positions `FIRST..END` over the selected members
    (`FIRST, END` for 2; `FIRST, MIDDLE, END` for 3) or clear metadata on
    toggle-off;
  - extend `AbstractRebuildEdit`, use `rebuildStaff()` and preserve selection/
    cursor; undo/redo restore exact old metadata and rebuild.
- **`ScoreEditor.toggleTupletOnSelection(TupletSpec)`** (or a selection-driven
  wrapper that picks `DUPLET` for 2 / `TRIPLET` for 3) with convenience
  `toggleTripletOnSelection()`/`toggleDupletOnSelection()`; selection filtering
  skips grace notes (mixed selections operate on the remaining normal rhythmic
  elements), and no-op returns `null` without undo/dirty.
- **Action wiring**:
  - replace `EDIT_TRIPLET` stub with a real action (preserve `Ctrl+T`; keep the
    existing action id/menu entry for compatibility, label “Tuplet”/“Triplet”
    as NWC parity in Step 2; Step 3 handles both 2-on-3 and 3-on-2 from the same
    `Ctrl+T` action without a new shortcut).
- **Builder/rendering fixes required for rests and future tuplets**:
  - `NoteEditorBuider.visitRest` attaches `TupletPosition`/divisor to the rest
    view group using the same open-group logic as notes/chords, with guard for
    `MIDDLE`/`END` without an open group (no NPE; malformed sequences degrade
    gracefully like beams).
  - Store tuplet glyph text/divisor on the `MusicalElementsGroup` (or resolve it
    at group end) rather than assuming the last note carries `tupletGlyphs`;
    this makes rest-ending/mixed groups and arbitrary numeric divisors work.
  - Generalize `PositionedMusicalElement` tuplet drawing: keep beam-aligned
    number placement when the tuplet matches a beam group; otherwise draw the
    bracket + number spanning all group members including rests (using group
    member X bounds and vertical extents). Keep existing note/chord output
    unchanged where already correct.
  - Verify layout/playback timing continues to use the existing divisor/time
    scaling; add regression coverage for note/chord/rest triplets.

## Explicit ratio model for 2-on-3 (Step 3, non-NWC)

Current `Duration` only stores `tupletDivisor` and layout/playback derive the
ratio with `highestOneBit(divisor - 1) / divisor`, which yields `2/3` for
`3` (triplet 3-on-2) but cannot represent duplet `3/2` (`divisor=2` would
produce `1/2`). Step 3 therefore makes the ratio explicit:

- Model: keep `tupletDivisor` as the written-count/legacy NWC field (`notes`,
  glyph), and add an explicit `tupletTime` normal-count field (`time`), with a
  small `tupletSpec`/`TupletSpec` accessor (`notes`, `time`).
  - `3-on-2` triplet: `notes=3`, `time=2`, multiplier `2/3`.
  - `2-on-3` duplet: `notes=2`, `time=3`, multiplier `3/2`.
  - No tuplet: divisor/time `1`/`null` position.
- Backward compatibility:
  - `.nwctxt` import remains NWC-only: `Triplet...` maps to `(3,2)`; there is
    no NWC syntax for 2-on-3.
  - `.mgz` codec writes the new optional time field when a tuplet is present
    and, when reading older `.mgz` data without it, derives `time` using the
    existing legacy heuristic (`3 -> 2`, etc.) so old scores load unchanged.
  - Update every duration-copy path (`NoteDialog`, `RestDialog`, `TempoDialog`,
    `StaffEditor.copyDuration`, `EditDuration`, `EditDots`, parser/model
    builders) to preserve both fields; no field loss on save/reload.
- Timing/layout:
  - Centralize duration tick scaling in one shared helper used by
    `AbstractPositionedMusicalItem` and `PlaybackTiming`; multiplier is
    `time / notes` instead of the divisor-only heuristic. Non-tuplet values and
    triplet `3-on-2` results remain identical.
  - Dotted values compose with the explicit tuplet ratio consistently; test
    non-dotted and dotted cases.
  - Tick precision: at the current `NoteDuration.Tick` resolution, 64th-note
    2-on-3 (`315 * 3/2 = 472.5`) is the only half-tick case; use one explicit
    rounding rule (e.g. half-up `Math.round`) consistently in layout and
    playback and add a test documenting it. Larger note values are exact.
- Rendering:
  - Use `notes` for the tuplet number glyph (`2` or `3`) and group member
    count, and `time` only for duration scaling; the Step 2 rest-safe bracket/
    beam-aligned number rendering works unchanged for `FIRST, END` and
    `FIRST, MIDDLE, END` groups.
- Edit rules:
  - 2 selected equal normal rhythmic elements -> `DUPLET(2,3)` positions
    `FIRST, END`; 3 -> `TRIPLET(3,2)` positions `FIRST, MIDDLE, END` (see the
    selection table above).
  - Toggle-off requires the selected complete existing group; mixed/partial
    metadata remains a no-op.
  - No extra persisted user option or shortcut: the same `Ctrl+T` action
    inspects eligible selection count and applies/toggles the matching spec.

## Future n-uplet extension seam

- The explicit ratio model introduced in Step 3 is the extension seam:
  1. choose `TupletSpec(notes, time)` from selection count or a future UI
     (cycle/dialog) under the same `Ctrl+T` action;
  2. layout/playback already use `time / notes`, so arbitrary N-in-M ratios
     require no heuristic changes;
  3. model/mgz codec already persist `notes`/`time`/position; only parser/UI/
     validation limits for NWC import remain (NWC syntax currently only
     `Triplet`).
- Keep arbitrary n-uplet selection/UI out of this plan; document the seam and
  cover the two specs (`TRIPLET`, `DUPLET`) with tests so later extension has a
  stable base.

# Steps

## Step 1: Beam selection edit (Ctrl+B)

- Commit message: `Implement beam selection editing`
- Add beam group planner + `EditBeam`, `ScoreEditor.toggleBeamOnSelection()`,
  and `BeamAction` replacing the `EDIT_BEAM` stub; wire existing `EditMenu`
  accelerator.
- Add `TestBeamEdit` covering: 2/4-note/chord beams, rests as gaps, grace-only
  group, mixed grace/normal selection skips grace notes and beams normals,
  invalid <2/quarter/whole no-op, toggle off full group, subset split
  normalization, several-beam-groups un-beam-all-first then merge on next
  `Ctrl+B`, malformed input recovery, marker restoration across undo/redo,
  selection/cursor preserved, no undo/dirty on no-op, other staff unchanged.
- Verify beam view groups/stem directions via existing `TestBeamStraighter`/
  builder tests; update architecture/action/selection docs and append log.

## Step 2: Triplet edit (Ctrl+T) with rest-safe tuplet rendering

- Commit message: `Implement triplet selection editing`
- Add `TupletSpec`/`TupletEditPlan`/`EditTuplet`, `ScoreEditor` toggle methods,
  and real triplet action replacing `EDIT_TRIPLET` stub.
- Fix `NoteEditorBuider` tuplet grouping for rests/malformed chains and
  generalize `PositionedMusicalElement` tuplet bracket/number drawing using
  group metadata.
- Add `TestTupletEdit` covering: 3 equal notes/chords/rests -> FIRST/MIDDLE/END
  and divisor 3, duration/timing scaling, chord duration2 consistency,
  mixed grace/normal selection skips grace notes and tuplets normal ones,
  toggle-off restore, mixed/partial/foreign metadata no-op, grace-only/invalid
  count or duration no-op, undo/redo, selection/cursor preserved, no undo/dirty
  on no-op, malformed group paint/rebuild safety; add offscreen paint
  assertions for beamed/unbeamed/rest-containing triplets.
- Update `nwc/keyboard-shortcuts.md` status rows and `gap-analysis.md` beam/
  tuplet rows; update architecture docs and append log.

## Step 3: Explicit tuplet ratio model and 2-on-3 duplet (Ctrl+T, non-NWC)

- Commit message: `Add explicit tuplet ratios and duplet editing`
- Add explicit `tupletTime`/ratio support to `Duration` and shared duration
  tick scaling in layout/playback; update `.mgz` codec with backward-compatible
  legacy fallback and preserve both fields in all copy/edit/dialog paths.
- Extend the Step 2 tuplet action/edit planner so the same `Ctrl+T` chooses:
  - 2 eligible equal normal rhythmic elements -> 2-on-3 duplet
    (`notes=2, time=3`, positions `FIRST, END`, glyph `2`);
  - 3 -> 3-on-2 triplet (`notes=3, time=2`, positions `FIRST, MIDDLE, END`,
    glyph `3`);
  - complete matching group toggles off; other counts/mixed durations/grace-only/
    partial-or-foreign metadata no-op.
- Extend builder/rendering for `FIRST, END` groups and glyph `2` (beamed and
  bracket forms, including rests) using the group metadata from Step 2.
- Tests:
  - `TestTupletEdit`: 2 notes/chords/rests -> duplet `FIRST, END`, ratio 3/2
    timing; 3 -> triplet 2/3; toggle-off; mixed grace/normal skips grace;
    count/duration/partial metadata no-op; chord `duration2`; selection/cursor
    preservation; undo/redo; no undo/dirty on no-op.
  - `TestTupletRatio`/`PlaybackTiming`/layout: duplet two quarters total three
    quarters, triplet unchanged, dotted+tuplet composition, 64th half-tick
    rounding policy, grouped timing/playback and layout width.
  - `TestMgzScore`/codec: legacy `.mgz` without explicit time loads 3-on-2;
    new 2-on-3 round-trips divisor/time/position on notes/rests/chords;
    nwctxt only imports NWC triplet as 3-on-2.
  - Offscreen render/paint tests for beamed/unbeamed duplet bracket/number `2`
    including rests; existing beam/triplet tests stay green.
- Update `parsing-pipeline.md`, `rendering-pipeline.md`, playback/action docs,
  `gap-analysis.md` (mark 2-on-3 as non-NWC extension), and append log.

# Guardrails

- Preserve NWC model format for Steps 1–2: only existing `BeamPosition`/
  `TupletPosition`/`tupletDivisor` fields are mutated; no new persisted fields
  are required for triplets. Step 3 adds the non-NWC explicit tuplet time field
  in `.mgz` only, with backward-compatible fallback for legacy files; `.nwctxt`
  import remains NWC Triplet-only and existing `.mgz` round-trip must stay valid.
- Never produce malformed beam/tuplet chains; normalize affected old groups
  when splitting/merging and reject ambiguous foreign/partial tuplets.
- Single undo entry per command; invalid selections are silent no-ops with no
  undo/dirty mutation or selection loss.
- Keep Swing mutations on the EDT; edits use existing staff-scoped rebuild
  path (no off-EDT model mutation).
- Add focused tests, then run
  `mvn -q -pl Macchiato-gui -Dmacchiato.test=true test`; run
  `./bin/export_doc.sh` after knowledge updates.

# Outcome

All three steps completed:

1. **Beam edit (Ctrl+B)**: `BeamEditPlanner` + `EditBeam` + `BeamAction` with
   toggle/split/merge normalization, grace-note skipping in mixed selections,
   grace-only groups, rest gaps, several-beam-groups un-beam-all-first behavior,
   malformed recovery, and tests (`TestBeamEdit`, 11 tests).
2. **Triplet edit (Ctrl+T)**: `TupletSpec`/`TupletEditPlanner`/`EditTuplet` +
   `TupletAction`; NWC 3-on-2 triplet on 3 equal non-grace rhythmic elements
   (notes/chords/rests), chord duration2 consistency, exact complete-group
   toggle-off, grace skipping; rest-safe group glyph storage and unified
   tuplet bracket/beam-number rendering (`TestTupletEdit`).
3. **Non-NWC 2-on-3 duplet**: selection count chooses 2 -> duplet `(2,3)`
   (`FIRST, END`, glyph `2`) vs 3 -> triplet `(3,2)` (`FIRST, MIDDLE, END`,
   glyph `3`); explicit `Duration.tupletTime` ratio persisted in optional
   `.mgz` field with legacy divisor fallback; `.nwctxt` remains NWC Triplet
   only; shared `DurationTiming` drives layout/playback with dotted composition
   and half-up 64th rounding; tests in `TestDurationTiming`, `TestTupletEdit`,
   and `TestMgzScore`.

Final verification: full suite 505 tests, 0 failures, 0 errors; docs
re-exported. Residual future work: arbitrary n-uplet selection/UI can reuse the
same ratio-aware spec/model/edit/rendering seam; 64th-note 2-on-3 has the
intentional documented half-tick rounding at the current tick resolution.
