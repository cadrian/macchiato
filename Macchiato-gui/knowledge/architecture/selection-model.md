---
type: Architecture
title: "Macchiato-gui — Selection Model"
description: "Per-staff contiguous selection state, index boundaries, painting, cursor interaction, and cross-staff selection preservation."
---

# Selection state

Selection is per-staff and contiguous, owned by the package-private
`SelectionManager` inside each `StaffEditor`. It stores indices into the
staff's element list:

```mermaid
flowchart LR
    ANCHOR["anchor: fixed end"] --> RANGE["selected range: min(anchor, end) .. max(anchor, end)"]
    END["end: moving end (element left of cursor)"] --> RANGE
    RANGE --> CLAMP["exclude synthetic start bar at index 0"]
    CLAMP --> APPLIED["appliedFrom / appliedTo: currently painted range"]
    APPLIED --> QUERY["isSelected(element): index lookup against applied range"]
```

- `anchor` is the fixed end (`-1` means no selection).
- `end` is the moving end, tracked as the element just to the left of the
  cursor for left/right selection moves.
- The logical range is the inclusive closed range
  `[min(anchor, end), max(anchor, end)]`; the painted range is recorded in
  `appliedFrom` / `appliedTo` after clamping out the synthetic start bar at
  visual index `0`.
- There is no per-element `selected` flag. `MusicalElement.isSelected()` asks
  its `StaffEditor`; `StaffEditor.isSelected` finds the element's index by
  position via binary search and checks the painted range. Selection changes
  are therefore O(1) plus the dirty band repaint.
- `getSelectionFrom()` / `getSelectionTo()` return the clamped painted range
  used by selection-aware commands.

# Boundary semantics

`anchor` and `end` are boundary indices, not "the selected element" in every
case. For a single-step `Shift+Left` / `Shift+Right`:

- `anchor` and `end` differ by 1: `anchor` is the element left of the cursor
  before the move, `end` is the element left of the cursor after the move.
- The element just selected is `end`, not necessarily `min(anchor, end)`.

Selection-aware code therefore treats a range whose ends differ by one as a
single-element selection via its moving end, and only treats equal ends as a
preserved single selection. A logged range `[868..867]` from one `Shift+Left`
still means one selected element.

# Painting and hit ranges

`StaffEditor.selectionBandRect(from, to)` draws one contiguous band from the
left edge of the first selected element to the right edge of the last selected
element, full staff height, padded by one pixel. Elements draw on top in their
normal color. Elements whose selectable anchor is narrower than their drawn
content (for example `EndingElement` brackets) override
`getSelectionMaxX(...)` to return the selectable width while keeping
`getDrawMaxX(...)` for painting and culling.

# Keyboard and mouse interaction

```mermaid
sequenceDiagram
    actor U as User
    participant C as Cursor
    participant S as StaffEditor
    participant M as SelectionManager
    participant E as ScoreEditor
    U->>C: Shift+Left / Shift+Right / Ctrl+Shift+arrow
    C->>S: selectLeft/selectRight/selectRightBar/...
    S->>M: update anchor/end
    S->>M: markApplied(clamped from, to)
    S->>E: repaint dirty selection band union
    S->>E: selectionChanged -> listeners
    E-->>E: refresh toolbar/menu states
```

Selection is keyboard-driven. Left mouse click in edit mode positions the
cursor from the clicked staff/X/pitch (`ScoreEditor.positionCursorFromClick`)
and clears selection; dragging a range with the mouse is not implemented.

Selection commands operate on focused-staff selected elements in staff order.
`Ctrl+B` (`BeamAction`) beams selected flagged notes/chords (eighth or shorter)
into `FIRST..END`, toggles a selected complete/subrange group off, splits
affected old beam groups into valid remaining runs, and clears several
involved beam groups first (un-beam-all) before a subsequent `Ctrl+B` merges
the selection; it skips grace notes in mixed grace/normal selections, allows
selected rests as gaps, and ignores non-sounding selected elements; invalid
selections are no-ops without undo or dirty state.

`Ctrl+T` (`TupletAction`) applies/removes a tuplet on selected equal-duration
non-grace rhythmic elements (notes/chords/rests), skipping grace notes in mixed
selections: exactly 2 selected elements choose a 2-on-3 duplet (`notes=2`,
`time=3`, glyph `2`, positions `FIRST, END`), while 3 choose a 3-on-2 triplet
(`notes=3`, `time=2`, glyph `3`, positions `FIRST, MIDDLE, END`). Partial or
foreign tuplet metadata is rejected; exact complete groups toggle off. It is a
no-op without undo/dirty when invalid. Chords carry matching metadata on
`duration2`, and rests participate in timing and bracket rendering.

Selection-aware toolbar state is derived from the selected range and kept
separate from next-entry defaults: duration buttons reflect uniform selected
durations (neutral for mixed), accidental buttons reflect uniform selected
accidentals (neutral for mixed), and mixed-selection duration/accidental
commands are no-ops. Clearing a selection restores the insertion-default
button state.

Cross-staff selection preservation (`previousStaff` / `nextStaff`) captures
the X positions of the first and last selected elements, clears the old staff,
and asks the target `StaffEditor.tryPreserveSelectionByPosition` to recreate a
visually matching range by horizontal position. `ScoreEditor.rebuild()` uses
the same position-based restoration after structural edits and preserves
focused staff, cursor pitch/position, and selections.

Staff-scoped rebuilds (`ScoreEditor.rebuildStaff`) restore the new staff's
selection range silently (`StaffEditor.restoreSelectionSilently`); the enclosing
rebuild edit performs the single normal selection notification, avoiding a
duplicate selection change/repaint/toolbar scan per keypress. Selection
duration commands also skip the extra `refreshNoteEntryButtonState()` when the
edit's selection notification already refreshed the buttons. `MainFrame`'s
selection listener refreshes slur/tie/attribute/stem/hairpin controls, while
`ScoreEditor.selectionChanged()` owns note-entry button refresh (tab switches
still refresh note-entry controls explicitly).
