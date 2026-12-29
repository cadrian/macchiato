---
type: Log
title: "2026-12-29 — Element dialogs validate with Enter; cursor advances after insert"
description: "ElementDialog now sets OK as the default button so Enter validates from any focusable field; generic element insertion now repositions the cursor past the newly inserted element after layout."
---

**Status: DONE — 2026-12-29**

- `ElementDialog` now calls `getRootPane().setDefaultButton(okButton)`, so pressing Enter in the element dialog validates/accepts (matching the keyboard workflow of the other dialogs) while Escape still cancels.
- `EditElement` accepts an optional post-layout callback. `ScoreEditor.insertElement` uses it to move the cursor past the inserted element after rebuild/layout, including timeless elements such as clefs at the start of a new staff. Undo/redo rebuilds keep the existing cursor position.
- Tests: added `TestDialogPanels.elementDialogUsesOkAsDefaultButton` and `TestElementInsertEdit.cursorMovesPastInsertedElement`.

Verification: `mvn -q -pl Macchiato-gui test` → `Tests run: 393, Failures: 0, Errors: 0`.
