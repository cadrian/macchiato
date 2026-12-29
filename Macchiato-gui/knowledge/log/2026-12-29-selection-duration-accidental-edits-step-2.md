---
type: Log
title: "Note duration/accidental plan step 2: toolbar buttons and numeric keys"
description: "Status: DONE — 2026-12-29 (numeric keys 0-9 and toolbar duration/accidental buttons share selection-aware commands while preserving insertion defaults)"
---

**Status: DONE — 2026-12-29**

# What changed

- Confirmed numeric key mapping:
  - `0`/`3` Quarter, `1` Whole, `2` Half, `4` Eighth, `5` Sixteenth,
    `6` Thirty-second; numpad mirrors.
  - `7` Natural, `8` Flat, `9` Sharp; numpad mirrors.
  - 64th is now a real `SelectNoteDurationAction` with no numeric accelerator.
- `SelectNoteDurationAction` / `SelectAccidentalAction` now delegate to
  `ScoreEditor.selectDuration` / `selectAccidental`, which applies the
  selection edit (`EditDuration` / `EditAccidentals`) when a selection exists
  and updates insertion defaults otherwise.
- `NoteDurationButtons` / `NoteAccidentalButtons` keep independent insertion
  defaults (`getSelectedDuration`/`getSelectedAccidental`) and expose display
  selection methods (`showSelection`), allowing mixed selections to show no
  selected button without corrupting insertion state.
- Wired toolbar button click handlers in `MainFrame` to the same editor
  commands; added selection/tab refresh hooks (`refreshNoteEntryButtons`) and
  `ScoreEditor.refreshNoteEntryButtonState`.
- Mixed duration/accidental selections remain neutral/no-op and preserve
  insertion defaults.
- Added `TestNoteEntryShortcuts` and `TestNoteEntryButtons` covering bindings,
  selection edits, uniform/mixed no-ops, insertion-default independence, and
  button click handlers.
- Updated `nwc/keyboard-shortcuts.md`, `architecture/action-system.md`, and
  `architecture/selection-model.md`.

# Verification

- `mvn -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestNoteEntryShortcuts,TestNoteEntryButtons test` -> 5 tests, 0 failures.
- `mvn -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestActionRegistry,TestEnterNoteAction test` -> 15 tests, 0 failures.
- `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 449 tests, 0 failures, 0 errors.
- `./bin/export_doc.sh` succeeded.
