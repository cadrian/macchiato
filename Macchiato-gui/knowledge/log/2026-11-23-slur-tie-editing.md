---
type: Log
title: "2026-11-23 — Slur/Tie editing: selection toggle + global arm for next note"
description: "Implemented the edit half of slurs and ties: `;`/`/` now either arm a global next-note slur/tie mode (toolbar two-state buttons) or apply/toggle the slur/tie of a selection."
---


**Status: DONE — 2026-11-23**

# Problem

Slur/tie rendering and playback were already implemented (see
`2026-09-02-slurs-and-ties-rendering-midi-playback.md`), but editing was missing.
`;` (slur) and `/` (tie) were still `StubAction`s. The NWC keymap also had the
wrong keys for staccato/accent (`S`/`A` instead of `,`/`!`).

# Behavior implemented

- `;` / `/` are now two-mode commands, matching NWC:
  - **Selection present** — toggle the slur/tie flag on every selected sounding
    element (notes and chords); if all selected elements already carry the
    flag, the command clears it.
  - **No selection** — toggle the global arm state. While armed, the next note
    entered via Enter carries the slur/tie flag. The arm state is mirrored by
    new `Slur`/`Tie` two-state toolbar buttons.
- The toolbar buttons follow the same rule: clicking a button applies to the
  selection when one exists (without changing the arm state); otherwise it
  arms/disarms the next-note mode.

# Implementation

- `ToolBarActions` + `DefaultToolBarActions` gained `isSlur/setSlur/isTie/setTie`.
- New `gui/action/SlurTieAction` (`EditorAction`): dispatches between
  selection-apply and global arm-toggle.
- New `gui/editor/EditSlurTie`: mutates the model flags and rebuilds the view
  so `NoteEditorBuider` relinks arcs. Restores the selection by view index
  (flag changes don't move elements; `rebuild()`’s position-based preservation
  runs before the rebuilt layout has positions).
- New `gui/editor/EditAddArticulatedNote`: model-level note insert + full
  rebuild for slur/tie-armed note entry. Normal note entry keeps the existing
  fast incremental path.
- `ScoreEditor` exposed `hasSelection()`, `toggleSlurOnSelection()`,
  `toggleTieOnSelection()`, and `enterNote()` now reads the toolbar arm state.
- `MainFrame` added the `Slur`/`Tie` toggle buttons and keeps them in sync with
  the keyboard actions.

# Keymap fix

`Macchiato-gui/knowledge/nwc/keyboard-shortcuts.md` corrected:
- Staccato is `,` (comma), not `S`.
- Accent is `!` (exclamation mark), not `A`.
- Slur/Tie parity marked implemented; staccato/accent remain not implemented.

# Verification

- Added `TestScoreEditorEditing` coverage: armed slur/tie applies to the next
  entered note and survives undo; selection toggles slur/tie on and off.
- `mvn -pl Macchiato-gui test` → `Tests run: 243, Failures: 0, Errors: 0`.

# Known limitations

- Global arm currently applies to `Enter` (note entry) only, not to
  `Ctrl+Enter` chord-member entry.
- Rebuild-based arcs still rely on the same index mapping as the other edit
  classes (`viewIndex - 1`), so selection across multi-measure-rest views is
  not specially handled.

# Follow-up (same day): selection-aware toolbar state + SMuFL-style icons

- The `Slur`/`Tie` toolbar buttons now reflect the selected notes while a
  selection exists (`selected` = all selected sounding elements carry the
  flag), and fall back to the global arm state when the selection clears.
  `ScoreEditor` gained a selection-listener (`selectionChanged`) fired by
  `StaffEditor` on every selection mutation, and `MainFrame` refreshes the two
  buttons from it.
- Text labels replaced by `gui/main/SlurTieIcon`: the same SMuFL quarter-note
  glyph placement as the note-duration buttons, with the marking drawn in NWC
  style:
  - slur = red downward curve starting left of / under the notehead,
  - tie = red upward half arc starting just after the notehead.
  SMuFL has no visible single-glyph slur/tie (slurs/ties are defined as empty
  control glyphs), so only the note is a glyph; the marks themselves use the
  same quadratic geometry as the score renderer.
- Verification: `mvn -pl Macchiato-gui -am test` → `Tests run: 243, Failures: 0,
  Errors: 0`.

# Follow-up (same day): `; Enter Enter` while slur is armed

- `NoteEditorBuider` now flushes an open slur chain at the end of a staff that
  has no first-unslurred note (`flushSlurChainAtStaffEnd`). Previously entering
  two or more notes while the slur arm stayed active never produced a visible
  slur, because the normal builder flush only fires when the chain reaches a
  non-slurred note.
- `EditAddArticulatedNote` now restores the cursor after the rebuild's layout
  pass has applied (`rebuild(Runnable)`), instead of leaving the cursor at the
  pre-rebuild position. This fixes the erratic cursor jumps when entering
  several armed notes in a row.
- Added `TestScoreEditorEditing.slurArmedWhileActiveDrawsArcBetweenEnteredNotes`
  covering the `; Enter Enter` sequence.

# Follow-up (same day): chord-member entry + partial ties

- `ScoreEditor.enterChord()` now reads the toolbar slur/tie arm.
- New `EditAddArticulatedChordNote` handles armed chord-member entry:
  - tie arm sets the per-notehead tie of the newly added member (`replaceTie`),
    leaving the other chord members untied;
  - slur arm sets the chord-level slur (slurs are whole-chord in nwctxt).
- Selection tie edits now use per-notehead state (`setAllTies` / `hasAnyTie` /
  `isFullyTied`) and snapshot the full per-notehead tie state for undo, so a
  partially-tied selected chord UNSETS instead of tying every member.
- Armed chord-member addition on a lone `Note` now converts the model note to
  a chord (`new Chord(note)`) and restores the original `Note` on undo.
- Selection rules refined:
  - single selected note/chord: tie all noteheads;
  - multiple selected notes/chords: match noteheads pairwise by staff position
    and only tie the matched ones; the last selected element stays untied.
- `EditTieSelection` now stores/restores per-notehead tie state (not a single
  chord-wide boolean).
- `NoteEditorBuider` tracks intervening clefs per tie chain; a clef in the
  middle breaks the tie into two stubs, drawn by `PositionedMusicalElement`
  via `SlurTieArc.tieBreakClef`.
- `mvn -pl Macchiato-gui -am test` → `Tests run: 252, Failures: 0, Errors: 0`.

# Wrap-up (same day)

Slur/tie editing is complete. Selection consistency and non-preserve-width
anchor rendering, which came up while testing the toolbar, are tracked in
`2026-11-23-selection-consistency-shift-left-right.md` and
`2026-11-23-non-wide-anchor-elements.md`. Final suite: `Tests run: 252`.
