---
type: Log
title: "2026-11-01 - Backspace removes the element left of the cursor"
description: "Bound VK_BACK_SPACE to a new removeLeftElement keyboard action (KeyActions, NoopGuiActions, ApplicationContext, and ScoreEditor.KeyActionsImpl, the latter wiring an undoable edit into the undo manager). "
---


Bound `VK_BACK_SPACE` to a new `removeLeftElement` keyboard action (`KeyActions`, `NoopGuiActions`, `ApplicationContext`, and `ScoreEditor.KeyActionsImpl`, the latter wiring an undoable edit into the undo manager). `StaffEditor.removeLeftElement(Cursor, zoom)` removes the element immediately to the left of the cursor's insertion point — the element at `getInsertionIndex(position) - 1` — returning `null` (a no-op) when the cursor sits at or before the anchored header.

The removal reuses the insertion-index and header notions now factored out of `insertNewNote` into `getInsertionIndex` and `getHeaderCount`. Removal shifts every later element backwards by the removed element's `getDuration()`, which is `0` for timeless elements (barlines, time signatures, tempo/dynamic/pedal markings) and the note's tick duration for timed elements — one rule covering both. A new `EditRemoveElement` undoable edit re-inserts the element (shifting forwards) on undo.

The anchored header (synthetic start bar, initial clef/key/time signature) is protected from deletion. Known edge cases deferred: multi-bar rests are a start+end pair and would need removal as a pair; the closing bar at the far right is currently reachable as a "left element". `TestNoteRemove` covers timed and timeless removal, undo, and header protection. `mvn -pl Macchiato-gui test`: 197 tests passed.

# Follow-up: time signature removal + a freeze

Removing a time signature did not work: `removeLeftElement` reused the insertion-index helper, which clamps to the anchored header, so the "left element" always resolved to the header's last element and the guard then rejected it. It also let the index point before element 0 at the far left. The removal now uses its *unclamped* insertion index and protects only the synthetic start bar (element 0) — clef, key signature and time signature are removable, but a note still cannot be inserted before them. Removing the *initial* time signature works the same as a mid-score change: the cursor sits on the element after it.

A freeze was also reported. Two root causes were fixed:

1. The insertion/removal shift loops maintained `timedElements` incrementally by moving whole lists with `remove`/`put`, which overwrote colliding keys and lost elements sharing a start time; a later removal then dereferenced a missing key (NPE) or the map silently diverged. All four shift paths (`insertNewNote`, `removeElementAt`, `undoRemoveElementAt`, `undoInsertNewNote`) now only change element start times and call `rebuildTimedElements()` to rebuild the map from the list.
2. `ScoreLayout.solve` had an uncapped outer `do/while` loop (only the inner solvers were capped at 200). It now bails out after `nt + 1` outer iterations with a warning, so a non-converging constraint set can no longer spin forever.

`TestNoteRemove` gained a time-signature removal case. `mvn -pl Macchiato-gui test`: 198 tests passed.

# Correction: insert at the cursor, not after a "header"

The earlier note-insertion section modelled the staff as having an anchored *header* (start bar + clef + key/time signature) that a note could never precede. That is wrong versus NWC: **NWC inserts at the cursor, period**, and leaves musical correctness to the composer — the tool does not forbid inserting a note before a clef/key/time signature.

`getInsertionIndex` therefore no longer clamps to the leading timeless elements. It now returns the cursor's slot clamped only to stay right of the synthetic start bar (`Math.max(1, insertIndex)`) — the start bar is the single structural left edge; the clef, key signature and time signature are ordinary elements that an inserted note may precede (and shift). `getHeaderCount()` is removed. `TestNoteInsert` now asserts the note lands right after the start bar (before the clef) and that a note can be inserted directly before a time signature.

# Single source of truth: dropped the redundant tick index

`StaffEditor` kept the score twice — as the ordered `elements` list and again as `timedElements`, a `NavigableMap<Long,List<MusicalElement>>` keyed by tick. That second container was re-indexing by a key that isn't a total order (a clef, key, time signature and the first note can all sit at tick 0), so it collapsed distinct elements and then silently lost them — the direct cause of the earlier corruption. Its only reader, `getClosestTick`, was dead code (never called), and the render path never touched it (`drawContent` scans `elements`; the clef/key overlay uses `clefKeyCache`).

`timedElements`, `getClosestTick` and `rebuildTimedElements()` are removed. `elements` is now the single source of truth for ordering; the shift loops in `insertNewNote`/`removeElementAt`/`undoRemoveElementAt`/`undoInsertNewNote` only adjust element start times, no longer maintaining a parallel index. Tick remains a per-element attribute, and `position` remains a layout-derived value.

Reinstate a tick index later **only** as a derived, invalidated cache (built lazily, read-only between edits) if an actual O(log n) tick lookup ever shows up in the hot path. `mvn -pl Macchiato-gui test`: 198 tests passed.

# Follow-up: cursor position after backspace

`EditRemoveElement` re-positioned the cursor to the removed element's stale `getPosition()`, which `getClosestPosition` then snapped to whichever neighbour happened to be nearest — off by one for timeless element (barline/time signature) removals, since those don't shift ticks and leave the cursor's old x "empty". It now re-positions to the **successor** (the element immediately right of the removed one, captured before removal) whose position is re-derived after relayout; when nothing was to the right (removed the last element), it falls back to the new last element.

# Performance: insert/remove felt slow

Insert/remove re-layouts the entire score on every keystroke. Two cheap first steps were applied in `ScoreEditor.computePreferredSize`:

- The 3-level nested `invokeLater` chain was flattened into a single `invokeLater` (revalidate/repaint and the cursor callback now run in the same event), removing several EDT hops of added latency.
- A `LOGGER.info` line times the three layout phases (`build=` `solve=` `sizes=`, in ms) so the bottleneck can be measured in the GUI.

(`StaffGrouping.compute` was checked and is O(staves), so caching it was dropped as negligible.)

Next step, driven by the measurements: if `solve` dominates, pursue incremental relayout (an insert/remove at tick `T` leaves the `< T` prefix invariant and shifts the `≥ T` suffix by a roughly constant amount, so only a local window needs re-solving); if `build` dominates, reduce the per-edit allocation in `buildTimeMap` and the constraint-solver construction.

# Follow-up: defer the full layout to a background thread

The first incremental-relayout attempt (persist solved positions, re-solve the suffix) was found incorrect — the suffix diverged from a full solve by a constant offset (the left margin + group indent), because the suffix seed could not reproduce the inter-slice relaxation's content end at the boundary (`currentPositionDelta` and the `next` relationships that the edit itself perturbs). It was reverted.

Instead the layout is now **deferred off the EDT**: `ScoreLayout.solve` only computes positions (thread-safe, writes the already-`volatile` position fields) and returns the time slices; a new `ScoreLayout.apply` pushes bar positions to the header. `ScoreEditor.computePreferredSize` runs `solve` on a single daemon `macchiato-layout` thread and applies `setSizes` + revalidate/repaint back on the EDT via `invokeLater`, with a `layoutRunning`/`layoutDirty` guard to coalesce edits that land mid-solve.

This makes insert/remove feel immediate and position-independent (the EDT no longer blocks on the O(score) solve), while keeping the full solve for correctness. It does not yet reduce the *total* work on the worker thread — O(local) relayout would still need a correct persisted-state/delta design, deferred for now.

# Chord noteheads: Ctrl+Enter / Ctrl+Backspace

Ctrl+Enter (`enterChord`, previously a stub) now adds a notehead to the chord immediately to the left of the cursor; Ctrl+Backspace (`removeChordNote`, added to `KeyActions` and bound to the key) removes one. Both are no-ops when the left element is not a chord (a rest, barline, clef, etc.), and: for insert, when a notehead already sits at the cursor's staff position; for remove, when none does or when it is the chord's last notehead. `PositionedMusicalElement` gained `getNoteHeads`, `isRest`, `hasNoteHeadAt`, `getNoteHeadAt`, `insertItem` and `removeItem`; two small undoable edits (`EditAddChordNote`, `EditRemoveChordNote`) handle undo/redo.

The background layout (previous section) made position-based tests racy, so `ScoreEditor.awaitLayout()` was added to deterministically drain the layout chain, and the editor-based tests (`TestNoteInsert`, `TestNoteRemove`, `TestChordNote`, `TestLayoutBenchmark`) call it after building the editor.

# Follow-up: chord stem correctness after notehead edits

Three bugs surfaced once chords became editable, all rooted in state that was `final` because the element was previously read-only:

1. **`refreshLayout` only cleared `itemsDown`, not `itemsUp`.** Every re-layout accumulated stale noteheads in the up side, so drawing (and the stem-Y range) used ghost noteheads. Both lists are now cleared before the solver runs.
2. **The stem side/pitch was `final` on `NoteHeadItem`.** `stemPosition` is now mutable (`setStemPosition`), and `PositionedMusicalElement.recomputeStem()` re-derives the side from the noteheads (whole → no stem; explicit UP/DOWN → fixed side; AUTO → the furthest notehead from the middle, matching `NoteEditorBuider.furthestPosition`) and applies it uniformly. It is invoked from `addItem`/`insertItem`/`removeItem`.
3. **`ChordLayout`'s stem-down voicing was wrong.** For a stem-down chord with a "second" (adjacent pitches), `assignRun` placed the opposite-stem (lowest) notehead at `+noteheadWidth` (right) instead of `-noteheadWidth` (left), and `stemX` used `min(position)` (which then included that opposite notehead). `assignRun` now uses `-noteheadWidth` for stem-down, and `stemX` uses `max(position)` for both sides, so the stem lands on the boundary between the opposite note (left) and the stem-side notes (right). `TestChordLayout.testSecondIntervalStemDown` was updated to assert the corrected left placement.

# Follow-up: bar-level and home/end cursor movement

Added four cursor shortcuts: **Ctrl+Left/Right** jump to the previous/next measure bar (landing just before/after it), and **Home/End** go to the start/end of the staff.

`StaffEditor` gained `getNextBarPosition`/`getPreviousBarPosition` (find the nearest `BarElement` past/before the cursor and return `getNextPosition`/`getPreviousPosition` of its position, falling back to `getEndPosition`/`getStartPosition`) and `getStartPosition`/`getEndPosition`. `Cursor` gained `leftBar`/`rightBar`/`home`/`end`, wired through `KeyActions`, `NoopGuiActions`, `ApplicationContext` (Ctrl+Left/Right, and `VK_HOME`/`VK_END`) and `ScoreEditor.KeyActionsImpl`. `TestCursorBar` covers the jumps and the boundary fallbacks.
