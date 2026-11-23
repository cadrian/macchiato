---
type: Log
title: "2026-11-21 - Standard Swing Action System Architecture Refactoring"
description: "The legacy action handling model in Macchiato-gui suffered from several design issues violating the Open-Closed Principle (OCP):"
---


# Problem
The legacy action handling model in `Macchiato-gui` suffered from several design issues violating the Open-Closed Principle (OCP):
1. **Monolithic interfaces**: Huge `*Actions` interfaces (`FileActions`, `EditActions`, `NotesActions`, `ViewActions`, `StaffActions`, `InsertActions`, `ToolsActions`, `HelpActions`, `KeyActions`). Adding any action required changing multiple files across the repository.
2. **Growing God object**: `NoopGuiActions` implemented every single action interface with dozens of empty stubs just to satisfy component initialization.
3. **Fragile wiring**: `ApplicationContext.installKeyboardActions` manually bound ~150 lines of KeyStrokes to string IDs and anonymous `AbstractAction` closures forwarding to `KeyActions`.
4. **Boilerplate menu building**: Menus each contained hundreds of lines creating `JMenuItem`s, assigning mnemonics/accelerators, and wiring action listener callbacks manually.

# Architecture & Solution
A modular, extensible action architecture adhering to standard Swing conventions was introduced in `net.cadrian.macchiatogui.gui.action`:

1. **`ActionId`**: Centralized registry of action ID constants (preserving exact legacy string IDs such as `"cursorLeftBar"`, `"enterNote"`, `"noteDurationEight"` to guarantee 100% backward compatibility with tests like `TestCursorBar`).
2. **`BaseAction`**: Abstract base extending `AbstractAction` providing fluent builders for mnemonic, accelerator, description, icon, and secondary keystrokes.
3. **`EditorAction`**: Abstract base extending `BaseAction` for score-scoped actions. Automatically tracks the active `ScoreEditor`, enables/disables itself based on editor presence and validity, and provides `actionPerformed(ActionEvent e, ScoreEditor editor)`.
4. **`StubAction`**: Lightweight, permanently disabled `BaseAction` used as placeholders for unimplemented menu items, maintaining the exact NoteWorthy Composer (NWC) menu hierarchy without bloated code.
5. **Concrete Action Classes**:
   - `CursorMoveAction`: Unified handler for all 8 cursor directions (`UP`, `DOWN`, `LEFT`, `RIGHT`, `LEFT_BAR`, `RIGHT_BAR`, `HOME`, `END`) including primary arrow keys and numeric keypad secondary shortcuts.
   - `StaffNavigateAction`: Unified handler for staff jumping (`PREVIOUS` / `NEXT` staves via Page Up / Page Down).
   - `UndoAction` / `RedoAction`: Bound to Ctrl+Z / Ctrl+Y, tracks editor `canUndo()` / `canRedo()`.
   - `EnterNoteAction` / `EnterChordAction`: Enter / Ctrl+Enter score insertion.
   - `RemoveLeftElementAction` / `RemoveChordNoteAction`: Backspace / Ctrl+Backspace score deletion.
   - `SelectNoteDurationAction`: Whole, Half, Quarter, 8th, 16th, 32nd notes (1-6 & Numpad 1-6).
   - `SelectAccidentalAction`: Natural, Flat, Sharp accidentals (7-9 & Numpad 7-9).
   - `ZoomAction`: Zoom in, out, and reset.
   - `ToggleViewerModeAction`, `ToggleLayeringModeAction`, `ToggleMuteStaffAction`: Toolbar toggle actions.
   - `PlayPauseScoreAction`, `StopScoreAction`: Score playback control.
   - Frame actions: `NewFileAction`, `OpenFileAction`, `SaveFileAction`, `SaveFileAsAction`, `SaveAllFilesAction`, `QuitAction`, `ShowFileInfoAction`, `ShowFileHistoryAction`, `ShowOptionsAction`, `ShowAboutAction`.
6. **`ActionRegistry`**:
   - Central registry for action lookup (`get(id)`).
   - Manages editor focus lifecycle: dispatches `setActiveEditor(ScoreEditor)` to all registered `EditorAction`s.
   - Installs keyboard shortcuts: binds all primary and secondary keystrokes into Swing `InputMap` and `ActionMap` automatically from the registered actions.
7. **Streamlined Menus**:
   - `FileMenu`, `EditMenu`, `ViewMenu`, `StaffMenu`, `InsertMenu`, `NotesMenu`, `ToolsMenu`, `HelpMenu` refactored to clean declarative lists directly adding registered actions (`add(reg.get(...))`).
8. **Decoupling and Cleanup**:
   - Replaced `NoopGuiActions` with minimal `DefaultToolBarActions` (25 lines) to keep toolbar state queries (`isViewerMode()`) functional across `Cursor`, `ScoreEditor`, `StaffEditor`, and `MultiBarRestStartElement` without invasive changes.
   - Deleted all 10 obsolete monolithic action interfaces (`FileActions`, `EditActions`, `ViewActions`, `StaffActions`, `InsertActions`, `NotesActions`, `ToolsActions`, `HelpActions`, `KeyActions`, `NoopGuiActions`).

# Verification
- Added comprehensive unit tests in `net.cadrian.macchiatogui.gui.action.TestActionRegistry`: testing registration, lookup, missing action exceptions, stub disabled state, initializer completeness, `EditorAction` lifecycle enable/disable, and keybinding installation.
- Ran full test suite via `./compile.sh` and targeted maven runs with `-DargLine="-Djava.io.tmpdir=..."`:
  - 219 tests executed across `Macchiato` and `Macchiato-gui`, 0 failures, 0 errors.
  - Backward compatibility verified with existing keyboard and cursor tests (`TestCursorBar`, `TestNoteInsert`, `TestNoteRemove`, `TestChordNote`).

# Follow-up (same day): F11/F5/F6/ESC key bindings lost

After the refactor, the `F11` (toggle Viewer Mode), `F5` (play/pause) and
`F6`/`Esc` (stop) shortcuts silently stopped working.

**Root cause**: those actions (`ToggleViewerModeAction`, `ToggleLayeringModeAction`,
`ToggleMuteStaffAction`, `PlayPauseScoreAction`, `StopScoreAction`) were implemented
as plain `BaseAction` and each called `setEnabled(false)` in its constructor, but
*nothing ever re-enabled them*. Swing key bindings do not fire a disabled
`AbstractAction` (`SwingUtilities.notifyAction` checks `isEnabled()`), so the
accelerators were looked up but discarded. By contrast, the cursor/staff/undo/…
actions already worked because they extend `EditorAction`, whose enabled state is
driven by `ActionRegistry.setActiveEditor(editor)` (dispatched from both the
`MainFrame` tab-change listener and `ScoreEditor.focusGained`).

In the pre-refactor code these four shortcuts were not gated by the action's
enabled state at all: they were always-enabled anonymous `AbstractAction`s that
checked the *toolbar button*'s enabled state inside `actionPerformed`
(`viewerMode.isEnabled()`, `playPauseButton.isEnabled()`, `stopButton.isEnabled()`).

The Runnables supplied by `MainFrame.initActions()` already reproduce those guards
(`if (playPauseButton.isEnabled()) …`, `if (stopButton.isEnabled()) …`), so the only
missing piece was the action-level enablement.

**Fix**: the five actions now extend `EditorAction` (the `BaseAction` subclass the
refactor built precisely for score-scoped, editor-presence-gated actions) instead
of `BaseAction`, and override `actionPerformed(ActionEvent, ScoreEditor)` instead
of `actionPerformed(ActionEvent)`. The `setEnabled(false)` constructors are gone —
`EditorAction` already starts disabled and re-enables itself via `setActiveEditor`.
This restores the exact pre-refactor semantics (bindings active while a tab/editor
is open; the toolbar non-open guards still live in the Runnables) and additionally
makes the corresponding `View`/`Staff` menu items enable/disable correctly, which
they never did even before the refactor.

Verification: `mvn -pl Macchiato-gui -am test` — 219 tests, 0 failures, 0 errors.
