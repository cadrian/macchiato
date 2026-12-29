---
type: Log
title: "Note duration/accidental plan step 3: duration augment and diminish shortcuts"
description: "Status: DONE — 2026-12-29 (DurationStepAction binds +/- to step selected or insertion durations with uniform-selection guard and clamps)"
---

**Status: DONE — 2026-12-29**

# What changed

- Added `ActionId.NOTE_DURATION_AUGMENT` / `NOTE_DURATION_DIMINISH`.
- Added `DurationStepAction` with `AUGMENT` (`+` = `Shift+=` or keypad add) and
  `DIMINISH` (`-` = minus or keypad subtract) bindings; no conflict with `=`
  grace or `Ctrl+=`/`Ctrl+-` zoom.
- Added `ScoreEditor.stepSelectedDuration(int)`: uniform selected durations step
  one `NoteDuration` value with clamping at whole/64th; mixed selections are
  no-op; no selection steps the next-entry duration default.
- Registered both actions in `ActionInitializer`.
- Extended `TestNoteEntryShortcuts` for bindings/conflict checks and
  `TestNoteEntryButtons` for insertion-default and note/rest/chord selection
  stepping, mixed-selection no-op, and clamp behavior.
- Updated `nwc/keyboard-shortcuts.md` and `architecture/action-system.md`.

# Verification

- `mvn -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestNoteEntryShortcuts,TestNoteEntryButtons test` -> 6 tests, 0 failures.
- `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 450 tests, 0 failures, 0 errors.
- `./bin/export_doc.sh` succeeded.
