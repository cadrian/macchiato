---
type: Log
title: "MVC performance: incremental model-sync instead of full rebuild"
description: "Status: DONE — 2026-11-22 (follow-up to the MVC refactor)"
---


**Status: DONE — 2026-11-22** (follow-up to the MVC refactor)

# Why

The first MVC pass called `ScoreEditor.rebuild()` after every edit, clearing
and re-running `NoteEditorBuider.fillEditor` for the whole score. On a synthetic
3,000-note score that cost ~50–90 ms per keystroke, and it grows with score
size — unacceptable for editing real NWC-converted scores.

# What changed

- Edit actions went back to the existing fast, incremental **view cache**
  operations (`StaffEditor.insertNewNote`, `removeElementAt`, chord
  add/remove).
- The **model is still the source of truth**: each edit class now mutates the
  linked `nwc.model.Staff` in the same operation, before/alongside the view
  cache update.
- `StaffEditor` carries a `modelStaff` reference, set by `NoteEditorBuider`.
- `EditAddNote` / `EditRemoveElement` / `EditAddChordNote` /
  `EditRemoveChordNote` update the model element list (or chord noteheads) on
  execute and undo.
- `NoteHeadItem` exposes `getAccidental()` for the chord model sync.
- Model list remove helpers are guarded so sparse tie/accidental arrays (from
  parsed nwctxt) don't throw.

# Result

- No whole-score rebuild on edit; per-edit cost returns to the previous
  incremental O(n) with a small constant.
- Undo/redo tracks both model and view.
- Save uses the synchronized live model.

# Verification

- `mvn -pl Macchiato-gui test` → `Tests run: 233, Failures: 0, Errors: 0`.