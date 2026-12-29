---
type: Log
title: "Architecture refactoring step 4b: more targeted incremental edits"
description: "Status: DONE — 2026-12-29 (stem, bar style, hairpin, slur/tie, tie selection, lyrics update view in place)"
---

**Status: DONE — 2026-12-29**

# What changed

- Converted six more property edits from full rebuild to targeted in-place
  view updates, preserving selection and user-visible behavior:
  - `EditStemDirection`: updates notehead stem direction/shared stem side via
    `PositionedMusicalElement.updateStemDirection` + `NoteHeadItem` setter.
  - `EditBarStyle`: updates `BarElement` glyphs via `updateStyle`.
  - `EditHairPin`: rebuilds staff hairpin spans through shared
    `HairpinPlanner` and swaps the staff hairpin list without touching view
    elements.
  - `EditSlurTie` and `EditTieSelection`: clear/relink arcs in place through
    shared `SlurTieLinker`.
  - `EditLyrics`: replans view syllables with `LyricPlanner` and updates
    existing positioned elements through `setLyrics`.
- Extracted `HairpinPlanner` and `SlurTieLinker` from `NoteEditorBuider` so
  the builder and incremental edits share the same run/chain rules.
- Added `StaffEditor` helpers `rebuildHairpins`, `rebuildSlurTies`,
  `rebuildLyrics`; added `PositionedMusicalElement.clearSlurTies`.
- Added `TestEditModelSync` coverage for stem direction, bar style, hairpin,
  slur selection, tie selection, and lyrics: view identity, model/view state,
  selection preservation, and undo/redo.
- Updated the Phase 1 plan with Step 4b, `architecture/parsing-pipeline.md`
  sync lists/matrix, and `architecture/package-map.md` key classes.
- No production feature or user-visible behavior change.

# Verification

- `mvn -pl Macchiato-gui -Dtest=TestEditModelSync test` -> 12 tests, 0 failures.
- `mvn -pl Macchiato-gui test` -> 414 tests, 0 failures, 0 errors.
- `./bin/export_doc.sh` succeeded.
