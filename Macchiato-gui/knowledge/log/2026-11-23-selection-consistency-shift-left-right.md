---
type: Log
title: "2026-11-23 — Selection consistency: Shift+Left/Right now select the element on the correct side"
description: "Shift+Right was starting the selection from the element left of the cursor; Shift+Left was ending it one element too far left. Both now select the single element on their own side of the cursor."
---


**Status: DONE — 2026-11-23**

# Problem

`Shift+Right` and `Shift+Left` used the same `elementBeforeCursor` helper for
both the fixed anchor and the moving end. That made the first
selection asymmetric:

- `Shift+Right` started at the element **left** of the cursor, then moved right
  and ended with the element left of the new cursor — selecting two elements
  instead of only the element on the right.
- `Shift+Left`, from the same starting cursor, used the same anchor but ended a
  step further left — also spreading one element too far in the wrong direction.

# Fix

- Added `StaffEditor.elementAtCursor(position)`: the element at, or immediately
  to the right of, the cursor.
- Direction-aware first-step selection:
  - `selectRight` / `selectRightBar`: anchor = `elementAtCursor(before)`, end
    after move = `elementBeforeCursor(after)`.
  - `selectLeft` / `selectLeftBar`: anchor = `elementBeforeCursor(before)`, end
    after move = `elementAtCursor(after)`.
  - `selectToHome` / `selectToEnd`: use the boundary-appropriate side so the
    range includes the real first/last selectable element.
- The `Shift+Right`/`Shift+Left` single first-step selection now yields exactly
  one selected element on the expected side.

# Follow-up (same day): shrinking after changing direction

The first fix only handled creating/extending a selection. Reversing direction
still kept the old moving end (`Shift+Right` twice then `Shift+Left` left two
elements selected). Now selection updates are interval-based:

- Detect whether the cursor is on the right or left edge of the current range
  (`cursorAfterSelection` / `cursorBeforeSelection`).
- Moving back across an edge shrinks the interval by one; crossing the anchor
  clears the selection.

# Verification

- Added `TestSelectionManager.shiftRightAndShiftLeftSelectTheElementOnTheirSide`
  and `TestSelectionManager.shiftRightTwiceThenShiftLeftShrinksSelection`.
- `mvn -pl Macchiato-gui -am test` → `Tests run: 247, Failures: 0, Errors: 0`.

# Follow-up (same day): 1px selection padding

`StaffEditor.selectionBandRect` now pads the selection band by 1px on each side
in pixel space (symmetric even for sub-pixel element positions) so very thin
elements (e.g. a single bar line) still show a visible selection band. The
same band is used for painting and dirty-rect repaint, so both stay in sync.
