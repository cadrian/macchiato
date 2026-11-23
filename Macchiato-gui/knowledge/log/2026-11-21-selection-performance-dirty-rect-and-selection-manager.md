---
type: Log
title: "Selection Performance — Dirty-Rect Repaint + SelectionManager"
description: "Date: 2026-11-21 Status: Implemented, all 222 tests passing"
---


**Date**: 2026-11-21  
**Status**: Implemented, all 222 tests passing

# Problem

`Shift+Arrow` (and `Ctrl+Shift+Arrow`) selection felt sluggish during key
repeat. Each keystroke:

1. Called `scoreEditor.repaint()` (the no-arg override), which repaints the
   **entire visible viewport** (all staves, all elements, all staff-line tiles)
   **and** the staves header — even though only the focused staff's selection
   band changed. This discarded the clip-culling work from the 2026-08-31
   dirty-rect design, at ~30 Hz key repeat.
2. Did O(n) flag churn: `applySelection()` cleared `selected` on *every*
   element, then re-set the range; `clearSelection()` looped every element too.
3. Issued a redundant paint pair: `cursor`'s small dirty repaint, immediately
   followed by the full repaint.

# Root cause of the flag churn (and why the flag can go away)

`isSelected()` was **never read during drawing**. The selection is painted as a
single rectangle in `StaffEditor.drawContent()` computed from the
`selectionAnchor`/`selectionEnd` index range. The per-element `selected`
boolean was write-only state — set to true/false in `applySelection` /
`clearSelection` / `tryPreserveSelectionByPosition`, never consumed. The
contiguous index range already tracked by `StaffEditor` was the real source of
truth.

# Design decisions

| Decision | Choice | Why |
|---|---|---|
| Selection state | New `SelectionManager` owning a contiguous index range (`anchor`, `end`) plus the currently-painted range (`appliedFrom`, `appliedTo`) | The selection is always a closed index range `[min(anchor,end), max(anchor,end)]`; no per-element state needed |
| Element membership | `AbstractMusicalElement.isSelected()` delegates to `staff.isSelected(this)`, which binary-searches the element's position to its index and range-checks | Elements keep an `isSelected()` API for future selection-dependent rendering/actions, but no stored flag; O(log n) read, O(1) write |
| Flag churn | Removed `setSelected(boolean)` from `MusicalElement`, removed the `selected` field from `AbstractMusicalElement` | Updating selection is now O(1) regardless of staff size |
| Repaint | `applySelection`/`clearSelection` compute the selection band rectangle (`selectionBandRect(from,to)`) and `repaint(union(oldBand, newBand))` via `repaint(Rectangle)` | Only the focused staff's selection band repaints; skips the staves-header repaint that the no-arg `repaint()` override triggers |
| Band geometry | `selectionBandRect` is the single source for both drawing and dirty-rect math | The repaint region matches the painted fill exactly (including multi-bar/beam `getDrawMaxX` overhang) |

# Architecture

- **`SelectionManager`** (new, package-private) — pure state: `anchor`, `end`,
  `appliedFrom`, `appliedTo`; `hasSelection()`, `isSelected(int)`, setters and
  `markApplied`/`clear`. No Swing, no element list, no per-element mutation.
- **`StaffEditor`** — owns a `SelectionManager`; `isSelected(MusicalElement)`
  resolves element → index via the existing `ELEMENT_POSITION_COMPARATOR`
  binary search, then range-checks. `selectionBandRect(from,to)` replaced the
  inline rectangle math in `drawContent` and is reused for dirty rects.
- **`AbstractMusicalElement`** — `isSelected()`→`staff.isSelected(this)`;
  `selected` field removed.
- **`MusicalElement` / `MusicalElementQuery`** — `setSelected` removed from the
  interface and stub.

# Files changed

- `gui/editor/SelectionManager.java` (new)
- `gui/editor/MusicalElement.java` — drop `setSelected`
- `gui/editor/MusicalElementQuery.java` — drop `setSelected` stub
- `gui/editor/element/AbstractMusicalElement.java` — drop `selected` field;
  `isSelected()` delegates to staff
- `gui/editor/StaffEditor.java` — `SelectionManager` field; `selectionBandRect`
  + `repaintDirty`; `applySelection`/`clearSelection` now dirty-rect repaint;
  `isSelected(MusicalElement)`; select\* methods use manager setters
- `gui/editor/TestSelectionManager.java` (new) — manager range membership,
  membership derived from range, shift+right extension

# Open questions / future work

- The cursor still issues its own small dirty repaint during `cursor.right`
  before `applySelection` repaints the band; both are valid dirty regions and
  Swing coalesces them, but they could be merged into one request.
- `isSelected(MusicalElement)` is O(log n) (binary search by position). Fine
  for now since nothing reads it during painting; if selection-dependent
  per-element rendering is added later, provide an O(1) element→index map in
  the manager rather than per-element flags.

# Follow-up: bars header NPE before first layout

Running the app surfaced a latent `NullPointerException` in
`ScoreEditorBarsHeader.drawContent` (`barPositions.size()`). The header can be
painted (on the EDT) before the background layout finishes and calls
`setTimeSlices` on the EDT, so `barPositions` was still `null`. `getBarCount`
and `getBarPosition` already guarded null, but `drawContent` did not.

Fix: initialize `barPositions = new ArrayList<>()` at the field declaration,
so it is never null. Empty-list behavior matches the existing null guards
(zero bars, `getBarPosition` returns 0). All 222 tests still pass.

# Follow-up: cross-staff (Page Up/Down) focus repaint

`setFocusedStaff` did a full `repaint()` on every staff change, so holding
Page Up / Page Down (cross-staff selection preservation) redraw the entire
visible viewport at key-repeat rate. The only pixels that change are the
previously focused staff band (un-highlight), the newly focused staff band
(highlight), the cursor, and the staves-header label.

Fix: `setFocusedStaff` now repaints `union(oldStaffBand, newStaffBand)` via
`repaint(int,int,int,int)` (a full-width horizontal band per staff, matching
`drawBackground`'s `fillWidth`), then repaints `stavesHeader` explicitly. Added
`staffBand`/`repaintFocus` helpers. Cross-staff selection preservation
(`tryPreserveSelectionByPosition` + `findClosestElementIndex`, both O(log n))
was already cheap and is unchanged.

Regression test `nextStaffPreservesSelectionByPosition` added to
`TestSelectionManager` (two identical staves; focus upper, select, nextStaff,
assert old cleared and new preserved). 223 tests pass.
