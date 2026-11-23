---
type: Log
title: "Selection Keys — Shift+Arrow, Ctrl+Shift+Arrow"
description: "Date: 2026-11-21 Status: Implemented, all 219 tests passing"
---


**Date**: 2026-11-21  
**Status**: Implemented, all 219 tests passing

# What was missing

Macchiato-gui had no selection system at all. The cursor could navigate and insert notes, but there was no way to highlight a group of elements for future operations (beam, triplet, cut, copy, etc.). NWC relies heavily on selection for many commands.

# Design decisions

## Selection model

- Each `MusicalElement` now carries a `selected` boolean (added to `AbstractMusicalElement`).
- `StaffEditor` tracks two indices:
  - `selectionAnchor`: the fixed end of the selection (-1 = none)
  - `selectionEnd`: the moving end, always the element just to the left of the cursor (-1 = none)
- Selected elements = indices in the closed range `[min(anchor, end), max(anchor, end)]`.
- The synthetic start bar (element index 0) is excluded from selection.

**The algorithm is intentionally minimal:**

```java
if (!hasSelection()) {
    selectionAnchor = elementBeforeCursor(cursor.getPosition());
}
cursor.move();                           // cursor moves exactly as it always does
selectionEnd = elementBeforeCursor(cursor.getPosition());
applySelection();                        // highlight [min, max], skip element 0
```

No direction-aware logic. No special cases for leftward vs rightward. The cursor moves normally, and the highlighted region is simply everything from `selectionAnchor` to the element just left of wherever the cursor landed.

## Visual feedback

- Added `ThemeColor.SELECTION` as semi-transparent background tints:
  - Light theme: `new Color(25, 118, 210, 60)` — blue at ~24% alpha
  - Dark theme: `new Color(144, 202, 249, 80)` — light blue at ~31% alpha
- `StaffEditor.drawContent()` draws a single contiguous semi-transparent `SELECTION` rectangle spanning from the left edge of the first selected element to the right edge of the last selected element, covering the full staff height. Elements draw on top in their normal color, so staff lines and noteheads stay readable.
- `AbstractMusicalElement.getColor()` was **not** changed — elements keep their normal foreground color when selected. Only the background tint distinguishes selection.
- Playback highlight (`isPlaying()`) still renders in `ThemeColor.PLAY_HIGHLIGHT` on top of everything.

## Keyboard bindings (matching NWC)

| Shortcut | Action |
|---|---|
| `Shift+Right` | Extend selection right by one element |
| `Shift+Left` | Shrink selection left by one element |
| `Ctrl+Shift+Right` | Extend selection to next measure boundary |
| `Ctrl+Shift+Left` | Shrink selection to previous measure boundary |
| `Shift+End` | Select from anchor to end of staff |
| `Shift+Home` | Select from anchor to start of staff |

- The cursor **moves** during shift+arrow selection. This keeps it visible (restarts the blink timer) and triggers viewport scrolling when the cursor approaches the edge.
- Any plain (non-shift) cursor move, note entry, chord edit, element removal, or mouse click clears the selection.
- Staff change via `Page Up` / `Page Down` **preserves** the selection when possible (see Cross-staff selection below).

## Cross-staff selection preservation

When changing staff with `Page Up` / `Page Down`:
1. Capture the **start and end positions** of the current selection (the X positions of the first and last selected elements).
2. Clear the old staff's selection.
3. Change to the target staff (cursor placed at the closest horizontal position, pitch reset to 0).
4. On the new staff, find the elements whose positions are closest to the captured start/end positions via `findClosestElementIndex()`.
5. If a non-empty range results, select those elements and place the cursor just after the last selected element.

This is **position-based**, not index-based: staves with different element counts but similar measure layouts will highlight the same visual region. If staff A has a dense measure with 12 elements and staff B has a sparse measure with 4 elements, both occupying the same horizontal span, the selection will cover the corresponding elements on each staff.

**Cases when selection cannot be kept:**
| Case | Reason |
|---|---|
| Target staff has ≤1 element | Only the synthetic start bar (index 0) exists, which is excluded from selection. |
| No element in the target staff is near the captured positions | `findClosestElementIndex` returns indices that fall entirely outside the valid selectable range after clamping. |
| No selection existed on the old staff | Nothing to preserve. |

## Core helper

`elementBeforeCursor(double position)` — returns the element index just to the left of the given cursor position. Used to compute both the anchor (on first shift+arrow) and the moving end (after every cursor move).

## Implementation

New files:
- `SelectRightAction.java`
- `SelectLeftAction.java`
- `SelectRightBarAction.java`
- `SelectLeftBarAction.java`
- `SelectToEndAction.java`
- `SelectToHomeAction.java`

Modified files:
- `AbstractMusicalElement.java` — `selected` flag, `isSelected()`, `setSelected()`
- `MusicalElement.java` — interface adds `isSelected()` / `setSelected()`
- `MusicalElementQuery.java` — stub implementations of new interface methods
- `ThemeColor.java` — `SELECTION` entry with light/dark variants
- `ActionId.java` — six new action IDs
- `ActionInitializer.java` — registers all six new actions
- `ScoreEditor.java` — delegates selection methods; `clearSelection()` on all cursor moves and mouse clicks; `previousStaff`/`nextStaff` preserve selection across staves when possible
- `StaffEditor.java` — core selection logic; `drawContent()` draws contiguous selection rectangle; `findClosestElementIndex()` + `tryPreserveSelectionByPosition()` for position-based cross-staff preservation; all edits clear selection

## Clearing selection on edits

`clearSelection()` is called at the start of every edit path:
- `StaffEditor.enterNote()`, `enterChord()`, `removeChordNote()`, `removeLeftElement()`
- `StaffEditor.insertNewNote()`, `removeElementAt()`, `undoRemoveElementAt()`, `undoInsertNewNote()`
- `ScoreEditor.cursorUp/Down/Left/Right/LeftBar/RightBar/Home/End`
- `ScoreEditor.positionCursorFromClick()`

`setFocusedStaff()` no longer unconditionally clears selection; callers that need clearing (`positionCursorFromClick`) do it explicitly.

This prevents stale selections from surviving structural changes.

# Open questions / future work

- **Mouse-based selection**: Not implemented. A future shift+click extension could add this.
- **Selection-dependent actions**: `Cut`, `Copy`, `Beam`, `Triplet`, etc. are still stubs. The next step is to enable them when `hasSelection()` is true.

# Follow-up (2026-11-22)

- This log's original "selected boolean" description is **stale**. Selection is
  now range-based via `SelectionManager`; there is no per-element flag.
  `MusicalElement.isSelected()` derives from the applied range.
- The anchor/end boundary semantics documented above are the part the Ending
  edit missed: for a single-step selection `|anchor - end| == 1` and the just
  selected element is `end`.
- Reference: `architecture/selection-model.md`.
