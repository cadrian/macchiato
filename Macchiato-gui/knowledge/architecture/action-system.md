---
type: Architecture
title: "Architecture: Action System"
description: "The action system was refactored on 2026-11-21. "
---


The action system was refactored on 2026-11-21. See the detailed log entry:

- `knowledge/log/2026-11-21-action-system-refactor.md`

# Overview

A modular, extensible action architecture adhering to standard Swing conventions, introduced in `net.cadrian.macchiatogui.gui.action`:

- **`ActionId`**: Centralized registry of action ID constants.
- **`BaseAction`**: Abstract base extending `AbstractAction` with fluent builders.
- **`EditorAction`**: Abstract base for score-scoped actions; tracks active `ScoreEditor`.
- **`StubAction`**: Lightweight, permanently disabled placeholder for unimplemented menu items.
- **Concrete Actions**: `CursorMoveAction`, `StaffNavigateAction`, `UndoAction`, `RedoAction`, `EnterNoteAction`, `EnterChordAction`, `SelectNoteDurationAction`, `SelectAccidentalAction`, `ZoomAction`, `PlayPauseScoreAction`, `StopScoreAction`, and frame actions (`NewFileAction`, `OpenFileAction`, etc.).
- **`ActionRegistry`**: Central registry; manages editor focus lifecycle and installs keyboard shortcuts into Swing `InputMap`/`ActionMap`.

```mermaid
flowchart LR
    AR[ActionRegistry] -->|installs shortcuts| IM["InputMap / ActionMap"]
    AR -->|tracks active editor| SE[ScoreEditor]
    UI["key / menu gesture"] --> IM
    IM --> B["BaseAction / EditorAction"]
    B -->|score-scoped| SE
    B --> A["edit, navigate, playback, zoom actions"]
```

# Streamlined Menus

All menus (`FileMenu`, `EditMenu`, `ViewMenu`, etc.) refactored to clean declarative lists directly adding registered actions.

# Decoupling and Cleanup

- Replaced monolithic action interfaces (`FileActions`, `EditActions`, etc.) and `NoopGuiActions` with minimal `DefaultToolBarActions`.
- Deleted 10 obsolete monolithic action interfaces.
