---
type: Log
title: "Beam and tuplet editing step 1: beam edit (Ctrl+B)"
description: "Status: DONE — 2026-12-29 (selection beam grouping/toggling with split/merge normalization, grace skip, and rest gaps)"
---

**Status: DONE — 2026-12-29**

# What changed

- Added `BeamEditPlanner`: pure deterministic beam-marker planner that:
  - parses existing valid `FIRST..END` beam groups across staff sounding
    elements;
  - uses selected normal notes/chords when present and skips selected grace
    notes in mixed selections; grace-only selections beam their grace group;
  - accepts only flagged durations (8th/16th/32nd/64th), >=2 eligible notes;
  - toggles off when all selected notes belong to the same existing beam
    group, splitting leftovers into valid runs or clearing singletons;
  - if the selection involves several existing beam groups, first un-beams all
    selected elements (normalizing affected old groups) without creating a new
    group; a subsequent `Ctrl+B` creates the merged group;
  - otherwise clears selected markers, normalizes old groups intersected by
    the selection, and creates one new `FIRST..END` group over the selection
    (rest gaps and non-sounding selected elements are ignored);
  - returns no changes for invalid/null selections.
- Added `EditBeam` extending `AbstractRebuildEdit`: snapshots old/new markers
  for all changed elements (including normalized old-group members), rebuilds
  only the affected staff through `rebuildStaff()`, and restores exact markers
  and selection across undo/redo.
- Added `ScoreEditor.toggleBeamOnSelection()`.
- Added `BeamAction` and replaced the `EDIT_BEAM` stub in `ActionInitializer`
  (existing `Ctrl+B` accelerator/menu preserved).
- Added `TestBeamEdit` (11 tests): notes/chords, rest gaps, mixed grace skip,
  grace-only groups, invalid/no-op cases, complete-group toggle-off, subset
  split normalization, several-beam-groups un-beam-all first then merge on next
  `Ctrl+B`, malformed marker recovery, other staff untouched, action/accelerator
  wiring.
- Updated `nwc/keyboard-shortcuts.md`, `context/gap-analysis.md`,
  `architecture/action-system.md`, `selection-model.md`,
  `parsing-pipeline.md`, `package-map.md`.

# Verification

- Focused: `TestBeamEdit` + `TestBeamStraighter` -> 19 tests, 0 failures.
- Full suite: `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 484 tests,
  0 failures, 0 errors.
- `./bin/export_doc.sh` succeeded.
