---
type: Log
title: "2026-12-30 — Articulations Step 1: staccatissimo and marcato actions"
description: "Wired staccatissimo and marcato into selection-aware actions, toolbar buttons, and entry defaults."
---

**Status: DONE — 2026-12-30**

- Replaced the marcato/staccatissimo stubs with `NoteAttributeAction` instances in `MainFrame` using existing `^` and `'` shortcuts and selection-aware `EditArticulation`.
- Added toolbar toggle buttons with custom `NoteAttributeIcon` glyphs, entry-state booleans, enable/disable/reset handling, and `ToolBarActions`/`DefaultToolBarActions` support.
- `ScoreEditor.entryArticulations` now includes staccatissimo and marcato for note/chord entry.
- Updated armed articulation entry test.
- Verification: `TestScoreEditorEditing`, `TestNoteEntryButtons`, `TestNoteEntryShortcuts`, `TestActionRegistry` (42 tests) pass.
