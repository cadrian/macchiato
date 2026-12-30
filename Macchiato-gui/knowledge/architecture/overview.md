---
type: Architecture
title: "Macchiato-gui — Architecture Overview"
description: "System context, layered structure, runtime model, threading, and the main flows of the Macchiato-gui score editor."
---

# Purpose and scope

Macchiato-gui is a Java/Swing music notation editor replacing NoteWorthy
Composer. It imports legacy `.nwctxt` files, edits a live score model, saves
its native `.mgz` format, renders through a constraint-solving layout, and
plays through MIDI with score automation.

The architecture pages go from general to detailed:

1. This overview: system context, layers, runtime model, threading.
2. `architecture/parsing-pipeline.md`: import, native load/save, model and editor build.
3. `architecture/layout-engine.md`: constraint relaxation and geometry.
4. `architecture/rendering-pipeline.md`: paint path, headers, overlays, repaint.
5. `architecture/playback-pipeline.md`: MIDI playback, automation, play highlight.
6. `architecture/action-system.md`: actions, menus, keyboard, toolbar.
7. `architecture/selection-model.md`: selection state and cross-staff preservation.
8. `architecture/printing-and-page-layout.md`: paged print/PDF projection, Print Preview, direct printing and PDF export.
9. `architecture/package-map.md`: package reference and key-class inventory last.

# System context

Macchiato-gui lives beside the independent Macchiato MIDI processor. The GUI
uses the core project only for shared parser primitives (`ParserBuffer`,
`ParserException`, `Position`), not for the Macchiato DSL or MIDI filter
interpreter.

```mermaid
flowchart LR
    USER[User] -->|keys, menus, mouse| GUI[Macchiato-gui]
    GUI -->|import only| NWC[".nwctxt files"]
    GUI -->|open and save| MGZ[".mgz native files"]
    GUI -->|MIDI playback| DEVICES[MIDI output devices]
    GUI -->|print / PDF| OUTPUT[Printer and PDF files]
    GUI -->|bundled fonts and glyph metadata| FONTS[SMuFL and text fonts]
    GUI -->|parser primitives| CORE[Macchiato core]
```

# Layered architecture

```mermaid
flowchart TB
    subgraph SHELL["UI shell"]
        FRAME["MainFrame, tabs, toolbar"]
        MENUS["Menus and dialogs"]
        OPTIONS["Options and file history"]
    end

    subgraph ACTIONS["Interaction"]
        REGISTRY["ActionRegistry"]
        COMMANDS["BaseAction / EditorAction / Cursor"]
        SELECTION["SelectionManager + selection listeners"]
    end

    subgraph EDITOR["Editor view"]
        SCORE_VIEW["ScoreEditor"]
        STAFF_VIEW["StaffEditor, bars header, staves header"]
        ELEMENTS["MusicalElement / PositionedMusicalElement"]
    end

    subgraph LAYOUT["Layout"]
        SCORE_LAYOUT["ScoreLayout"]
        SOLVERS["TimeSlice, constraints, StaffGrouping"]
    end

    subgraph MODEL["Domain model"]
        DOMAIN["Score, Staff, VisibleElement, properties"]
    end

    subgraph IO["I/O and audio"]
        PARSER["nwctxt parser + model builder"]
        MGZ_IO["mgz codec, reader, writer"]
        PLAYER["MIDI driver, port manager, player, automation"]
    end

    subgraph RUNTIME["Shared runtime"]
        CONTEXT["ApplicationContext + options + fonts + instrument library"]
    end

    MENUS --> REGISTRY
    FRAME --> SCORE_VIEW
    REGISTRY --> COMMANDS
    COMMANDS --> SCORE_VIEW
    SCORE_VIEW --> STAFF_VIEW
    STAFF_VIEW --> ELEMENTS
    STAFF_VIEW --> SELECTION
    SCORE_VIEW --> SCORE_LAYOUT
    SCORE_LAYOUT --> SOLVERS
    ELEMENTS -. model element .-> DOMAIN
    SCORE_VIEW --> DOMAIN
    PARSER --> DOMAIN
    MGZ_IO --> DOMAIN
    SCORE_VIEW --> MGZ_IO
    PLAYER --> DOMAIN
    CONTEXT --> REGISTRY
    CONTEXT --> PLAYER
    CONTEXT --> PARSER
    CONTEXT --> MGZ_IO
```

# Runtime model

`Score` is the source of truth. It owns score properties, staves, instruments,
lyrics, staff settings, and model elements. `ScoreEditor` keeps the live
`Score` plus the view tree built from it: one `StaffEditor` per model staff,
each with `MusicalElement`s positioned in staff coordinates. `NoteEditorBuider`
maps model elements to view elements and creates synthetic view-only elements
such as the left start barline.

Edits mutate the model and update the view incrementally through undoable
`Edit*` operations. Structural edits that need full re-derivation (slur/tie
armed inserts, staff add/remove/move, page setup or zoom rebuilds) call
`ScoreEditor.rebuild()`, which re-runs the builder while preserving focus,
cursor, and selections. See `architecture/parsing-pipeline.md` for the model,
persistence, and edit-sync details.

`ApplicationContext` owns application-wide services: options, the shared
`MusicFont`, the action registry, MIDI driver/ports/note preview, current
directory, toolbar state, and the instrument library. `MainFrame` owns the
window, toolbar, menu bar, action registration, and window focus policy;
`MainFrameFileController` owns open editor tabs, active editor selection,
per-editor file metadata (path and nwctxt-import flag), file operations, and
file history. `ScoreEditor` owns the cursor, undo manager, dirty flag, zoom,
selection listeners, and the bar/staff headers.

# Main runtime flows

## Open, import, and first layout

```mermaid
flowchart TB
    FILE[".mgz or .nwctxt"] -->|mgz| MGZ_READER[MgzScoreReader]
    FILE -->|nwctxt| MODEL_BUILDER[NwcModelBuilder]
    MGZ_READER --> DOMAIN[Score model]
    MODEL_BUILDER --> DOMAIN
    DOMAIN --> EDITOR_BUILDER[NoteEditorBuider]
    EDITOR_BUILDER --> EDITOR_TREE[ScoreEditor / StaffEditor tree]
    EDITOR_TREE --> LAYOUT_WORKER["ScoreLayout.solve on layout executor"]
    LAYOUT_WORKER -->|apply on EDT| PAINT[Paint + headers]
```

## Edit, save, and playback

```mermaid
flowchart TB
    INPUT["Key, menu, or toolbar gesture"] --> ACTION["ActionRegistry -> EditorAction"]
    ACTION --> EDIT["ScoreEditor edit operation"]
    EDIT --> UNDO["Undoable Edit* operation"]
    UNDO --> MODEL[Score model]
    UNDO --> VIEW[StaffEditor view update]
    MODEL --> RELAYOUT["Coalesced background layout"]
    VIEW --> RELAYOUT
    RELAYOUT -->|apply on EDT| REPAINT[Dirty repaint]
    MODEL --> SAVE["MgzScoreWriter + UI snapshot"]
    SAVE --> MGZ[".mgz file"]
    MODEL --> PLAY["ScorePlayer -> MIDI devices"]
    PLAY --> HIGHLIGHT["Playback highlight on EDT"]
```

# Threading and lifecycle

- Swing painting, input, model/view mutations, and layout application run on
  the event dispatch thread (EDT).
- Heavy layout work runs on one daemon `LAYOUT_EXECUTOR` owned by
  `ScoreEditorLayoutScheduler`, the package-private collaborator that schedules
  editor layout. Layout requests are coalesced with `layoutRunning` /
  `layoutDirty`; a change to zoom or viewer mode while a solve is running
  discards the stale result. `ScoreEditor` delegates `computePreferredSize`,
  `awaitLayout`, `warmUpLayout`, and `lockCompute` / `unlockCompute` to the
  scheduler, and supplies the EDT snapshot/apply hooks around the worker solve.
  The lock pauses relayout during editor assembly, and a warm-up thread
  pre-runs the initial layout so the first edit does not race the solver.
- Playback runs on MIDI sequencer threads. UI highlight timestamps arrive
  through `ScoreEditor.playingAt(...)` and are queued to the EDT for dirty-rect
  repaint and optional auto-scroll.
- MIDI ports open and close according to `MidiPortUsage` policy
  (`ALWAYS`, `WHILE_ACTIVE`, `WHILE_PLAYING`, or never), coordinated by
  `MidiPortManager` and `MainFrame` window focus events.
