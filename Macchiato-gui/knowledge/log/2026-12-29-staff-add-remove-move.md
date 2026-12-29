---
type: Log
title: "2026-12-29 — Staff add/remove/move (Ctrl-A, Ctrl-D, Ctrl-Shift-PgUp/PgDown)"
description: "Implemented undoable add/delete/move staff operations with focus management, boundary guards, action enablement, and tests."
---

**Status: DONE — 2026-12-29**

- Model: added `Score.insertStaff`, `Score.removeStaff`, and `Score.moveStaff`.
- Editor: added `EditStaff` undoable edit, `ScoreEditor.appendStaff` (appends empty staff at bottom), `removeFocusedStaff` (refuses last staff), and `moveFocusedStaff` (no-op at boundaries). Focus moves to the new bottom staff after add, the neighboring staff after delete, and stays on the moved staff after move; undo/redo restores staff order and focus.
- Actions: replaced `STAFF_ADD`, `STAFF_DELETE`, `STAFF_MOVE_UP`, `STAFF_MOVE_DOWN` stubs with `StaffEditAction`, keeping `Ctrl-A`, `Ctrl-D`, `Ctrl-Shift-PgUp`, `Ctrl-Shift-PgDown`. Action enablement tracks focus and boundaries.
- Tests: `TestStaffEditing` covers append/remove/move, undo/redo, last-staff guard, boundary no-ops, and action enablement.
- Docs: updated roadmap staff checklist; moved plan to `plans/completed/2026-12-29-staff-add-remove.md`.

Verification: `mvn -q -pl Macchiato-gui test` → `Tests run: 402, Failures: 0, Errors: 0`.
