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
- A lossless mutable line-level `NwctxtDocument` DOM (`NwctxtLine`/`NwctxtValue`)
  backs user-tool clips/files and preserves unknown tags/fields; imported scores
  retain their source document (`Score.getSourceDocument`) for tool input.

# Formats

| Format | Direction | Main components | Notes |
|---|---|---|---|
| `.nwctxt` | Import only | `NwcTextParser`, `NwcText`, `NwcModelBuilder`, `NwctxtDocument`/`NwctxtWriter`, `NwctxtModelWriter` | Text token stream becomes model elements; lossless line DOM supports clip/user-tool round-trips and preserves unknown data. Saving an import redirects to Save As `.mgz`. |
| `.mgz` | Open and save | `MgzScoreReader`, `MgzScoreWriter`, `MgzScoreCodec`, `MgzElementCodec` | ZIP with one `score.json` entry, UTF-8 JSON envelope `format = macchiato-score`, `formatVersion = 1`. Duration JSON optionally includes `tupletTime` for non-NWC ratios (e.g. 2-on-3 duplet); legacy files without it derive the legacy divisor ratio on load. User elements persist as `userObject` with type, class, ordered properties, and common fields. |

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
`|SongInfo|` metadata (title, author, lyricist, copyrights, comments) is parsed
into `SongInfo` and round-tripped in `.mgz`; editing uses `EditSongInfo` through
the File Info dialog.
`NwcModelBuilder` walks the intermediate `NwcText` and dispatches by element
type (`AddStaff`, `Staff`, `Note`, `Chord`, `Rest`, `Bar`, `Clef`, `Key`,
`TimeSig`, `Tempo`, `Dynamic`, `HairPin`, `Text`, `Ending`, `SustainPedal`,
`Instrument`, `MPC`, and `User` elements) into `Score` and `Staff` model
objects. `|User|<type>|...` lines become `UserObject` preserving object type,
`UserObjectClass` (`Standard`/`StaffSig`/`Span`), ordered custom properties,
and common position/visibility/color/wide fields; unknown properties survive
nwctxt and `.mgz` round-trips even when the plugin script is missing. Position tokens accept `n`/`b`/`#`/`x`/`v` accidentals (including
double sharp/flat), `^` ties, and `)` courtesy-accidental markers. Tied
continuations normally omit the accidental from the file; their pitch is
resolved at playback time by the tie, not by a stored hidden-accidental flag.
Parsed files are tagged as nwctxt imports in `MainFrame` so Save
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
`Duration` carries the legacy NWC `tupletDivisor`/`TupletPosition` plus an
explicit `tupletTime` normal-count ratio (triplet `3:2`, duplet `2:3`);
`DurationTiming` centralizes dotted plus `time/notes` tick conversion for
layout and playback.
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
unbeamed flagged notes. Tuplet chains include notes, chords, and rests; the
tuplet glyph text is stored on the shared `MusicalElementsGroup`, and malformed
orphan/missing-end tuplet markers degrade to ungrouped elements instead of
failing. `LyricPlanner` distributes lyric syllables before view elements are
built.

# Scripting data flow

```mermaid
flowchart TB
    NWCTXT[".nwctxt / NwctxtDocument"] --> PARSE[Nwctxt parser + NwcModelBuilder]
    PARSE --> USER["UserObject model"]
    USER --> VIEW["UserObjectElement (width cached, draw/play hooks)"]
    VIEW --> EDITOR["ScoreEditor / PrintView / MIDI player"]
    CLIP["User-tool clip/file nwctxt"] --> TOOL["nwcut / console runtime"]
    TOOL --> GUARD["UnknownFieldGuard diff"]
    GUARD --> APPLY["EditUserTool / Score.replaceWith"]
    APPLY --> PARSE
```

- Object plugin scripts are discovered by `PluginCatalog`; on each editor/print
  build `NoteEditorBuider` runs `PluginRuntime.auditStaff(staff)` and creates
  `UserObjectElement`s whose width is computed once per element build and
  cached for layout/paint.
- User tools operate on the lossless line DOM; successful output is diffed by
  `UnknownFieldGuard` before `EditUserTool` applies one undoable score rebuild.
- `.mgz` saves/loads `UserObject` via `MgzElementCodec` (`type: "userObject"`)
  keeping `formatVersion = 1`.
- Standalone source documents are retained on `Score` so user tools see
  unknown lines/fields from the original nwctxt.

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

- **Incremental view-cache edits and targeted updates** update the linked model
  and the view in place without a tree rebuild. Note/chord insert and removal
  paths (`EditAddNote`, `EditAddRest`, `EditAddChordNote`,
  `EditRemoveChordNote`, `EditRemoveElement`) synchronize the view by
  position/index. Property edits
  resolve the affected view elements through
  `StaffEditor.findViewElement(modelElement)` and update them in place:
  - `EditArticulation` uses `PositionedMusicalElement.setArticulations`.
  - `EditStemDirection` uses `PositionedMusicalElement.updateStemDirection`
    (notehead direction + shared stem side).
  - `EditBarStyle` uses `BarElement.updateStyle`.
  - `EditHairPin` calls `StaffEditor.rebuildHairpins()`, which runs the shared
    `HairpinPlanner.plan` pass also used by the editor builder.
  - `EditSlurTie` and `EditTieSelection` call
    `StaffEditor.rebuildSlurTies()`, which runs the shared
    `SlurTieLinker.relink` pass also used by the editor builder. Tie edits use
    canonical per-notehead flags (`SoundingElement.setAllTies`/`replaceTie`,
    `Chord.replaceTie2`); the legacy whole-element `tie` flag is treated as an
    all-position shorthand and cleared by edits, while single selections tie
    only noteheads matching the next tieable sounding element.
  - `EditLyrics` calls `StaffEditor.rebuildLyrics()`, which redistributes the
    view lyrics through `LyricPlanner.plan` and `setLyrics`.
  - `EditAccidentals` updates the existing selected notehead items in place
    (`NoteHeadItem.updateAccidental`), invalidates their
    `PositionedMusicalElement` layout, and calls `StaffEditor.refresh`; it does
    not rebuild the staff view tree. `EditCourtesyAccidentals` follows the same
    targeted-update path to toggle courtesy parentheses (adding a courtesy
    natural when no accidental exists).
- **Model-mutate-then-rebuild edits** extend the shared package-private
  `AbstractRebuildEdit` base. That base owns the `ScoreEditor` reference,
  optionally captures and restores the source staff selection across the
  rebuild, and exposes `rebuild()` / `rebuild(afterLayout)` helpers. Subclasses
  only mutate or restore the model and call `rebuild()`. This family includes
  `EditDots`, `EditMoveSelection`, `EditSustainPedal`, `EditSpecialEnding`,
  `EditStaffProperties`, `EditAddArticulatedNote`,
  `EditAddArticulatedChordNote`, `EditDuration`, and `EditElement`. Selection
  accidental updates use the safe `SoundingElement.replaceAccidental` /
  `Chord.replaceAccidental2` model helpers (replacing in place without
  shifting sibling noteheads; removing clears courtesy) plus targeted view
  updates; duration updates use the staff-scoped `rebuildStaff()` path (only the
  affected staff view tree is rebuilt, other staff views/focus/cursor/selection
  preserved; layout still solves all staves).
- **Structural and editor-level rebuild edits** include `EditStaff`
  (staff add/remove/move, also through `AbstractRebuildEdit`), `EditPageSetup`
  (page setup and font/zoom changes through `applyPageSetupChange()`), and
  `EditZoom` (zoom relayout through `applyZoomLevel()`).

## Remaining rebuild boundary matrix

This is the complete current classification of the `Edit*` classes in
`gui.editor` (`EditorUtils` is a utility, not an edit operation).

| Edit class | Strategy | Boundary / reason |
|---|---|---|
| `EditAddNote` | Incremental | Inserts a view note cache entry and model `Note`; view sync is position/index based. |
| `EditAddRest` | Incremental | Inserts a view rest cache entry (`RestItem`) and model `Rest` with selected duration/dots; shifts following start times, advances cursor after the rest, and restores model/view/cursor on undo/redo. |
| `EditAddChordNote` | Incremental | Adds a `NoteHeadItem` to the view chord and a note to the model chord. |
| `EditRemoveChordNote` | Incremental | Removes a `NoteHeadItem` from the view chord and the corresponding model note. |
| `EditRemoveElement` | Incremental | Removes the view cache element and linked model element, then refreshes. |
| `EditArticulation` | Targeted update | Resolves affected view elements with `findViewElement`, updates articulations in place, refreshes staff. |
| `EditAddArticulatedNote` | Full rebuild | Slur/tie arcs and beam/stem state must be relinked by `NoteEditorBuider`; cursor reposition callback. |
| `EditAddArticulatedChordNote` | Full rebuild | Note/chord conversion and slur/tie arc relinking require the builder; cursor callback. |
| `EditBarStyle` | Targeted update | Updates `BarElement` glyphs in place (`updateStyle`) and refreshes staff layout. |
| `EditBeam` | Staff-scoped rebuild | Applies/undoes `BeamEditPlanner` marker changes (including normalized leftover runs from split/merged old groups) and calls `rebuildStaff()` so beam/stem groups regenerate while selection/cursor/other staff views are preserved. |
| `EditAccidentals` | Targeted update | Updates selected notehead items in place via `NoteHeadItem.updateAccidental`, invalidates positioned-element layout (`invalidateLayout`), and coalesces one staff relayout; applies uniformly to notes/chords including secondary voices; undo/redo restores model and view. |
| `EditDots` | Full rebuild | Duration/width geometry and notehead duration copy are regenerated by the builder. |
| `EditDuration` | Staff-scoped rebuild | Rebuilds only the affected staff view tree through `rebuildStaff()`; timing, beams and width geometry regenerate for that staff while other staff views, focus/cursor/selection are preserved; dots/tuplets preserved; mixed-duration selections are rejected before edit creation. |
| `EditElement` | Full rebuild | Arbitrary element insert/replace needs builder dispatch, possible `afterLayout` callback. |
| `EditHairPin` | Targeted update | Recomputes hairpin runs/spans via shared `HairpinPlanner` and replaces the staff hairpin list; view elements kept. |
| `EditLyrics` | Targeted update | Replans view syllables with `LyricPlanner` and updates existing `PositionedMusicalElement`s. |
| `EditMoveSelection` | Full rebuild | Vertical position changes affect layout and multiple view elements. |
| `EditSlurTie` | Targeted update | Relinks slur/tie arcs in place via shared `SlurTieLinker`; view elements and selection kept. |
| `EditSpecialEnding` | Full rebuild | Ending brackets and their selectable anchors are derived by the builder. |
| `EditStaff` | Full rebuild | Staff add/remove/move changes the entire staff tree; focus is restored explicitly. |
| `EditStaffProperties` | Full rebuild | Staff labels, lines, groups, instrument/device and geometry settings affect multiple views. |
| `EditStemDirection` | Targeted update | Updates notehead stem direction and shared stem side in place (`updateStemDirection`). |
| `EditTuplet` | Staff-scoped rebuild | Applies/undoes `TupletEditPlanner` divisor/time/position ratio changes on selected non-grace durations (including chord `duration2`) and calls `rebuildStaff()` so tuplet groups/rest-safe brackets regenerate while selection/cursor/other staff views are preserved; selection count 2 chooses 2-on-3 duplet, 3 chooses 3-on-2 triplet. |
| `EditSustainPedal` | Full rebuild | Insertion/replacement of the pedal model element goes through the builder. |
| `EditTieSelection` | Targeted update | Relinks per-notehead tie arcs in place via shared `SlurTieLinker`; view elements and selection kept. |
| `EditPageSetup` | Editor-level rebuild | Applies model page setup/visibility then calls `applyPageSetupChange()` (rebuilds font/zoom/tree). |
| `EditZoom` | Editor-level apply | Calls `applyZoomLevel()`: relayout and repaint, without regenerating model elements. |

Undo/redo is managed by `TrackedUndoManager` with a 255-step limit. Dirty
state is derived by comparing the current undo position with `cleanUndoTop`;
dirty and selection listeners notify the frame and toolbar state. The model is
always the object serialized on save, so no view-to-model export bridge is
needed.
