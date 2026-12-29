---
type: Log
title: "Beam and tuplet editing step 3: explicit ratio model and 2-on-3 duplet"
description: "Status: DONE — 2026-12-29 (explicit tuplet time ratio, Ctrl+T 2 selected -> 2-on-3 duplet / 3 -> 3-on-2 triplet, .mgz persistence with legacy fallback)"
---

**Status: DONE — 2026-12-29**

# What changed

- `Duration` gained an explicit `tupletTime` normal-note count (default
  legacy fallback via `legacyTupletTime(divisor)`); `setTupletDivisor` resets
  the explicit time so legacy/divisor-only callers retain old ratios.
- Added `DurationTiming` in `nwc.model`: shared dotted + `time/notes` tick
  conversion used by both `AbstractPositionedMusicalItem` and
  `PlaybackTiming`; dotted values compose with explicit ratios and 64th-note
  2-on-3 rounds half-up consistently. Existing non-tuplet and 3-on-2 triplet
  results stay unchanged.
- `TupletSpec` now defines `TRIPLET(3,2)` and `DUPLET(2,3)`.
- `TupletEditPlanner`:
  - infers the tuplet from eligible normal rhythmic selection count: 2 ->
    duplet `(2,3)` with `FIRST, END`; 3 -> triplet `(3,2)` with
    `FIRST, MIDDLE, END`;
  - validates equal written durations, skips grace notes, supports rests and
    chord `duration2`, rejects partial/foreign metadata, toggles off exact
    complete groups;
  - snapshots/restores divisor/time/position through `EditTuplet`.
- `ScoreEditor`: added selection-driven `toggleTupletOnSelection()` plus
  explicit `toggleTripletOnSelection()` / `toggleDupletOnSelection()`;
  `TupletAction` now calls selection-driven toggle and is labelled “Tuplet”
  under the same `Ctrl+T`.
- Persistence/copy: `.mgz` writes optional `tupletTime` when a tuplet is present
  and reads old files with legacy divisor fallback; `NoteDialog`, `RestDialog`,
  `TempoDialog`, and `StaffEditor.copyDuration` preserve the explicit time;
  NWC parser emits `(3,2)` for `Triplet`.
- Rendering/builder already stored glyphs on group and handled rest groups;
  now render `2` glyph / `FIRST,END` groups correctly (beamed and bracket).
- Tests:
  - `TestDurationTiming` (5 tests): non-tuplet, triplet, duplet, dotted
    composition, 64th half-up rounding.
  - `TestTupletEdit` extended to 15 tests: duplet notes/rest/chord duration2,
    mixed grace skip, complete duplet toggle-off/undo, explicit spec count
    validation, beamed/rest duplet offscreen rendering.
  - `TestMgzScore` added tuplet explicit time + legacy JSON fallback + full
    round-trip test.
- Updated keyboard shortcuts, gap analysis, parsing/rendering/playback/action/
  selection/package-map docs; moved the plan to `plans/completed/` with
  Outcome; `_index.md` active note updated.

# Verification

- Focused: `TestTupletEdit`, `TestDurationTiming`, `TestMgzScore` -> 27 tests,
  0 failures.
- Full suite: `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 505 tests,
  0 failures, 0 errors.
- `./bin/export_doc.sh` succeeded (active plans page generated empty; completed
  plan listed newest-first with date).
