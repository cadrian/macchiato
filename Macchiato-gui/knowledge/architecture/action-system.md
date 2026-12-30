---
type: Architecture
title: "Macchiato-gui — Action System"
description: "Swing action architecture connecting keyboard shortcuts, menus, toolbar state, dialogs, and score-scoped editor commands."
---

# Overview

The action system uses standard Swing actions as the single command layer.
Actions are registered once in an `ActionRegistry`, then reused by menus,
toolbars, and key bindings without monolithic action interfaces or per-widget
listeners. Score-scoped actions automatically follow the active `ScoreEditor`.

```mermaid
flowchart TB
    INIT["ApplicationContext / MainFrame registration"] --> REG["ActionRegistry"]
    INITIALIZER["ActionInitializer: core editor actions"] --> REG
    FRAME_ACTIONS["MainFrame.initActions: file, view, explicit stub overrides, playback"] --> REG
    REG --> MENUS["Menus: File, Edit, View, Staff, Insert, Notes, Tools, Window, Help"]
    REG --> TOOLBAR["Toolbar buttons and toggle state"]
    REG --> KEYS["InputMap / ActionMap on ScoreEditor + root pane"]
    MENUS --> ACTION["BaseAction / EditorAction / StubAction"]
    TOOLBAR --> ACTION
    KEYS --> ACTION
    ACTION --> EDITOR["ScoreEditor / StaffEditor operation"]
    ACTION --> CONTEXT["ApplicationContext services / dialogs / files"]
    EDITOR --> UNDO["Undoable Edit* operation"]
```

# Registration and binding

`ApplicationContext` creates the shared `ActionRegistry`, then
`ActionInitializer.initialize(...)` registers the core navigation, selection,
edit, note-entry/duration/accidental, zoom, insert, staff-edit, and stub
actions. `ActionRegistry.register(...)` rejects duplicate IDs; intentional
frame-level completion of initializer placeholders uses
`ActionRegistry.overrideStub(...)`, which requires the existing entry to be a
`StubAction` and replaces it in place (preserving registration order).
`MainFrame.initActions()` registers frame-level actions (file operations,
options, about, playback controls, toggles) and uses explicit stub overrides
for stateful note/toolbar actions (slur/tie, stem direction, dots,
articulations, grace, hairpins). These stateful actions are constructed from
`ActionMetadata` (ID, label, mnemonic, accelerator) plus typed `ToggleBinding`
and `IntBinding` records instead of long positional callback lists. Shortcuts,
menus, and action availability are the same effective map as before.
`Ctrl-I` opens the undoable File Info dialog (`SongInfo` title, author,
lyricist, copyrights, comments). Staccatissimo and marcato are real
selection/entry-aware `NoteAttributeAction`s with toolbar toggles and the
layout-independent `'`/`^` shortcuts.

`CharacterShortcutDispatcher` additionally dispatches unmodified
single-character shortcuts by produced key character, making punctuation/digit
shortcuts layout-independent (including `/` and `.` on AZERTY) and routing Tab
to bar insertion when the score editor has focus.

Tie/slur commands use one `SlurTieAction` path for `;`/`/`, toolbar toggles,
and next-entry arming. With a selection, `/` toggles matching per-notehead ties
(canonical flags; single selection targets the next matching sounding element,
multi-selection matches selected pairs, unmatched toggles are no-ops); without a
selection it arms the next entered note/chord member. Selection edits notify
selection listeners and sync action/toolbar state.

`InsertRestAction` (`Space`) calls `ScoreEditor.enterRest()` directly,
using the current duration/dot entry defaults and moving the cursor after the
inserted rest (no dialog; `RestDialog` remains for Properties editing).
`BeamAction` replaces the `EDIT_BEAM` stub under `Ctrl+B` and delegates to
`ScoreEditor.toggleBeamOnSelection()`; `BeamEditPlanner` computes deterministic
marker changes (including split/merge normalization of affected old groups and
skipping grace notes in mixed selections) and `EditBeam` applies them through
the staff-scoped rebuild path. `TupletAction` replaces the `EDIT_TRIPLET` stub
under `Ctrl+T` and calls `ScoreEditor.toggleTupletOnSelection()`;
`TupletEditPlanner` inspects eligible non-grace rhythmic selection count
(2 -> 2-on-3 duplet, 3 -> 3-on-2 triplet), validates equal durations and exact
complete-group toggle-off, and `EditTuplet` applies/clears
`tupletDivisor`/`tupletTime`/`TupletPosition` on primary and chord secondary
durations via the same staff-scoped rebuild path.

Duration/accidental toolbar buttons and numeric actions share
`ScoreEditor.selectDuration`/`selectAccidental`. With no selection they update
the independent next-entry defaults; with a uniform selection they invoke
`EditDuration`/`EditAccidentals` (`0`/`3` Quarter, `1` Whole, `2` Half, `4`
Eighth, `5` Sixteenth, `6` Thirty-second; `7` Natural, `8` Flat, `9` Sharp;
double-flat/double-sharp buttons and menu actions are selection-aware without
default keys; 64th toolbar-only). Mixed selections are neutral/no-op and do not
overwrite the insertion defaults. The courtesy button (`()` icon, or `(`)
toggles `ScoreEditor.selectCourtesy`: without a selection it toggles the
next-entry courtesy state (parenthesized natural when no accidental is chosen),
and with a selection `EditCourtesyAccidentals` adds/removes parentheses per
notehead while keeping any existing accidental. `DurationStepAction` binds `+` (`Shift+=`/keypad add) and
`-` (minus/keypad subtract) to `ScoreEditor.stepSelectedDuration`, stepping
selected durations (or the insertion default without a selection) with clamps
at whole/64th.

Notes toolbar selectors share the same selection/entry-default split.
`ItemColorButton` opens a Default + Highlight 1-7 popup; selecting a color
applies `EditColor` to selected visible elements or updates the entry default
via `ToolBarActions.setItemColor`. `NoteheadButton` (and `Q`, whose
`NoteheadPaletteAction` is overridden in `MainFrame`) opens the shared
three-section `NoteheadMenu`; selecting a shape applies `EditNotehead` to
selected sounding elements or updates the entry default via
`ToolBarActions.setNoteheadShape`. The popup keyboard dispatcher handles
Up/Down/Enter/Space/Escape and shape mnemonics while skipping separators;
FlatLaf `Component.hideMnemonics=false` keeps accelerator underlines visible at
all times.

Menus are declarative lists of `reg.get(ActionId.…)` calls; each menu class
extends `JMenu` and receives the context/registry. `ActionId` centralizes
string command IDs for compatibility with tests and existing identifiers.
`ActionRegistry.installKeyBindings` copies every action's accelerator and
secondary key strokes into the supplied Swing `InputMap` and puts the action
under its command ID in the `ActionMap`. The editor installs bindings on its
`WHEN_FOCUSED` input/action maps, and `MainFrame` installs window-level
bindings on the root pane.

# Action kinds and lifecycle

| Kind | Base | Behavior |
|---|---|---|
| Always-available command | `BaseAction` | Extends `AbstractAction`, registers an ID, and exposes fluent builders for mnemonic, accelerator, description, icon, and secondary key strokes. |
| Score-scoped command | `EditorAction` | Tracks the active `ScoreEditor`, starts disabled, enables when an editor is active, and dispatches `actionPerformed(event, editor)`. |
| Placeholder | `StubAction` | Permanently disabled action preserving the NWC menu hierarchy for unimplemented features. |

`ActionRegistry.setActiveEditor(editor)` pushes the active editor to every
`EditorAction`; this runs when an editor gains focus and when the frame
switches tabs. Menus and toolbar buttons therefore share enablement with the
currently focused score.

# Command groups

```mermaid
flowchart TB
    ROOT["Actions"]
    ROOT --> NAV["Navigation: cursor moves, bar/home/end, staff previous/next"]
    ROOT --> SEL["Selection: extend left/right/bar/home/end, move selection"]
    ROOT --> EDIT["Edit: undo/redo, remove left, remove chord note, insert dialogs"]
    ROOT --> NOTE["Note entry: enter note/chord, duration, accidental, item color, notehead shape, stem, dots, articulations, slur/tie, hairpin, grace"]
    ROOT --> INSERT["Insert: rest, bar/decorated bar, multi-rest, clef, key/time signature, tempo/tempo variance, dynamic/dynamic variance, text, ending, sustain pedal, instrument change, MPC"]
    ROOT --> STAFF["Staff: add, remove, move up/down, properties, mute, edit mode toggles"]
    ROOT --> VIEW["View/zoom: zoom in/out/reset/dialog, viewer mode, layering mode"]
    ROOT --> FILE["File/window: new, open, save, save as, save all, history, page setup, quit, tabs"]
    ROOT --> PLAY["Playback: play/pause, stop"]
    ROOT --> HELP["Tools and help: options, about, placeholders"]
```

Many insert and edit commands open dialogs under `gui.dialog` (`ElementDialog`
and per-element dialogs for note/rest/chord/bar/clef/key/time/tempo/dynamic/
variance/hairpin/ending/text/staff properties/page setup/etc.), then delegate
the resulting model change to a `ScoreEditor` edit operation. Selection-aware
toolbar states (slur/tie, stem direction, dots, articulations, hairpins) refresh
from selection listeners and query the focused editor.

# Shifted responsibilities

The 2026-11-21 refactor replaced large monolithic `*Actions` interfaces and
`NoopGuiActions` with the registry-based design. The only remaining
`ToolBarActions` abstraction (`DefaultToolBarActions` backed by frame state)
exposes toolbar mode queries such as viewer mode, layering mode, and mute state
to the editor, cursor, and staff elements. Details:
`log/2026-11-21-standard-swing-action-system-architecture-refactoring.md`.
