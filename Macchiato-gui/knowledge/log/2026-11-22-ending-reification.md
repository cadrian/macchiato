---
type: Log
title: "Ending reification (GUI rendering)"
description: "Status: DONE — 2026-11-22"
---


**Status: DONE — 2026-11-22**

# Problem

After the load/round-trip fix, `Ending` was a real model element but a
no-op in the GUI builder: special endings (1st/2nd time brackets) were
parsed and saved but invisible.

# NWC semantics (authoritative, from included help `MNU_ADDSPCLENDING.htm`)

- An ending marks "this measure plays during specific iterations of a
  master repeat loop"; up to 7 numbered endings + a Default D.S./D.C.
  ending.
- The printed marker line covers only the first measure of the ending,
  with the number at its start.
- The 1st ending is closed by a `MasterRepeatClose` bar; endings are
  authored on all staves and print suppresses non-top staves.

User-provided specifics not in the help:
- Label convention: modern engraving (single `1.`, consecutive `1.–2.`,
  non-consecutive `1., 3.`), not NWC's concatenated form.
- Bracket height = 4, vertical offset = 0 (0 = top staff line), both in
  staff-position units. Not present in our nwctxt files, so defaults are
  current.
- Default D.S./D.C. ending is written in nwctxt as the token `D`
  (`|Ending|Endings:1,D`); displayed as a muted `D.` in editor mode,
  hidden in viewer mode.
- Optional non-NWC `text` attribute overrides the label when non-empty;
  it only exists in `.mgz`, never in nwctxt.

# Changes

- `Ending`: `endings` is now `List<String>` tokens (`"1"`..`"7"`, `"D"`),
  plus optional `text` override.
- `NwcTextParser`: `Endings:` is tokenized via `parseSpecial` so mixed
  `1,D` no longer fails in the number parser.
- `NwcModelBuilder.parseEnding`: reads string tokens.
- `MgzElementCodec`: ending array is now strings; `text` persisted.
- New `EndingElement` (`gui/editor/element`):
  - timeless; linked in `NoteEditorBuider` to the next `BarElement`;
  - draws first-measure horizontal bracket + right down-stroke and the
    computed/override label; `D.` uses muted color in editor and is
    hidden in viewer;
  - `getDrawMaxX` spans to the next bar so clip culling keeps the bracket.
- `MusicalEventVisitor.visitEndingElement` added; implemented in
  `MusicalEventsConstraintsSolver` (`Ending` comparable group) and
  `ScoreEditorBarsHeader` (no-op).

# Verification

- New `TestEndingParsing` (parse `1`, parse `1,D`, mgz round-trip of
  `text` override) → 3 tests, 0 failures.
- New `TestEndingElement` (ScoreEditor builds an `EndingElement` in the
  staff) → 1 test, 0 failures.
- `mvn -pl Macchiato-gui test` → `Tests run: 236, Failures: 0, Errors: 0`.

# Left for later

- No edit actions (insert/remove ending) yet.
- Bracket height/offset parsing + model fields once a real file carries
  them.
- Playback: ending-based repeat iteration filtering depends on
  master-repeat playback, still unimplemented.

# Follow-up (same day): `nwcCompat` label convention

- `Ending` gains `nwcCompat`, set `true` by the nwctxt parser and
  persisted in `.mgz` (default `false` for new/future endings).
- `EndingElement` uses the NWC label convention (`1.2.3.4.`) when
  `nwcCompat` is true; modern engraving otherwise. `text` still wins
  when non-empty.
- Tests updated: `TestEndingParsing` asserts parse sets `nwcCompat` and
  mgz preserves it.

# Follow-up (same day): bracket geometry

- Bracket top now anchors to the top of the reserved staff strip
  (`StaffEditor.getY()`, the upper margin), not the staff's first line.
- The horizontal bracket starts at the ending's own x (no longer shifted
  right past the label), and the label is drawn under the bracket line.
- Left vertical hook always drawn; right vertical hook only for closed
  endings (`|Ending|...|ClosedBracket:Y`). `ClosedBracket` now parsed and
  round-tripped in `.mgz`.
- `mvn -pl Macchiato-gui test` → `Tests run: 237, Failures: 0, Errors: 0`.

# Follow-up (same day): ending edit actions + dialog

- `S` inserts a Special Ending at the caret (no selection allowed), opening
  the new `SpecialEndingDialog`; `Alt+Enter` / `Ctrl+E` edits the single
  selected ending. Multi-selection or non-ending selection does nothing.
- `Ending` model gains `bracketHeight` (default 4) and `verticalOffset`
  (default 0), persisted in `.mgz` and used by `EndingElement`.
- New `InsertSpecialEndingAction` and `PropertiesAction` replace the stubs;
  `EditSpecialEnding` adds undo/redo on the model + rebuild.
- `mvn -pl Macchiato-gui test` → `Tests run: 239, Failures: 0, Errors: 0`.

# Follow-up (same day): single-selection detection for Properties

- `editSelectedElementProperties` used `anchor == end`; the real cursor
  selection stores `anchor`/`end` as boundaries, so one selected element
  usually means `anchor = end ± 1`. Now a single-step selection picks the
  most recently selected boundary (`end`), preserving the "one element
  only" rule for multi-element selections.
- `SpecialEndingDialog` exposes `NWC compatibility`; new endings default
  off, edited endings load their current flag.

# Follow-up (same day): dialog NWC compatibility flag

- `SpecialEndingDialog` exposes `NWC compatibility`; new endings default
  to off, edited endings load their current flag. `EndingElement` selects
  the NWC label convention (`1.2.3.4.`) only when the flag is on.

# Follow-up (same day): selection honors the anchor

- `MusicalElement` gains `getSelectionMaxX` (default = `getDrawMaxX`).
- `EndingElement` overrides it so selecting a special ending highlights only
  the description/label area, not the whole measure; painting still uses
  `getDrawMaxX` so the bracket remains the full measure length.