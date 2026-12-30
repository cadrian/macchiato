---
type: Log
title: "2026-12-30 — Tie hotkey UI sync and freshly entered note arc linking"
description: "Fixed stale tie toolbar state after `/` selection edits and linked incrementally entered notes to their model so tie arcs render immediately."
---

**Status: DONE — 2026-12-30**

- Root causes: `ScoreEditor.toggleTieOnSelection`/`toggleSlurOnSelection` did not notify UI listeners after selection-only edits; `SlurTieAction.syncState()` always read the global arm flag; and `EditAddNote` created view/model notes without `newNote.setModelElement(modelNote)`, so `SlurTieLinker.relink` skipped fresh notes until a later full rebuild.
- Fixes: selection edits now call `selectionChanged()` so toolbar listeners refresh; `SlurTieAction.syncState()` reflects selection state when a selection exists; `EditAddNote` links the inserted view note to its model note.
- Regression tests: `TestTieStepZero.tieOnFreshlyEnteredNotesRendersImmediately` and `slashActionNotifiesSelectionListenersAndSyncsState`.

## Follow-up: `/` ignored on shifted layouts

- Confirmed the active X11 layout is `fr`, where `/` requires Shift; the tie action only bound unmodified `VK_SLASH`.
- Added a secondary `Shift+Slash` key stroke to the tie action in `MainFrame`, so `/` reaches `SlurTieAction` on this layout.

## Follow-up: AZERTY shifted punctuation

- On the French AZERTY layout `.` is Shift+`;` and `/` is Shift+`:`.
- Added shifted physical-key bindings: `Shift+Period`/`Shift+Semicolon` for the dot action, and `Shift+Slash`/`Shift+Colon` for the tie action.

## Follow-up: layout-independent single-character shortcuts

- Added `CharacterShortcutDispatcher` in `gui.action` to match unmodified single-character actions by `KeyEvent.getKeyChar()` (case-insensitive) instead of physical key code + modifiers, skipping modified shortcuts and text-entry focus.
- Installed it from `MainFrame.setupKeyBindings()`; this covers AZERTY and any other layout where punctuation/digits require Shift or AltGr, while preserving physical bindings as fallback.

## Follow-up: Tab bar insertion

- Added `VK_TAB` to the character shortcut dispatcher so Tab inserts a bar when the score editor has focus instead of being consumed by Swing focus traversal.

## Follow-up: Tab inside dialogs

- `CharacterShortcutDispatcher` now requires the focused window to match the main frame's window before dispatching, so Tab navigates normally in open dialogs instead of inserting a bar in the background score.
