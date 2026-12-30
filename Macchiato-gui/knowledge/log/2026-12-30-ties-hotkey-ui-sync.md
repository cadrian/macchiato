---
type: Log
title: "2026-12-30 — Tie hotkey UI sync and freshly entered note arc linking"
description: "Fixed stale tie toolbar state after `/` selection edits and linked incrementally entered notes to their model so tie arcs render immediately."
---

**Status: DONE — 2026-12-30**

- Root causes: `ScoreEditor.toggleTieOnSelection`/`toggleSlurOnSelection` did not notify UI listeners after selection-only edits; `SlurTieAction.syncState()` always read the global arm flag; and `EditAddNote` created view/model notes without `newNote.setModelElement(modelNote)`, so `SlurTieLinker.relink` skipped fresh notes until a later full rebuild.
- Fixes: selection edits now call `selectionChanged()` so toolbar listeners refresh; `SlurTieAction.syncState()` reflects selection state when a selection exists; `EditAddNote` links the inserted view note to its model note.
- Regression tests: `TestTieStepZero.tieOnFreshlyEnteredNotesRendersImmediately` and `slashActionNotifiesSelectionListenersAndSyncsState`.
