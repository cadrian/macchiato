---
type: Log
title: "Architecture refactoring step 2: shared rebuild-edit base"
description: "Status: DONE — 2026-12-29 (centralized rebuild-only edit behavior, no behavior change)"
---

**Status: DONE — 2026-12-29**

# What changed

- Added package-private `AbstractRebuildEdit` (extends `AbstractUndoableEdit`)
  to own the `ScoreEditor` reference, optional source-staff selection snapshot
  and restore, and `rebuild()` / `rebuild(afterLayout)` helpers.
- Migrated all 16 model-mutate-then-rebuild edit classes to extend the base and
  use its rebuild helpers:
  `EditAddArticulatedChordNote`, `EditAddArticulatedNote`, `EditArticulation`,
  `EditBarStyle`, `EditDots`, `EditElement`, `EditHairPin`, `EditLyrics`,
  `EditMoveSelection`, `EditSlurTie`, `EditSpecialEnding`, `EditStaff`,
  `EditStaffProperties`, `EditStemDirection`, `EditSustainPedal`,
  `EditTieSelection`.
- Removed duplicated selection snapshot/restore methods and local editor/
  selection fields from the migrated classes.
- Updated `architecture/parsing-pipeline.md` and
  `architecture/package-map.md` to document `AbstractRebuildEdit`.
- No production feature or user-visible behavior change.

# Verification

- `mvn -pl Macchiato-gui -Dtest=TestEditModelSync,TestElementInsertEdit,TestScoreEditorEditing,TestStaffPropertiesEdit,TestTextAndPageSetupEditing test` -> 36 tests, 0 failures.
- `mvn -pl Macchiato-gui test` -> 408 tests, 0 failures, 0 errors.
- `./bin/export_doc.sh` succeeded.
