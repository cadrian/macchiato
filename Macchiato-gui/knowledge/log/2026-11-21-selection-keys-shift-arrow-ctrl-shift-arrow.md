# Selection Keys — Shift+Arrow, Ctrl+Shift+Arrow

**Date**: 2026-11-21  
**Status**: Implemented, all 219 tests passing

## What was missing

Macchiato-gui had no selection system at all. The cursor could navigate and insert notes, but there was no way to highlight a group of elements for future operations (beam, triplet, cut, copy, etc.). NWC relies heavily on selection for many commands.

## Design decisions

### Selection model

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

### Visual feedback

- Added `ThemeColor.SELECTION` as semi-transparent background tints:
  - Light theme: `new Color(25, 118, 210, 60)` — blue at ~24% alpha
  - Dark theme: `new Color(144, 202, 249, 80)` — light blue at ~31% alpha
- `StaffEditor.drawContent()` draws a single contiguous semi-transparent `SELECTION` rectangle spanning from the left edge of the first selected element to the right edge of the last selected element, covering the full staff height. Elements draw on top in their normal color, so staff lines and noteheads stay readable.
- `AbstractMusicalElement.getColor()` was **not** changed — elements keep their normal foreground color when selected. Only the background tint distinguishes selection.
- Playback highlight (`isPlaying()`) still renders in `ThemeColor.PLAY_HIGHLIGHT` on top of everything.

### Keyboard bindings (matching NWC)

| Shortcut | Action |
|---|---|
| `Shift+Right` | Extend selection right by one element |
| `Shift+Left` | Shrink selection left by one element |
| `Ctrl+Shift+Right` | Extend selection to next measure boundary |
| `Ctrl+Shift+Left` | Shrink selection to previous measure boundary |
| `Shift+End` | Select from anchor to end of staff |
| `Shift+Home` | Select from anchor to start of staff |

- The cursor **moves** during shift+arrow selection. This keeps it visible (restarts the blink timer) and triggers viewport scrolling when the cursor approaches the edge.
- Any plain (non-shift) cursor move, note entry, chord edit, element removal, staff change, or mouse click clears the selection.

### Core helper

`elementBeforeCursor(double position)` — returns the element index just to the left of the given cursor position. Used to compute both the anchor (on first shift+arrow) and the moving end (after every cursor move).

### Implementation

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
- `ScoreEditor.java` — delegates selection methods; `clearSelection()` on all cursor moves, staff nav, and mouse clicks
- `StaffEditor.java` — core selection logic; `drawContent()` draws contiguous selection rectangle; all edits clear selection

### Clearing selection on edits

`clearSelection()` is called at the start of every edit path:
- `StaffEditor.enterNote()`, `enterChord()`, `removeChordNote()`, `removeLeftElement()`
- `StaffEditor.insertNewNote()`, `removeElementAt()`, `undoRemoveElementAt()`, `undoInsertNewNote()`
- `ScoreEditor.cursorUp/Down/Left/Right/LeftBar/RightBar/Home/End`
- `ScoreEditor.previousStaff()`, `nextStaff()`, `setFocusedStaff()`, `positionCursorFromClick()`

This prevents stale selections from surviving structural changes.

## Open questions / future work

- **Cross-staff selection**: Not supported. Changing staff clears the selection, matching NWC behavior.
- **Mouse-based selection**: Not implemented. A future shift+click extension could add this.
- **Selection-dependent actions**: `Cut`, `Copy`, `Beam`, `Triplet`, etc. are still stubs. The next step is to enable them when `hasSelection()` is true.
