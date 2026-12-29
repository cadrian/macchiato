---
type: Architecture
title: "Macchiato-gui — Parsing and Persistence Pipeline"
description: "How nwctxt files are imported, how the score model becomes the editor view, how edits stay in sync, and how native mgz files are loaded and saved."
---

# Scope

The data layer has two formats and one shared domain model:

- `.nwctxt` is imported into the model and never overwritten.
- `.mgz` is the native format for opening and saving complete scores plus UI state.
- `nwc.model.Score` is the live source of truth for both editing and saving.
- `NoteEditorBuider` converts the model into the `ScoreEditor` view tree.

# Formats

| Format | Direction | Main components | Notes |
|---|---|---|---|
| `.nwctxt` | Import only | `NwcTextParser`, `NwcText`, `NwcModelBuilder` | Text token stream becomes model elements. Saving an import redirects to Save As `.mgz`. |
| `.mgz` | Open and save | `MgzScoreReader`, `MgzScoreWriter`, `MgzScoreCodec`, `MgzElementCodec` | ZIP with one `score.json` entry, UTF-8 JSON envelope `format = macchiato-score`, `formatVersion = 1`. |

The `.mgz` payload contains the full score model and a `uiState` block with
viewer mode, caret staff/pitch/position, and per-staff selection ranges.
Reads are bounded (100 MiB decompressed), reject missing entries, reject a
newer `formatVersion`, and reject unknown element types. Writes go to a
temporary sibling and move atomically over the target.

# Load and import pipeline

```mermaid
flowchart TB
    subgraph IMPORT["nwctxt import"]
        NWCTXT[".nwctxt file"] --> NWC_PARSER[NwcTextParser]
        NWC_PARSER --> NWC_TEXT["NwcText (token elements)"]
        NWC_TEXT --> NWC_BUILDER[NwcModelBuilder]
    end

    subgraph NATIVE["mgz native load"]
        MGZ_IN[".mgz file"] --> MGZ_READER[MgzScoreReader]
        MGZ_READER --> MGZ_CODEC[MgzScoreCodec + MgzElementCodec]
        MGZ_READER --> UI_STATE["MgzUiState"]
    end

    NWC_BUILDER --> DOMAIN[Score model]
    MGZ_CODEC --> DOMAIN
    DOMAIN --> VIEW_BUILDER[NoteEditorBuider]
    VIEW_BUILDER --> EDITOR_TREE["ScoreEditor / StaffEditor / MusicalElement tree"]
    UI_STATE -->|restoreUiState| EDITOR_TREE
    EDITOR_TREE --> LAYOUT["ScoreLayout.solve"]
```

## nwctxt import details

`NwcTextParser` is a recursive-descent tokenizer/parser over the shared
`ParserBuffer`. It reads the `!header` banner, parses `|Element|Property:value`
lines into `NwcTextElement` values, and expects the `!footer` banner.
`NwcModelBuilder` walks the intermediate `NwcText` and dispatches by element
type (`AddStaff`, `Staff`, `Note`, `Chord`, `Rest`, `Bar`, `Clef`, `Key`,
`TimeSig`, `Tempo`, `Dynamic`, `HairPin`, `Text`, `Ending`, `SustainPedal`,
`Instrument`, `MPC`, and user elements) into `Score` and `Staff` model
objects. Parsed files are tagged as nwctxt imports in `MainFrame` so Save
always routes to Save As.

## Native mgz save details

```mermaid
sequenceDiagram
    actor U as User
    participant FRAME as MainFrame
    participant EDITOR as ScoreEditor
    participant WRITER as MgzScoreWriter
    participant CODEC as MgzScoreCodec / MgzElementCodec
    participant FILE as mgz file
    U->>FRAME: Save / Save As
    FRAME->>EDITOR: getScore() + snapshotUiState()
    FRAME->>WRITER: write(score, uiState, path)
    WRITER->>CODEC: toFile(score, uiState)
    CODEC-->>WRITER: MgzFile DTO
    WRITER->>FILE: zip score.json to temp, atomic move
    FRAME->>EDITOR: markClean()
```

`Save As` forces the `.mgz` extension, records the new path, clears the
nwctxt-import tag, and updates the tab title. `markClean()` records the current
undo position so later edits mark the editor dirty again.

# Domain model shape

```mermaid
flowchart TB
    SCORE[Score] --> PROPS["ScoreProperties: Editor, SongInfo, PageSetup"]
    SCORE --> STAVES["Staff list"]
    STAVES --> STAFF_META["Staff metadata: name, label, group, lyrics, properties, instrument, closing bar"]
    STAVES --> ELEMENTS["VisibleElement list"]
    ELEMENTS --> SOUNDING["SoundingElement: Note, Chord"]
    ELEMENTS --> RESTS["Rest, MultiRestBar"]
    ELEMENTS --> NOTATION["Bar, Clef, KeySignature, TimeSignature, Ending"]
    ELEMENTS --> EXPRESSION["Tempo, TempoVariance, Dynamic, DynamicVariance, HairPin, Text, SustainPedal, InstrumentChange, Mpc"]
```

Model elements implement `VisitableElement` and carry positions, visibility,
color, width flag, and type-specific fields such as durations, ties,
accidentals, articulations, beam markers, lyrics, hairpins, and endings.
`VisitableElementVisitor` is the contract used by both `NoteEditorBuider`
(model to view) and `ScorePlayerVisitor` (model to MIDI events).

The domain model is mutable and is updated in the same undoable operation as
the view. `Staff` reconciles its closing bar style from staff properties when
attached to a score.

# Model-to-editor build

`NoteEditorBuider.fillEditor(score)` visits each model staff and builds the
live view tree:

```mermaid
flowchart TD
    FILL["fillEditor(score)"] --> STAFF_LOOP["For each Staff"]
    STAFF_LOOP --> CREATE["Create StaffEditor and bind modelStaff"]
    CREATE --> ANALYZE["LyricPlanner.plan + analyzeBeamGroups"]
    ANALYZE --> STARTBAR["Add synthetic left BarElement"]
    STARTBAR --> VISIT["Visit model elements + closing bar"]
    VISIT --> GROUPS["Form beam/tuplet groups; link slurs/ties/hairpins/endings"]
    GROUPS --> STAFF_LOOP
```

Staff metadata (label, group, properties, lyrics, instrument/settings) is
copied to the `StaffEditor`; the builder tracks current clef/key/time signature
state and remembers beam, grace-beam, tuplet, slur, hairpin, and ending state
across the staff pass. Beam groups resolve one shared stem direction per group
(furthest note from the middle line wins) and malformed groups fall back to
unbeamed flagged notes. `LyricPlanner` distributes lyric syllables before view
elements are built.

# Edits and model synchronization

```mermaid
flowchart TB
    ACTION[Edit action] --> OP["ScoreEditor / StaffEditor operation"]
    OP --> EDIT["Undoable Edit* class"]
    EDIT -->|execute / redo| MODEL["Mutate Score / Staff model"]
    EDIT -->|execute / redo| VIEW["Update or rebuild view tree"]
    EDIT -->|undo| RESTORE["Restore model + view"]
    VIEW --> LAYOUT["Coalesced relayout"]
    MODEL --> DIRTY["Dirty flag via undo position"]
```

The edit sync contract is protected by `TestEditModelSync`: after execute and
redo the model and view tree must agree, and after undo both must return to
their previous state. View rebuilds replace `StaffEditor` instances, so callers
must re-fetch them from `ScoreEditor` rather than retain an old staff reference.

Three edit shapes currently share the same model-first rule:

- **Incremental view-cache edits** update the linked model and the view cache
  in place without a tree rebuild: `EditAddNote`, `EditAddChordNote`,
  `EditRemoveChordNote`, `EditRemoveElement`, and `EditArticulation`. Note/chord
  insert and removal paths synchronize the view by position/index; property
  edits such as `EditArticulation` resolve the view element through
  `StaffEditor.findViewElement(modelElement)` and update it in place (for
  articulations via `PositionedMusicalElement.setArticulations`).
- **Model-mutate-then-rebuild edits** extend the shared package-private
  `AbstractRebuildEdit` base. That base owns the `ScoreEditor` reference,
  optionally captures and restores the source staff selection across the
  rebuild, and exposes `rebuild()` / `rebuild(afterLayout)` helpers. Subclasses
  only mutate or restore the model and call `rebuild()`. This family includes
  `EditDots`, `EditHairPin`, `EditStemDirection`, `EditMoveSelection`,
  `EditBarStyle`, `EditLyrics`, `EditSlurTie`, `EditTieSelection`,
  `EditSustainPedal`, `EditSpecialEnding`, `EditStaffProperties`,
  `EditAddArticulatedNote`, `EditAddArticulatedChordNote`, and `EditElement`.
- **Structural and editor-level rebuild edits** include `EditStaff`
  (staff add/remove/move, also through `AbstractRebuildEdit`), `EditPageSetup`
  (page setup and font/zoom changes through `applyPageSetupChange()`), and
  `EditZoom` (zoom relayout through `applyZoomLevel()`).

Undo/redo is managed by `TrackedUndoManager` with a 255-step limit. Dirty
state is derived by comparing the current undo position with `cleanUndoTop`;
dirty and selection listeners notify the frame and toolbar state. The model is
always the object serialized on save, so no view-to-model export bridge is
needed.
