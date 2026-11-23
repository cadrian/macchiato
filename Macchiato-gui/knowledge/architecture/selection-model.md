---
type: Architecture
title: "Selection Model"
description: "Current as of 2026-11-22."
---


**Current as of 2026-11-22.**

# Model

Selection is a per-staff contiguous range of element indices. It lives in
`StaffEditor.SelectionManager`:

- `anchor` — the fixed end of the selection (`-1` = none).
- `end` — the moving end, the element just to the left of the cursor.
- The selected/painted range is the **inclusive** closed range
  `[min(anchor, end), max(anchor, end)]`, stored as
  `appliedFrom`/`appliedTo`.
- The synthetic start bar (visual index `0`) is excluded.

There is **no per-element `selected` flag** anymore. `MusicalElement.isSelected()`
asks its `StaffEditor`, which derives membership from `appliedFrom/appliedTo`
via a binary search on element position.

# Important gotchas

**`anchor` and `end` are boundary indices, not "the selected element".**

For a single keystroke (`Shift+Left` / `Shift+Right`):

- `anchor` and `end` differ by 1 (`anchor` = the element left of the cursor
  *before* the move, `end` = the element left of the cursor *after* the move).
- The one element the user just selected is **`end`**, not `min(anchor,end)`.

Consequences for actions:

```java
if (anchor == end) {
    selectedIndex = anchor;                 // preserved/restored single selection
} else if (Math.abs(anchor - end) == 1) {
    selectedIndex = end;                    // normal single-step selection
} else {
    // multi-element selection -> out of scope for now
}
```

- A selection range of `[868..867]` logged from one `Shift+Left` still means a
  single element selection; the selected index is `867` (`end`).
- Do **not** test `anchor == end` to detect a single-element selection.

# Painting

`StaffEditor.selectionBandRect(from, to)` draws one contiguous band from the
left edge of the first selected element to the right edge of the last selected
element, full staff height. Elements draw on top in their normal color.

For elements whose selectable anchor is narrower than their drawn content
(e.g. `EndingElement` bracket spans a whole measure but the object is the
description), `MusicalElement.getSelectionMaxX(...)` returns the anchor width;
`getDrawMaxX(...)` keeps returning the full drawn extent for painting/culling.

# Cross-staff preservation

`previousStaff`/`nextStaff` capture the X positions of the first and last
selected elements, clear the old staff, then call
`StaffEditor.tryPreserveSelectionByPosition` to restore the selection by
horizontal position on the target staff.

# Mouse selection

Not implemented. Selection is keyboard-only for now.