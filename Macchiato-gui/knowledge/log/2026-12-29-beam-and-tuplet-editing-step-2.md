---
type: Log
title: "Beam and tuplet editing step 2: triplet edit (Ctrl+T) and rest-safe tuplets"
description: "Status: DONE — 2026-12-29 (NWC 3-on-2 triplet selection editing, chord duration2 consistency, rest-safe grouping/rendering, malformed guards)"
---

**Status: DONE — 2026-12-29**

# What changed

- Added public `TupletSpec` record (`notes`, `time`; `TRIPLET(3,2)`) as the
  ratio-aware foundation for Step 3 duplets/n-uplets.
- Added `TupletEditPlanner`:
  - filters to selected notes/chords/rests and skips grace notes in mixed
    selections (grace-only is a no-op);
  - requires exactly `spec.notes()` equal written-duration rhythmic elements;
  - rejects partial/foreign tuplet metadata, accepts exact complete groups for
    toggle-off, or applies `FIRST..END` positions with spec divisor;
  - applies consistently to chord `duration2` when present;
  - returns no changes without model mutation for invalid selections.
- Added `EditTuplet` extending `AbstractRebuildEdit`: snapshots all changed
  duration divisor/positions, uses `rebuildStaff()`, preserves selection/cursor,
  and restores/redoes exact metadata across undo/redo.
- Added `ScoreEditor.toggleTripletOnSelection()` /
  `toggleTupletOnSelection(TupletSpec)` and selected rhythmic-element helper.
- Added `TupletAction` replacing the `EDIT_TRIPLET` stub under `Ctrl+T`.
- Fixed rest/malformed tuplet handling:
  - `NoteEditorBuider` resets beam/tuplet group state per staff, uses a shared
    `attachTuplet` helper for notes/chords/rests, and guards orphan
    `MIDDLE`/`END` and unclosed `FIRST` markers;
  - `MusicalElementsGroup` stores the tuplet glyph text for any member;
  - `PositionedMusicalElement` draws tuplet brackets/numbers from unified
    member bounds (notes/chords/rests) at the last group member, while keeping
    beam-aligned number placement when the tuplet exactly matches a beam group;
    malformed groups without glyphs are ignored.
- Added `TestTupletEdit` (9 tests): triplet edit/undo/redo/timing/view group,
  notes+rest+chord including `duration2`, mixed grace skip, grace-only no-op,
  toggle-off, invalid count/duration/foreign metadata no-op, offscreen rendering
  of beamed and rest-containing triplets, malformed metadata safety, and action
  accelerator/wiring.
- Updated `nwc/keyboard-shortcuts.md`, `context/gap-analysis.md`,
  `architecture/action-system.md`, `selection-model.md`,
  `parsing-pipeline.md`, `rendering-pipeline.md`, `package-map.md`.

# Verification

- Focused: `TestTupletEdit` -> 9 tests, 0 failures.
- Full suite: `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 493 tests,
  0 failures, 0 errors.
- `./bin/export_doc.sh` succeeded.
