---
type: Log
title: "2026-12-28 — Octave cursor, stem/beam direction, selection move"
description: "Implemented Ctrl+Up/Down octave cursor moves, Shift+Up/Down stem/beam direction edits with toolbar buttons and global insert state, and Ctrl+Shift+Up/Down selected-note movement."
---


**Status: DONE — 2026-12-28**

# Behavior implemented

- `Ctrl+Up` / `Ctrl+Down` move the cursor pitch by one octave (±7
  diatonic staff positions) and cancel the current selection.
- `Shift+Up` / `Shift+Down` toggle the `StemDirection` attribute (`UP` /
  `DOWN` / `AUTO`) on selected `Note`/`Chord` elements; if all selected
  elements already have that direction, it clears them to `AUTO`.
  Without a selection it toggles the global insert direction used for the next
  entered note.
- `Ctrl+Shift+Up` / `Ctrl+Shift+Down` move selected `Note`/`Chord` elements up
  or down one staff position (±1), including chord primary and secondary
  positions; accidentals are unchanged.
- Toolbar: two stem/beam direction buttons added after the existing Slur/Tie
  buttons, matching the NWC note-toolbar ordering. They reflect the selection
  when one exists (all UP / all DOWN highlighted), otherwise the global insert
  state. Existing Slur/Tie buttons were left untouched.
- New notes entered while the global stem direction is `UP`/`DOWN` inherit it;
  `AUTO` keeps the default automatic behavior.

# Implementation

- `ActionId` / `CursorMoveAction`: `CURSOR_UP_OCTAVE`, `CURSOR_DOWN_OCTAVE`.
- `Cursor` / `ScoreEditor`: `octaveUp` / `octaveDown` (±7 staff steps) and
  `cursorUpOctave` / `cursorDownOctave` clearing selection.
- New `StemDirectionAction` replaces the `NOTE_STEM_UP` / `NOTE_STEM_DOWN`
  stubs in `MainFrame`; `NotesMenu` entries reuse the existing IDs.
- New `MoveSelectionAction` registered for `Ctrl+Shift+Up/Down`.
- New undoable edits `EditStemDirection` and `EditMoveSelection`; both rebuild
  the view and restore the selection by staff index/range.
- `ToolBarActions` / `DefaultToolBarActions` gained global
  `getStemDirection` / `setStemDirection`.
- `ScoreEditor`: selection stem queries/toggles, selection movement, and
  global stem direction applied on note insert. `EditAddArticulatedNote`
  carries the stem direction for model-path inserts.
- New `StemDirectionIcon` draws the black notehead + red arrow toolbar icons.
- `MainFrame`: added the two toolbar toggle buttons, selection-aware state
  refresh, and global insert-state toggling.

# Verification

- Added `TestScoreEditorEditing` coverage for octave cursor + selection clear,
  stem direction selection toggle + undo/redo, selected note/chord position
  shift + undo/redo + selection restore, and armed global stem direction on
  note insert.
- `mvn -pl Macchiato-gui -am test` → `Tests run: 282, Failures: 0, Errors: 0`.

# Follow-up: cursor drift across rebuild

`ScoreEditor.rebuild()` restored the cursor through `Cursor.setPosition`, which
snaps to `StaffEditor.getClosestPosition`. Newly rebuilt view elements have not
been laid out yet, so this snapped the cursor back to `0.0` after every
stem-direction or selection-move edit. `Cursor.restorePosition` now restores
the exact recorded position without snapping; rebuild uses it for cursor
preservation. Added `cursorStableDuringStemAndSelectionEdits` covering caret and
selection stability both immediately and after the background layout settles.

# Follow-up: toolbar icon harmonization

`StemDirectionIcon` now reuses the same SMuFL quarter-note glyph rendering as
`SlurTieIcon` (same font size and placement, so identical notehead size) and
draws the red stem arrow with the same 1.2f stroke thickness as the slur/tie
red markings. The down icon uses the same glyph/arrow rotated 180 degrees.
Follow-up tweak per screenshot: red stem stroke reduced to `1.0f`, arrowhead
enlarged (width `7.0`, height `5.5`) without thickening the stem.
Clip the SMuFL note glyph to its notehead so its black stem does not show
under the red arrow. The arrow stem now draws with sub-pixel double coordinates
(not integer-rounded), keeping it 1px wide and aligned to the notehead's stem
attachment edge. The arrow is now drawn below the notehead (notehead z-order on
top), and the arrow tip is shortened to `7.5` so the up and down glyphs share
the same top and bottom pixel rows.

Verification: `mvn -pl Macchiato-gui -am test` → `Tests run: 282, Failures: 0,
Errors: 0`.

# Follow-up: Ctrl+Shift moves non-note elements too

`EditMoveSelection` now moves any `VisibleElement` vertical position as well as
notes/chords (including chord secondary positions). Selection priority is:
notes > other elements (dynamics, dynamic variance, etc.) > rests; only the
highest-priority category present in the selection moves. Elements with no
existing position get a position 0 added on move and cleared on undo. Added
coverage for mixed note/dynamic/variance/rest selections.

Verification: `mvn -pl Macchiato-gui -am test` → `Tests run: 313, Failures: 0,
Errors: 0`.

# Follow-up: bar lines priority and style cycling

Bar lines are the lowest Ctrl+Shift priority (notes > other elements > rests >
bar lines). When barlines are the active selected category, Ctrl+Shift+Down
cycles each selected bar's `BarStyle` forward through `BarStyle.values()`
(Single -> Double -> Broken Single -> ... -> Transparent -> wrap) and Up cycles
backward; undo/redo and selection restoration use `EditBarStyle`.

Verification: `mvn -pl Macchiato-gui -am test` → `Tests run: 314, Failures: 0,
Errors: 0`.
