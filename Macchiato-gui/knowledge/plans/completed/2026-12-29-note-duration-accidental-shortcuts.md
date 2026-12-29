---
type: Plan
title: "Selection-aware duration, accidental, and numeric shortcut editing"
description: "Completed plan: selection-aware duration and accidental edits, numeric key/toolbar mapping, and +/- duration augmentation/diminution."
---

# Status

**COMPLETED** (2026-12-29, user-approved) — Steps 1–3 implemented, tested, and
committed. Follow-up latency work is tracked in
`plans/completed/2026-12-29-selection-key-performance.md`.

# Goal

Complete the missing note-editing gestures so toolbar buttons, numeric keys,
and `+/-` work consistently in both modes:

- **Selection present**: edit selected notes/chords/rests (undoable, layout- and
  view-synchronized).
- **No selection**: update the next-entry defaults shown by the toolbar, preserving
  existing insertion behavior.

Deliverables:

1. Numeric keys `0`–`9` mapped to the corresponding duration/accidental toolbar
   buttons (numpad equivalents too).
2. Change note/rest duration on selection using duration buttons and `0`–`6`.
3. Add/remove accidentals on selection using accidental buttons and `7`–`9`.
4. Augment/diminish selected durations with `+`/`-`.

# Current state and gaps

- `NoteDurationButtons` and `NoteAccidentalButtons` only maintain toolbar
  insertion state. In `MainFrame` the buttons are added to the toolbar without
  listeners, so clicking them does not edit a selection.
- `SelectNoteDurationAction` and `SelectAccidentalAction` only call
  `NoteDurationButtons.select(...)` / `NoteAccidentalButtons.select(...)`; they
  do not consult the active selection.
- `ScoreEditor.enterNote()`, `enterChord()`, and rest insertion read
  `getSelectedDuration()` / `getSelectedAccidental()` as insertion defaults.
- Selection edits already have a pattern to follow:
  - `ScoreEditor.isXOnSelection(...)` / `toggleXOnSelection(...)` with
    `selectedSoundingElements(...)` and `selectedDurationObjects(...)`.
  - `EditDots`, `EditArticulation`, `EditStemDirection`, `EditHairPin`; edits
    that change layout use `AbstractRebuildEdit` and preserve selection.
- Model support:
  - `Duration.setDuration(NoteDuration)` changes the value while dots/tuplets
    remain separate fields.
  - `SoundingElement` has `setAccidental` / `removeAccidental` /
    `setCourtesyAccidental`; `Chord` adds `duration2`, `positions2`, and
    `accidental2`/`courtesyAccidental2` fields.
  - Existing accidental setters insert at the index (`add(index, ...)`) rather
    than replacing an existing notehead value; in-place selection edits need
    explicit replace/clear helpers to avoid list shifting and sparse-list
    corruption.
- Current shortcuts:
  - `ActionInitializer` maps `1`–`6` to whole through 32nd durations and
    `7`/`8`/`9` to natural/flat/sharp; `0` is unused; 64th is a stub without
  an accelerator.
  - `+`/`-` are unbound (zoom uses `Ctrl++`/`Ctrl+-`); `=` is already assigned
    to grace entry, so `+` must use `Shift+=`/keypad add without conflicting.
  - `knowledge/nwc/keyboard-shortcuts.md` documents a different NWC numeric
    duration mapping; it must be updated to the agreed Macchiato mapping.

# Proposed behavior and decisions

Confirm these defaults during review before coding:

## Key mapping (confirmed)

| Key | Duration / accidental |
|---|---|
| `0` | Quarter |
| `1` | Whole |
| `2` | Half |
| `3` | Quarter |
| `4` | Eighth |
| `5` | Sixteenth |
| `6` | Thirty-second |
| `7` | Natural (press again to unset) |
| `8` | Flat (press again to unset) |
| `9` | Sharp (press again to unset) |
| `+` / keypad `+` | Augment selected duration one step longer |
| `-` / keypad `-` | Diminish selected duration one step shorter |

- Keys `0` and `3` both select Quarter (existing NWC-style mapping).
- Sixty-fourth remains available from the duration toolbar button but has no
  numeric key binding.
- Numpad `0`–`9` mirrors the number-row keys.
- Double sharp/double flat toolbar buttons remain selection-aware and clickable;
  they do not need numeric keys unless requested later.

## Duration edits

- Selection present: duration buttons and `0`–`6` set `Duration.getDuration()`
  on every selected note/rest duration object **only when all selected
  durations are uniform**:
  - Uniformity guard: all duration targets returned by
    `selectedDurationObjects(...)` (selected notes/rests and both chord
    `Duration`/`Duration2` when present) must have the same current
    `NoteDuration`. If any selection mixes durations (including mismatched
    chord voices), the command is a **no-op**: no model mutation, no undo entry,
    no dirty change, and no change to the insertion default.
  - When uniform, set `Duration.getDuration()` on every target; preserve
    dotted/tuplet fields and change only `NoteDuration`.
  - If a selected chord has a second duration (`duration2`), update it too so
    both chord voices keep valid durations; confirm if only the primary duration
    should change instead.
- No selection: keep existing insertion-default behavior (select the toolbar
  button; next entered note/chord/rest uses it).
- Toolbar display for a mixed-duration selection is neutral/no duration button
  selected; clicking a duration or pressing `0`–`6` leaves the model untouched
  and does not overwrite the insertion default.
- Toolbar state: when a selection exists, buttons reflect whether all selected
  durations match; mixed selections clear/neutralise the duration indicator
  without losing the independent next-entry default. Mixed selections are a
  no-op for duration buttons and `0`–`6` (see uniformity guard above).

## Accidental edits

- Selection present: accidental buttons and `7`/`8`/`9` toggle the requested
  accidental on selected sounding elements (notes and chords; rests and timeless
  elements are ignored) **only when all selected accidental targets are
  uniform**:
  - Uniformity guard: every target notehead of the selected sounding elements
    (primary positions and, for chords, secondary `positions2`; including
    `null`/absent vs explicit `NATURAL` as distinct values) must currently have
    the same accidental value. If the selection has mixed accidentals (or mixed
    accidental states across chord voices), the command is a **no-op**: no
    model mutation, no undo entry, no dirty change, and no change to the
    insertion default.
  - If a selection contains no sounding elements (e.g. rests only), accidental
    commands are also a no-op.
  - Recommended scope: all noteheads of each selected chord (primary positions
    and secondary `positions2`), not just the first notehead; confirm.
  - When uniform: if every target notehead already has the requested accidental,
    remove the accidental (clear it and its courtesy flag); otherwise set the
    requested accidental on all target noteheads, preserving existing courtesy
    flags when replacing a different accidental.
  - `7` Natural, `8` Flat, and `9` Sharp each toggle: pressing the same key/button
    again on a uniform selection whose targets already carry that accidental
    unsets it (removal), rather than keeping it selected.
- No selection: preserve current insertion-default selection/toggle behavior
  (`NoteAccidentalButtons.select`).
- Toolbar state: selected state reflects all-match on selection, or insertion
  default when there is no selection; mixed accidental selections show no
  accidental selected. Clicking an accidental button or pressing `7`/`8`/`9`
  with mixed accidentals leaves the model untouched and does not overwrite the
  insertion default.

## Augmentation / diminution

- `+`: step each selected duration object one `NoteDuration` step longer
  (`SIXTY_FOURTH -> THIRTY_SECOND -> SIXTEENTH -> EIGHTH -> QUARTER -> HALF ->
  WHOLE`); clamp at `WHOLE`.
- `-`: step one step shorter; clamp at `SIXTY_FOURTH`.
- Proposed consistency rule: apply the same uniform-duration guard as `0`–`6`
  (mixed selections are a no-op) unless review prefers stepping each selected
  element independently; confirm during review.
- Preserve dotted/tuplet values and selection; update chord `duration2` when
  present, consistent with duration-button edits.
- With no selection, step the next-entry duration default instead of doing
  nothing (confirm; alternative is no-op without selection).
- Keep `Ctrl+=` / `Ctrl+-` zoom shortcuts intact; bind bare `+`
  (`Shift+=`, keypad add) and `-` (minus, keypad subtract).

# Implementation steps

## Step 1: model conflict-free accidentals and duration/accidental selection edits

- Status: DONE
- Commit message: `Add selection duration and accidental edits`

- Add safe model helpers for in-place accidental updates:
  - `SoundingElement.replaceAccidental(index, accidental)` and
    `replaceCourtesyAccidental(index, courtesy)` / clear helper.
  - `Chord.replaceAccidental2(index, accidental)` and
    `replaceCourtesyAccidental2(index, courtesy)` / clear helper.
  - Handle sparse/empty lists without shifting existing notehead values;
    preserve existing list shapes and clear courtesy when removing.
- Add `NoteDuration.longer()` / `shorter()` (clamped) plus focused model tests
  for boundaries, or equivalent package helper if model API changes are
  undesired.
- Add `EditDuration` (or `EditDurations`) extending `AbstractRebuildEdit`:
  snapshot old `NoteDuration` values for the selected `Duration` objects,
  execute/undo/redo, preserve selection via base helper.
- Add `EditAccidentals` extending `AbstractRebuildEdit`: snapshot old
  accidental/courtesy values for each target notehead (primary + chord second
  voice), apply set/remove, restore on undo/redo.
- Add selection helpers on `ScoreEditor`:
  - `isDurationOnSelection(NoteDuration)`,
    `areSelectedDurationsUniform()` (all selected duration targets share one
    `NoteDuration`),
    `changeDurationOnSelection(NoteDuration)` (returns null/no-op when not
    uniform),
    `stepDurationOnSelection(int direction)` (for `+/-`; same guard if approved).
  - `isAccidentalOnSelection(Accidental)`,
    `areSelectedAccidentalsUniform()` (all selected notehead accidental values
    are identical),
    `toggleAccidentalOnSelection(Accidental)` (returns null/no-op when not
    uniform or no sounding elements).
  - Reuse/extend `selectedDurationObjects(...)`; add selected notehead target
    collection for accidental operations.
- Tests:
  - `TestEditModelSync` / new focused test for duration edit on note, rest, chord
    primary+secondary duration; dots/tuplets preserved; undo/redo and selection
    preserved; view/layout timing updates.
  - Mixed-duration selection no-op tests: note+rest with different durations,
    chord with mismatched primary/secondary durations, and mixed selection
    buttons/hotkeys: no model mutation, no undo entry, no dirty change, and
    insertion default unchanged; uniform selection applies to every target.
  - Accidental toggle/remove on note and multi-note chord (both voices),
    uniform selection replacement/removal, courtesy preservation/clearing,
    undo/redo and view `PositionedMusicalElement`/`NoteHeadItem` rebuild;
    sparse-list replace tests.
  - Mixed-accidental selection no-op tests: different accidentals across notes,
    `null` vs explicit `NATURAL`, mixed chord primary/secondary noteheads, and
    rests-only selection: no model mutation, no undo entry, no dirty change, and
    insertion default unchanged; uniform selection applies to every target.
  - `NoteDuration.longer()/shorter()` boundary tests.

- Docs: update `architecture/parsing-pipeline.md` edit-sync table with the new
  edit classes and model helpers; update `architecture/package-map.md` if new
  helper classes are added.

- Verification: `TestEditModelSync`, new duration/accidental edit tests,
  `TestAttributeMidiRendering`, `TestScorePlayerVisitor`.

## Step 2: toolbar buttons and numeric keys share selection-aware commands

- Status: DONE
- Commit message: `Wire numeric keys and toolbar note duration/accidental actions`

- Update `SelectNoteDurationAction` / `SelectAccidentalAction` to delegate
  through the editor (or a shared command helper) so selection edits and
  insertion defaults use the same path as toolbar buttons.
- Wire `NoteDurationButtons` and `NoteAccidentalButtons` button clicks in
  `MainFrame` to the same selection-aware commands; no duplicate logic.
- Add state refresh hooks in `MainFrame`:
  - `refreshDurationButtons(editor)` and `refreshAccidentalButtons(editor)`
    called from `refreshEditorControls` / tab changes / selection listeners.
  - Keep insertion defaults (`insertDuration`, `insertAccidental`) independent
    from selection-display state so clearing a selection restores the intended
    next-entry button state.
  - Allow duration buttons to show no selection for mixed selections (adjust
    `NoteDurationButtons` button group/selection API while retaining
    `getSelectedDuration()` insertion semantics).
- Update numeric key bindings to the confirmed mapping:
  - `0` and `3` Quarter, `1` Whole, `2` Half, `4` Eighth, `5` Sixteenth,
    `6` Thirty-second (+ numpad mirrors).
  - `7` Natural, `8` Flat, `9` Sharp (+ numpad mirrors), each toggling off on
    repeat for a matching selection.
  - Sixty-fourth duration remains a toolbar action with no numeric accelerator;
    remove the conflicting 64th stub shortcut if not otherwise needed.
- Tests:
  - `TestActionRegistry` (metadata/registrations), new focused
    `TestNoteEntryShortcuts` (all 0–9 + numpad point to expected
    duration/accidental actions, including both `0` and `3` -> Quarter and
    `7`/`8`/`9` -> Natural/Flat/Sharp).
  - Selection-aware duration/accidental button and action tests using
    `ScoreEditor` + `NoteDurationButtons`/`NoteAccidentalButtons` (mixed
    selection display, mixed-selection duration no-op, mixed-accidental no-op,
    insertion default preserved after selection clears, no-selection insertion
    state unchanged).
  - Verify existing `TestNoteInsert`, `TestEnterNoteAction`,
    `TestScoreEditorEditing`, and `TestActionRegistry`.

- Docs: update `nwc/keyboard-shortcuts.md` numeric keys/popup entry table to the
  confirmed mapping (`0`/`3` Quarter, `1` Whole, `2` Half, `4` Eighth,
  `5` Sixteenth, `6` Thirty-second; `7`/`8`/`9` Natural/Flat/Sharp; 64th has no
  numeric shortcut) and note parity; update `architecture/action-system.md` and
  `architecture/selection-model.md` if selection command hooks change.

- Verification: focused action/editor tests, `TestNoteInsert`,
  `TestEnterNoteAction`, `TestAttributeMidiRendering`, full module suite.

## Step 3: augment/diminution shortcuts

- Status: DONE
- Commit message: `Add duration augment and diminish shortcuts`

- Add `AugmentDurationAction` / `DiminishDurationAction` (or one direction-based
  action with explicit IDs/names) using the selection edit path from Step 1;
  no-selection behavior steps the insertion duration.
- Register IDs (`NOTE_DURATION_AUGMENT`, `NOTE_DURATION_DIMINISH`) and bind
  `+` (`Shift+=` / keypad add) and `-` (minus / keypad subtract); verify no
  conflict with `=` grace or `Ctrl+=` / `Ctrl+-` zoom.
- Tests:
  - `+`/`-` on note/rest/chord selected durations, clamps at whole/64th,
    dotted/tuplet preservation, chord second duration, undo/redo/selection.
  - No-selection changes insertion default; action registration/keyboard
    binding tests.
- Docs: update `nwc/keyboard-shortcuts.md` and `architecture/action-system.md`;
  note the mapping difference from NWC reference if applicable.

- Verification: focused augment/diminution tests, `TestEditModelSync`,
  `TestNoteInsert`, `TestActionRegistry`, full module suite; `./bin/export_doc.sh`.

# Guardrails

- Keep toolbar button state and insertion defaults separate from transient
  selection display; never let inspecting a selection corrupt the next entered
  note's duration/accidental.
- Selection edits must be undoable/redoable and preserve selection (use
  `AbstractRebuildEdit` where duration/timing affects layout).
- Do not modify MIDI playback/layout behavior beyond model changes already
  expected by duration/accidental edits; verify with MIDI/rendering tests.
- Preserve existing stubs/IDs where possible; only add/replace action IDs
  deliberately and update `ActionRegistry`/menus/tests accordingly.
- Update both the Nwc keyboard reference and action-system architecture docs so
  shortcut documentation does not conflict with the actual bindings.

# Outcome

- Selection-aware duration edits (`EditDuration`) and accidental edits
  (`EditAccidentals`) with uniform-selection guards, mixed-selection no-ops,
  chord `duration2`/secondary-voice coverage, undo/redo, and selection
  preservation.
- Safe accidental replace helpers on `SoundingElement`/`Chord`; clamped
  `NoteDuration.longer()`/`shorter()`.
- Numeric keys/toolbar buttons share selection-aware commands while preserving
  independent insertion defaults: `0`/`3` Quarter, `1` Whole, `2` Half, `4`
  Eighth, `5` Sixteenth, `6` Thirty-second; `7` Natural, `8` Flat, `9` Sharp;
  64th toolbar-only.
- `+`/`-` duration step actions with clamping and mixed-selection no-op.
- Focused tests: `TestSelectionDurationAccidentalEdits`, `TestNoteDuration`,
  `TestNoteEntryShortcuts`, `TestNoteEntryButtons`; full suite green at 450 tests.
- Known follow-up: numeric-key latency on large selections (separate active
  performance plan).
