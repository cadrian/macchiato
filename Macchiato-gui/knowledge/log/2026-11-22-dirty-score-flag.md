# Dirty score flag: tab asterisk + quit/tab-close confirmation

**Status: DONE — 2026-11-22** (first step of the save infrastructure)

## Context

The app already had edit operations and an undo stack, but no notion of
"unsaved changes". Save actions were stubs and `MainFrame.closeApplication`
carried a `// TODO ask to save all unsaved files before closing`, while the tab
close button had a matching TODO.

This step adds the **dirty** signal and the close/quit guard, in front of any
real file writing.

## Decisions

| Decision | Choice | Why |
|---|---|---|
| State owner | `ScoreEditor` | It owns the score, the undo stack, and all mutation entry points |
| State shape | A boolean `dirty` | KISS; no save-point comparison until real save exists |
| Undo/redo | Set dirty=true; never clear it | Undoing back to the saved state does not clear the flag (deferred) |
| Tab display | `*` suffix in the label + red label foreground | Matches NWC-style convention, theme-aware |
| Red nuance | Two explicit values: light `0xC62828`, dark `0xEF5350` | High contrast on both tab backgrounds |
| Close prompt | Per-editor **Save / Don't Save / Cancel** | Cancel always aborts the whole close/quit |

## Implementation

- `ScoreEditor`: added `dirty`, `isDirty()`, `markDirty()`, `markClean()`,
  `addDirtyChangeListener(Runnable)`, and `getDirtyChangeListeners()`.
  `markDirty()` is called at the four existing mutation points
  (`enterNote`, `enterChord`, `removeChordNote`, `removeLeftElement`) and from
  `undo()` / `redo()`. `markClean()` is called from the Save action path
  (`MainFrame.saveEditor`) — real file writing is still TODO, so Save currently
  only clears the flag.
- `ThemeColor`: added `DIRTY_TAB` with `Defaults.LIGHT_DIRTY_TAB = 0xC62828`
  and `Defaults.DARK_DIRTY_TAB = 0xEF5350`.
- `ButtonTabComponent`: now holds the `ScoreEditor`, renders `title + "*"`,
  tints the label red when dirty, and refreshes on dirty transitions.
- `MainFrame`: keeps a `List<ScoreEditor>` of open editors; `createEditor`
  uses `addTab(editor, panel)`; `discardEditor(editor)` shows the prompt;
  `closeApplication` drains all open editors through it; tab close removes the
  editor only after a successful discard. `saveEditor(editor)` marks the score
  clean (real file writing still TODO).

## Verification

- New `TestDirtyScore`: clean start, mark/clean transitions, undo/redo keep
  dirty, listener fires only on transitions.
- `mvn -pl Macchiato-gui test` → `Tests run: 226, Failures: 0, Errors: 0`.