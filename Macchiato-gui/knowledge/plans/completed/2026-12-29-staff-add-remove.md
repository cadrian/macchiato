---
type: Plan
title: "Implement Add/Delete/Move Staff (Ctrl-A, Ctrl-D, Ctrl-Shift-PgUp/PgDown)"
description: "Status: IMPLEMENTED (2026-12-29). Replace the staff add/delete/move stubs with undoable editor operations, keyboard shortcuts, focus handling, and tests."
---

**Status: IMPLEMENTED** (2026-12-29, user-approved).

# Goal

Implement working staff management in Macchiato-gui:

- `Ctrl-A` adds a new empty staff at the bottom and moves focus to it.
- `Ctrl-D` removes the focused staff and moves focus to a neighboring staff.
- `Ctrl-Shift-PgUp` / `Ctrl-Shift-PgDown` move the focused staff up/down
  and keep focus on the moved staff.
- All operations are undoable/redoable like other editor edits.
- The last remaining staff cannot be deleted.

# Context

- `ActionInitializer` currently registers `STAFF_ADD` and `STAFF_DELETE` as
  `StubAction`s with accelerators `Ctrl-A` and `Ctrl-D`.
- `StaffMenu` already exposes both actions.
- `Score` only supports `addStaff(Staff)` / reading staffs; no insert/remove
  helper exists.
- `ScoreEditor` rebuilds the view from the `Score` model via
  `NoteEditorBuider`, and already has focus navigation (`previousStaff`,
  `nextStaff`, `setFocusedStaff`).

# Design

## 1. Model helpers

- Add `Score.insertStaff(int index, Staff staff)`, `Score.removeStaff(int index)`
  (or `removeStaff(Staff)`), and `Score.moveStaff(int from, int to)` helpers,
  keeping staff order and calling `reconcileProperties()` on insertion.
- No serialization format changes are needed; `.mgz` and nwctxt loading already
  persist staff order and staff content.

## 2. Undoable staff edit

- Add an undoable edit (for example `EditStaff`) that records the operation
  (insert/remove), staff index, and `Staff` instance:
  - execute: insert/remove in `Score`, rebuild editor, restore/set focus to the
    affected staff or its neighbor;
  - undo: reverse the model change, rebuild, restore sensible focus;
  - redo: replay the operation.
- Add `ScoreEditor.addStaff()`, `ScoreEditor.removeFocusedStaff()`, and
  `ScoreEditor.moveFocusedStaff(int delta)`, creating a fresh empty `Staff`
  with default properties/instrument/lyrics. Add appends at the bottom of the
  score.
- New staff has no elements, matching a blank score staff; subsequent
  clef/key/time entries use existing insert flows.
- After add, focus the new bottom staff; after delete, focus the previous staff
  if it exists, otherwise the next staff (new index 0); after move, focus stays
  on the moved staff at its new index.
- Move is a no-op at the top/bottom boundary; undo/redo restores staff order
  and focus consistently.
- Guard deletion when `score.getStaffCount() <= 1` (no-op / action disabled).
- Keep undo manager and dirty-state tracking consistent with other edits.

## 3. Actions and shortcuts

- Replace the `STAFF_ADD` / `STAFF_DELETE` / `STAFF_MOVE_UP` / `STAFF_MOVE_DOWN`
  stubs in `ActionInitializer` with real actions:
  - `AddStaffAction`, `Ctrl-A`;
  - `DeleteStaffAction`, `Ctrl-D`;
  - `MoveStaffUpAction`, `Ctrl-Shift-PgUp`;
  - `MoveStaffDownAction`, `Ctrl-Shift-PgDown`.
- Keep `StaffMenu` entries and mnemonics.
- Override action enablement where practical: Delete Staff disabled with one
  staff; Move Up/Down disabled at top/bottom boundaries.

## 4. Tests

- Model tests for staff insert/remove/move ordering.
- Editor tests:
  - add creates an empty staff at the bottom, updates view/model, focuses it,
    and undo/redo restores the original staff list;
  - delete removes the focused staff, focuses the correct neighbor, and
    undo/redo restores order;
  - delete on a single-staff score is rejected;
  - move up/down reorders staffs, preserves focus on the moved staff, handles
    boundary no-ops, and supports undo/redo;
  - action registration exposes real add/delete/move actions with the expected
    accelerators (`Ctrl-A`, `Ctrl-D`, `Ctrl-Shift-PgUp/PgDown`).
- Run `mvn -q -pl Macchiato-gui test`.

## 5. Documentation

- Append a dated `knowledge/log/` entry after tests pass.
- Update the plan status and relevant mock/roadmap entries if needed.

# Confirmed decisions

1. Add Staff appends the new staff at the bottom.
2. New Staff starts empty, like the blank score editor default.
3. Staff move uses `Ctrl-Shift-PgUp` / `Ctrl-Shift-PgDown`.
