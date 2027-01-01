---
type: Architecture
title: "Macchiato-gui — Package Map"
description: "Package-level architecture and dependency map, followed by the detailed package tree and key-class inventory."
---

# Package architecture

Macchiato-gui is organized around a presentation shell, a score editor and
layout core, an NWC-compatible domain model with its parsers and native format,
and shared application/MIDI runtime services.

```mermaid
flowchart TB
    ROOT["net.cadrian.macchiatogui"] --> MAIN["gui.main: MainFrame, tabs, toolbar, playback button"]
    ROOT --> MENU["gui.menu: menus, menu bar, toolbar state contracts"]
    ROOT --> OPTIONS["gui.options: options dialog and panels"]
    ROOT --> ACTION["gui.action: action IDs, registry, base/editor actions, concrete commands"]
    ROOT --> DIALOG["gui.dialog: element and property dialogs"]
    ROOT --> PRINT["gui.print: paged layout, preview/print/PDF"]
    ROOT --> EDITOR["gui.editor: ScoreEditor, StaffEditor, cursor, edits, headers"]

    EDITOR --> ELEMENT["gui.editor.element: musical element view classes"]
    EDITOR --> LAYOUT["gui.editor.layout: ScoreLayout, TimeSlice"]
    LAYOUT --> CONSTRAINT["gui.editor.constraint: constraint model and solvers"]

    ROOT --> CONTEXT["context: ApplicationContext, options, fonts, MIDI state"]
    ROOT --> MIDI["midi + midi.player: ports, drivers, sequencers, automation"]
    ROOT --> MIDI_JAVAX["midi.javax: Java Sound adapter"]

    ROOT --> SCRIPT["script + host/plugin/tool: Lua 5.2 runtime, plugins, nwcut"]
    ROOT --> NWC["nwc"]
    NWC --> MODEL["nwc.model: Score, Staff, VisibleElement domain"]
    NWC --> PARSER["nwc.parser: nwctxt token/intermediate/model builder"]
    NWC --> MGZ["nwc.mgz + nwc.mgz.dto: native mgz codec and JSON DTOs"]
    NWC --> INSTRUMENT["nwc.instrument: nwcitree parser and instrument library"]

    MAIN --> MENU
    MAIN --> OPTIONS
    MAIN --> EDITOR
    MAIN --> CONTEXT
    MAIN --> MIDI
    MENU --> ACTION
    ACTION --> EDITOR
    ACTION --> DIALOG
    PRINT --> EDITOR
    PRINT --> NWC
    DIALOG --> PRINT
    DIALOG --> EDITOR
    ACTION --> CONTEXT
    EDITOR --> MODEL
    PARSER --> MODEL
    MGZ --> MODEL
    MIDI --> MODEL
    CONTEXT --> NWC
    CONTEXT --> SCRIPT
    SCRIPT --> NWC
    EDITOR --> SCRIPT
    PRINT --> SCRIPT
    MIDI --> SCRIPT
```

# Package responsibilities

| Package | Responsibility | Depends on |
|---|---|---|
| `net.cadrian.macchiatogui` | Application entry point (`MacchiatoGui`). | `context`, `gui.main` |
| `context` | Application-wide services: options (`PluginTimeoutMs`, `PluginFolders`, plugin flags), file history, music font, action registry, MIDI driver/ports/note preview, current directory, instrument library, plugin catalog/runtime, and user-tool runtime. | `gui.action`, `gui.menu`, `midi`, `nwc.instrument`, `script` |
| `gui.main` | Main frame, tabs, menus/toolbar assembly, file open/save/history wiring, playback button, toolbar selectors/icons, and theme colors. | `context`, `gui.action`, `gui.menu`, `gui.editor`, `gui.options`, `nwc.mgz`, `nwc.parser`, `midi.player` |
| `gui.menu` | Declarative menus using registered actions, menu bar, toolbar-state contract and default implementation. | `context`, `gui.action` |
| `gui.action` | Action IDs, registration/initialization, base/editor/stub actions, concrete commands for navigation, selection, editing, insertion (including Insert Object), notes, staff, zoom, playback, print/export, Tools > Manage Objects / User Tool, and file operations. | `context`, `gui.editor`, `gui.dialog`, `nwc.model` |
| `gui.dialog` | Element edit/insertion dialogs (including plugin-backed `UserObjectDialog`), `ManageObjectsDialog`, `UserToolDialog`/prompt dialogs, staff/page setup/options-style forms, placement/visibility panels, Print Preview dialog/settings panel. | `context`, `gui.editor`, `gui.print`, `nwc.model`, `script` |
| `gui.options` | Options dialog with color, editor, file, folders, import, MIDI, and record panels. | `context` |
| `gui.print` | Detached reader-mode print view, measure index, system breaker, system-start StaffSig/Span insertion, paged layout, page composer/renderer with `PageRenderContext` for page-level plugin drawing, direct printing, vector PDF export and preview model/runner helpers. | `context`, `gui.editor`, `gui.editor.layout`, `gui.editor.element`, `nwc.model`, `script`, PDFBox/Graphics2D |
| `gui.editor` | Score view and editing controller: `ScoreEditor`, `StaffEditor`, cursor, selection, headers, selection-aware edits (`Edit*`, `EditUserTool`), plugin hooks (spin/menu/onChar/transpose/user tools), playback highlight, lyric planning, staff grouping, fonts/font styles, `PageRenderContext`. | `context`, `gui.editor.element`, `gui.editor.layout`, `gui.editor.constraint`, `nwc.model`, `script` |
| `gui.editor.element` | Renderable musical elements and positioned items: notes/chords/rests, bars, clefs, signatures, dynamics, tempo, lyrics/slurs/ties, groups, multi-bar rests, MPC, text, endings, pedals, and `UserObjectElement` (cached plugin width, draw/placeholder/anchor, timeout fallback). Positioned note/rest and timeless notation/expression elements take `MusicFont` directly; `MultiBarRestStartElement` and `UserObjectElement` use `ApplicationContext` for viewer-mode/plugin runtime access. | `context`, `gui.editor`, `nwc.model`, `script` |
| `gui.editor.layout` | `ScoreLayout` orchestration, time slicing, staff heights and placement, header sizing. | `gui.editor`, `gui.editor.constraint`, `gui.editor.element` |
| `gui.editor.constraint` | Constraint nodes/solvers for intra-slice alignment, inter-slice spacing, and deterministic chord layout. | `gui.editor`, `gui.editor.element`, `gui.editor.layout` |
| `midi` | MIDI abstraction: driver factory, javax adapter, port manager, output/input devices, note preview, silent driver for tests. | `context` |
| `midi.player` | Score-to-MIDI player, sequencer management, message/automation model, dynamic/tempo/MPC planners, playback start setup; `ScorePlayerVisitor.visitUserObject` dispatches plugin `play` hooks through `PluginPlaybackContext`. | `context`, `midi`, `nwc.model`, `script` |
| `nwc.model` | Domain model for scores, staves, properties, instruments, lyrics, all visible element types, and `UserObject` (type/class/ordered properties); visitor contract; parser line model `NwcTextElement`. | none |
| `nwc.parser` | `.nwctxt` token parser, intermediate values/elements, model builder, lossless mutable line DOM (`NwctxtDocument`/`NwctxtLine`/`NwctxtValue`), selection extraction, and `NwctxtWriter`/`NwctxtModelWriter`. | `nwc.model`, Macchiato core parser primitives |
| `nwc.mgz` + `nwc.mgz.dto` | Native `.mgz` ZIP/JSON format: reader, writer, codec, element codec, format exception, DTO records. | `nwc.model`, Gson |
| `nwc.instrument` | `.nwcitree` instrument definitions parser and library loading with bundled General MIDI fallback. | Macchiato core parser primitives |
| `script` + `script.host` / `script.plugin` / `script.tool` | Sandboxed LuaJ 5.2 facade (`LuaRuntime`, `LuaSession`, timeout guard, environment/host bridges), plugin catalog/folder locator/API audit/Manage Objects backing, object-plugin event bridge and `UserObjectElement` hosting, and `nwcut`/console user-tool runtime with unknown-field guard. | `luaj-jse`, `nwc.model`, `nwc.parser`, `context.ApplicationOptions`, `gui.editor`, `gui.print` |

# Detailed package tree

```mermaid
flowchart LR
    ROOT["net.cadrian.macchiatogui"] --> ENTRY[MacchiatoGui.java]
    ROOT --> CONTEXT[context]
    ROOT --> GUI[gui]
    GUI --> ACTION[action]
    GUI --> DIALOG[dialog]
    GUI --> EDITOR[editor]
    GUI --> MAIN[main]
    GUI --> MENU[menu]
    GUI --> OPTIONS[options]
    EDITOR --> CONSTRAINT[constraint]
    EDITOR --> ELEMENT[element]
    EDITOR --> LAYOUT[layout]
    ROOT --> MIDI[midi]
    MIDI --> MIDI_JAVAX[javax]
    MIDI --> MIDI_PLAYER[player]
    ROOT --> SCRIPT[script]
    ROOT --> NWC[nwc]
    NWC --> INSTRUMENT[instrument]
    NWC --> MGZ[mgz]
    MGZ --> MGZ_DTO[dto]
    NWC --> MODEL[model]
    NWC --> PARSER[parser]
    SCRIPT --> PLUGIN[plugin]
    SCRIPT --> TOOL[tool]
    SCRIPT --> HOST[host]
```

`gui.toolbar` is an empty legacy package directory; toolbar widgets live in
`gui.main`.

# Key-class inventory

This reference comes last; see the subsystem pages for behavior.

## Entry, context, and runtime

| Class | Responsibility |
|---|---|
| `MacchiatoGui` | Installs FlatLaf with always-visible mnemonics, creates `ApplicationContext`, warms music font, shows `MainFrame`. |
| `ApplicationContext` | Owns options, fonts, action registry, MIDI driver/ports/note preview, current directory, toolbar state, instrument library. |
| `ApplicationOptions` | Loads/saves persisted preferences (including unbounded countdown ticks, show-countdown toggle, `PluginTimeoutMs`, `PluginFolders`, and per-plugin `PluginFlag.*` flags) and MIDI port policy. |
| `FileHistory` | Persists recent file paths. |
| `MusicFont` / `GlyphImpl` / `Glyph` | Bravura SMuFL font loading, glyph metadata, metrics, glyph lookup. |
| `MidiDriverFactory` / `MidiDriver` / `JavaxMidiDriver` | MIDI backend abstraction and Java Sound implementation. |
| `MidiPortManager` / `MidiPortUsage` / `MidiPortInfo` | Output port policy, acquisition/release, port metadata. |
| `MidiNotePreview` | Preview note playback during entry. |

## Main frame, menus, options, dialogs

| Class | Responsibility |
|---|---|
| `MainFrame` | Main window, toolbar, menu bar, action registration, window focus MIDI policy; delegates file/tab lifecycle to `MainFrameFileController`. |
| `MainFrameFileController` | Package-private file and tab lifecycle controller: new/open/import/save/save-as/save-all, file history persistence, per-editor paths/import flags, tab panel creation/closing/titles, active editor selection, and close prompts. |
| `ButtonTabComponent` | Closeable tab header. |
| `PlayPauseButton` | Play/pause/stop state machine and player lifecycle; delegates tempo-based countdown timing/overlay to `CountdownController` and starts playback at the deadline. |
| `NoteDurationButtons` / `NoteAccidentalButtons` / `NoteheadButton` / `ItemColorButton` | Toolbar entry-state controls and popup selectors. |
| `CountdownController` / `CountdownOverlay` / `CountdownPresenter` / `CountdownSnapshot` / `CountdownQuality` | Package-private countdown scheduler/controller (monotonic deadlines, coalesced EDT snapshots, adaptive quality), non-interactive glass-pane overlay with cached glyph sprite, presenter contract, immutable snapshot, and quality enum. |
| `ThemeColor` / `HairpinIcon` / `NoteAttributeIcon` / `SlurTieIcon` / `SmuflIcon` / `StemDirectionIcon` / `NoteheadIcon` / `NoteGlyph` / `NoteheadMenu` | Theme colors, toolbar icons, shared note glyph geometry, and the notehead selector menu builder. |
| `MainMenuBar` / `*Menu` / `ShowManageObjectsAction` / `ShowUserToolAction` | Declarative menus and Tools commands for Manage Objects and User Tool. |
| `ToolBarActions` / `DefaultToolBarActions` | Toolbar mode query contract and default implementation. |
| `OptionsDialog` and `*OptionsPanel` / `AbstractOptionsPanel` | Options UI panels. |
| `ElementDialog` / `NoteDialog` / `RestDialog` / `BarDialog` / `ClefDialog` / `KeySignatureDialog` / `TimeSignatureDialog` / `TempoDialog` / `TempoVarianceDialog` / `DynamicDialog` / `DynamicVarianceDialog` / `MpcDialog` / `SpecialEndingDialog` / `SustainPedalDialog` / `TextDialog` / `LyricsDialog` / `StaffPropertiesDialog` / `PageSetupDialog` / `InstrumentChangeDialog` / `MultiRestBarDialog` / `FileHistoryDialog` / `EditorZoomDialog` / `UserObjectDialog` / `ManageObjectsDialog` / `UserToolDialog` / `UserToolPromptDialog` / `InsertObjectDialog` | Element, staff, plugin object/property, Manage Objects, and user-tool editing/chooser/prompt dialogs and shared form/placement/visibility helpers. |

## Actions

| Class | Responsibility |
|---|---|
| `ActionId` | Action command ID constants. |
| `ActionRegistry` / `ActionInitializer` | Registration, lookup, active-editor propagation, key binding installation, initial action set. |
| `BaseAction` / `EditorAction` / `StubAction` | Action base classes with fluent metadata, editor-scoped dispatch, disabled placeholders. |
| `CursorMoveAction` / `StaffNavigateAction` / zoom actions | Navigation and zoom commands. |
| `Select*Action` / `MoveSelectionAction` | Selection and horizontal movement commands. |
| `EnterNoteAction` / `EnterChordAction` / `RemoveLeftElementAction` / `RemoveChordNoteAction` / `NoteAttributeAction` / `NoteDotAction` / `StemDirectionAction` / `HairPinAction` / `SlurTieAction` / `NoteheadPaletteAction` / `LyricsEditorAction` / `PropertiesAction` | Score editing and note-attribute commands. |
| `Insert*Action` | Insertion commands for bars, rests, clefs, signatures, tempo/dynamics, text, endings, pedals, instruments, MPC. |
| `StaffEditAction` / `Toggle*Action` | Staff add/remove/move and mode toggles. |
| `NewFileAction` / `OpenFileAction` / `Save*Action` / `ShowFileHistoryAction` / `QuitAction` / `PageSetupAction` / `PrintPreviewAction` / `PrintAction` / `ExportPdfAction` | File/frame and print/export commands. |
| `ActionMetadata` / `ToggleBinding` / `IntBinding` | Named action registration metadata and typed state toggle/update bindings used by stateful editor actions. |
| `BeamAction` / `TupletAction` / `PlayPauseScoreAction` / `StopScoreAction` | Beam/triplet selection edits and playback control commands. |

## Editor view and layout

| Class | Responsibility |
|---|---|
| `ScoreEditor` | Live score model, staff view tree, cursor, undo manager, dirty/selection listeners, zoom, headers, paint entry; delegates background layout scheduling, viewport anchor/restore, and playback highlight. |
| `ScoreEditorLayoutScheduler` | Package-private coalescing layout scheduler: daemon layout executor, `layoutRunning`/`layoutDirty` flags, compute lock, warm-up, and EDT/worker/apply timing logs. |
| `ViewportAnchorController` | Package-private viewport anchor/restore controller: focused-staff/bar snapshot, pinned-bar and mouse-zoom restoration, cursor/focused-staff visibility scrolling, and score-load pointer reveal/flash. |
| `PlaybackHighlightController` | Package-private playback highlight controller: pending timestamp queue/EDT flush, dirty-rect union, jump-zone viewport scrolling, and stop-playing clear. |
| `StaffEditor` | Per-staff element list, bounds, selection manager, drawing orchestration, incremental insert/remove, model-to-view lookup (`findViewElement`), `rebuildHairpins`/`rebuildSlurTies`/`rebuildLyrics`, lyric drawing, play highlight state; delegates geometry/staff-line tiling and clef/key cache lookup. |
| `StaffGeometry` | Package-private staff geometry helper: line count/glyph, staff/position Y, lyrics extra height, left margin/group indent, and clipped staff-line glyph tiling. |
| `StaffClefKeyCache` | Package-private binary-search cache of effective clef/key elements by staff-local X; built from elements and invalidated after edits. |
| `Cursor` | Cursor position/pitch/bar anchoring, movement, repaint bounds, highlight drawing. |
| `SelectionManager` | Per-staff anchor/end/applied selection indices. |
| `ScoreEditorAbstractHeader` / `ScoreEditorBarsHeader` / `ScoreEditorStavesHeader` | Scrollable header painting and layout sizing; the bars header derives bar lines and measure numbers from the focused staff and refreshes on focus changes and layout apply. |
| `ScoreReminderViewport` | Viewport painting sticky clef/key reminder overlay after content. |
| `ScoreDrawContext` / `EditorUtils` / `ScoreFonts` / `ZoomLevels` / `StaffGrouping` / `LyricPlanner` / `PlayHighlight` / `VisibilityResolver` / `ViewportBounds` / `MusicalElementQuery` / `InsertChoices` / `InsertChoicePopup` | Drawing scratch context, shared geometry, font resolution, zoom levels, staff groups, lyric placement, dirty-rect/culling helpers, pure editor/viewer visibility resolution, viewport clamping bounds, element lookup, insertion preview/popups. |
| `MusicalElement` / `MusicalEvent` / `MusicalElement` hierarchy helpers | View element contracts and visitors. |
| `AbstractRebuildEdit` | Shared base for model-mutate-then-rebuild edits: holds the editor, rebuild helper(s), and optional staff selection snapshot/restore. |
| `BeamEditPlanner` / `EditBeam` | Pure beam-marker toggle/split/merge planner over valid FIRST..END groups (grace-skip/rest-gap selection rules) and undoable staff-scoped edit applying/restoring its marker changes. |
| `TupletSpec` / `TupletEditPlanner` / `EditTuplet` | Ratio-aware tuplet specs (`TRIPLET(3,2)`, `DUPLET(2,3)`), pure selection/edit planner (selection count 2 -> duplet / 3 -> triplet, equal non-grace rhythmic elements, chord duration2, exact complete-group toggle-off), and undoable staff-scoped edit restoring divisor/time/position metadata. |
| `Edit*` classes (`EditAddNote`, `EditAddRest`, `EditAddChordNote`, `EditRemoveElement`, `EditRemoveChordNote`, `EditElement`, `EditStaff`, `EditStaffProperties`, `EditPageSetup`, `EditSpecialEnding`, `EditSustainPedal`, `EditLyrics`, `EditArticulation`, `EditHairPin`, `EditDots`, `EditDuration`, `EditAccidentals`, `EditCourtesyAccidentals`, `EditStemDirection`, `EditSlurTie`, `EditTieSelection`, `EditMoveSelection`, `EditBarStyle`, `EditZoom`, `EditAddArticulatedNote`, `EditAddArticulatedChordNote`) | Undoable model/view edits; rebuild-only edits extend `AbstractRebuildEdit`. |
| `NoteEditorBuider` | Model-to-view tree builder and beam/ending analysis; supports full and single-staff fills (`fillStaff`), delegates hairpin and slur/tie pass logic to `HairpinPlanner` and `SlurTieLinker`. |
| `HairpinPlanner` | Shared hairpin run/span planner used by the builder and incremental hairpin edits. |
| `SlurTieLinker` | Shared slur/tie arc linker/relinker used by the builder and incremental slur/tie edits. |
| `ScoreLayout` / `TimeSlice` | Layout orchestration and time-slice grouping. |
| `Constraint` / `ConstraintNode` / `ConstraintsSolver` / `MusicalEventsConstraintsSolver` / `MusicalEventsConstraintMinDistance` / `MusicalEventsConstraintSamePosition` / `MusicalEventsConstraintBarMinDistance` / `MusicalEventsConstraintGroupPosition` / `TimeSlicesConstraintsSolver` / `TimeSlicesConstraintLayout` / `PositionedMusicalElementConstraintsSolver` | Constraint graph and relaxation solvers; `PositionedMusicalElementConstraintsSolver` is a deterministic compute-only layout helper (no iterative solve) configured via nested `Config`, `Sinks`, and `SideSinks` records. |
| `PositionedMusicalElement` / `PositionedMusicalItem` / `NoteHeadItem` / `RestItem` / `ChordLayout` / `MusicalElementsGroup` / `SlurTieArc` / `LyricSyllable` | Positioned notation drawing units and grouping; constructors accept `MusicFont` directly rather than `ApplicationContext`; `PositionedMusicalElement.getLeftOverhang` exposes accidental/notehead left overhang to layout. |
| `ElementStyle` / `NoteHeadSpec` / `AccidentalMark` / `GraceKind` / `ArcPlacement` / `PositionedMusicalElement.LayoutSpec` | Named element-construction metadata: style triple, notehead spec builder, accidental display mode, normal/grace distinction, forced arc placement, and positioned layout extras. |
| `StemSide` / `StemPresence` / `PositionedMusicalElement` draw records | Named stem direction, stem-side presence, and private drawing geometry requests (`StemGeometry`, `StemFlags`, `ArcDrawRequest`, record `BeamPosition`). |
| `BarElement` / `ClefElement` / `KeySignatureElement` / `TimeSignatureElement` / `TempoElement` / `DynamicElement` / `TempoVarianceElement` / `DynamicVarianceElement` / `MpcElement` / `SustainPedalElement` / `TextElement` / `EndingElement` / `InstrumentChangeElement` / `MultiBarRestEndElement` | Timeless notation/expression elements; constructors accept `MusicFont` directly rather than `ApplicationContext`. |
| `MultiBarRestStartElement` | Multi-bar rest span coordinator; constructs per-bar viewer elements and still receives `ApplicationContext` for viewer-mode toolbar state. |
| `BarElement` / `ClefElement` / `KeySignatureElement` / `TimeSignatureElement` / `MultiBarRestStartElement` / `MultiBarRestEndElement` / `TempoElement` / `TempoVarianceElement` / `DynamicElement` / `DynamicVarianceElement` / `HairpinElement` / `EndingElement` / `TextElement` / `SustainPedalElement` / `InstrumentChangeElement` / `MpcElement` / `ArticulationItem` | Additional view elements and items. |

## Domain model, parsing, native format, instruments

| Class | Responsibility |
|---|---|
| `Score` / `ScoreProperties` / `Staff` / `StaffProperties` / `StaffInstrument` / `StaffSettings` / `StaffLabels` / `Lyrics` / `PageSetup` / `Margins` / `SongInfo` / `Editor` / `Fonts` / `Font` / `Visibility` | Score and staff metadata model. |
| `DurationTiming` | Shared dotted plus explicit tuplet `time/notes` duration-to-tick conversion used by layout and playback; legacy divisor-only fallback preserves old files. |
| `VisibleElement` / `SoundingElement` / `Note` / `Chord` / `Rest` / `Bar` / `MultiRestBar` / `Clef` / `KeySignature` / `TimeSignature` / `Tempo` / `TempoVariance` / `Dynamic` / `DynamicVariance` / `HairPin` / `Ending` / `Text` / `SustainPedal` / `InstrumentChange` / `Mpc` | Visible element model hierarchy and supporting enums. |
| `VisitableElement` / `VisitableElementVisitor` | Model visitor contract used by the editor builder and player. |
| `NwcTextParser` / `NwcText` / `NwcTextElement` / `NwcTextProperty` / `NwcTextSpecial` / `NwcTextString` / `NwcTextValue` | `.nwctxt` token parser and intermediate representation. |
| `NwcModelBuilder` | Builds the model `Score` from `NwcText`. |
| `MgzScoreReader` / `MgzScoreWriter` / `MgzScoreCodec` / `MgzElementCodec` / `MgzFormatException` | Native `.mgz` load/save, validation, score/element JSON mapping. |
| `MgzFile` / `MgzScore` / `MgzStaff` / `MgzUiState` / `MgzCaret` / `MgzSelection` and related DTO records | JSON DTO shapes for native format. |
| `InstrumentDefinition` / `NwcitreeParser` / `InstrumentLibrary` | `.nwcitree` parsing and active instrument library. |

## Lua scripting, plugins, and user tools

| Class | Responsibility |
|---|---|
| `LuaRuntime` / `LuaSession` / `LuaScript` / `LuaScriptException` / `LuaTimeoutException` | LuaJ compile cache (BOM/CRLF safe), single-thread-owned sessions, function invocation, and timeout-guarded execution. |
| `LuaEnvironment` / `LuaTimeoutGuard` / `StringBuilderLib` / `NwcTxtTables` | Sandbox globals (`string`/`table`/`math`/`bit32`), `StringBuilder`, NWC version/token tables, `nwc`/`nwcdraw`/`nwcui`/`nwcplay` package setup, and instruction-hook timeout guard. |
| `script.host.*` (`ScriptHosts`, `LuaHostBridge`, `DrawingHost`, `NavigationHost`, `ToolboxHost`, `PlaybackHost`, `UiHost`, `ClipHost`) | Host interfaces and Lua bridge boundaries keeping Swing/Java2D/model access behind adapters. |
| `PluginCatalog` / `PluginDescriptor` / `PluginFolderLocator` / `PluginApiAudit` / `PluginSpecField` / `PluginMenuItem` | Plugin discovery (Windows/Wine/manual folders, `.dl`/`.bak` ignored), Manage Objects flags and persistence, API audit, spec metadata, menu entries. |
| `PluginRuntime` / `PluginInstance` / `PluginEventBridge` / `PluginPlaybackContext` | Loaded event-table lifecycle, spec filtering/defaulting, hook dispatch (`create`/`audit`/`spin`/`menu*`/`onChar`/`transpose`/`span`/`width`/`draw`/`play`), timeout/error containment and cached timed-out state, `nwc.ntnidx`/`nwc.drawpos`/`nwcdraw`/`nwcui`/`nwcplay`/`nwc.toolbox` bridge, SMuFL symbol translation. |
| `NwcSymbolMap` | NWC `StaffSymbols`/`StaffCueSymbols`/NWC2STDA glyph map to bundled Bravura SMuFL codepoints for compatible plugins. |
| `UserToolRuntime` / `UserToolDescriptor` / `UserToolResult` / `UserToolPromptHandler` / `UserToolBridge` / `ConsoleToolAdapter` / `UnknownFieldGuard` | Embedded/standalone/console tool discovery and execution, `nwcut` object model (`nwcFile`/`nwcStaff`/`nwcItem`/`nwcNotePos*`/`nwcOptGroup*`/`nwcPlayContext`), prompts/reports, child-process protocol, and unknown-field diff/disable safety. |
| `UserObjectElement` | View element for `|User|` objects: cached plugin width/span, plugin draw/placeholder/anchor, edit-only tear-drop/dashed width line, timeout fallback. |
| `PageRenderContext` / `SystemStartElements` | Page-level print drawing context (page box, page/system counters, margins) and StaffSig/Span auto-insertion at later system starts. |

## Printing and page layout

| Class | Responsibility |
|---|---|
| `PrintSettings` / `PageBox` / `PaperFormat` / `PageOrientation` / `PageFormatMode` | Immutable page geometry snapshot (paper, orientation, DPI, margins/mirroring, visible staves, print scale) and coordinate conversions. |
| `PrintView` / `PrintViewContext` / `PrintViewBuilder` / `PrintColorPalette` / `ScoreViewContext` | Detached reader-mode print tree, fixed print zoom/palette/visibility, and render-context contract shared with the live editor. |
| `MeasureIndex` / `Measure` / `MultiRestGroup` / `MeasureCounter` | Printed measure intervals, shared measure numbering (skips `excludeFromBarCount`), forced system break flags and multi-rest groups. |
| `SystemBreaker` / `SystemBreak` / `SystemStartState` / `StaffStartState` / `SystemStartElements` / `CrossSystemArc` / `HorizontalJustifier` | Width/forced system breaking, start-of-system running clef/key/time state, synthetic start events, cross-system arc records and horizontal spacing distribution. |
| `PagedScoreLayout` / `PagedSystem` | Per-system `ScoreTimeSolver` solve (including synthetic start events and left-barline gap) and horizontal justification. |
| `PageComposer` / `PrintPage` / `PrintSystem` / `PrintStaffLayout` / `PrintDocument` / `PrintTextBlock` / `PrintTextRole` / `TextAnchor` | Page stacking, title block, staff labels, page/bar numbers, separators, vertical justification, cursor-tick page lookup. |
| `PageRenderer` | Paints a composed page in reader mode (staff lines/groupings/bars, events including plugin User objects, hairpins/lyrics, stubs, text blocks/separators) under a full-page clip with `PageRenderContext`. |
| `PrintDocumentPaginator` / `PrintPreviewModel` / `PrintPreviewDialog` / `PrintPreviewSettingsPanel` | Cancellable pagination and preview dialog state: navigation, zoom/fit, page format/scale controls, cursor-page open. |
| `PrintablePageFormat` / `PrintDocumentPrintable` / `PrintJobRunner` | Java printing PageFormat/imageable-area transform, `Printable` adapter, EDT printer dialog + background print worker and job naming. |
| `PdfExporter` / `PdfExportRunner` | Vector PDF rendering through PDFBox/PDFBox-Graphics2D (embedded TTF subsets + vector outlines), metadata, atomic temp-file move, save dialog/background export. |

## MIDI playback and automation

| Class | Responsibility |
|---|---|
| `ScorePlayer` / `Player` / `PlayerSequencerImpl` / `PlayerException` | Player creation and sequencer master/slave lifecycle. |
| `ScorePlayerVisitor` / `MidiMessages` / `PlayerMessage*` / `PlayerSequencerMessageVisitor` | Model-to-MIDI event generation, message ordering, and sequence insertion. |
| `PlaybackStartResolver` / `PlaybackStartSetup` / `PlaybackTiming` / `DurationTiming` / `TempoTiming` / `PlaybackCountdown` / `StaffPlaybackTimeline` / `TiePitchTracker` / `DynamicAutomationPlanner.RampSpec` / `ScorePlayerVisitor.NoteSpan` | Start tick resolution, mid-score MIDI state restoration, shared dotted/tuplet duration tick conversion (`DurationTiming`), written duration timing, shared tempo/beat timing, first-tempo countdown planning, single-pass staff playback timing/context projection, tie-aware octave-preserving pitch carryover, and named internal ramp/note timing records. |
| `ScoreAutomationPlanner` / `DynamicAutomationPlanner` / `TempoAutomationPlanner` / `MpcAutomationPlanner` / `AutomationTimeline` / `AutomationTarget` / `AutomationCurve` / `AutomationEmitter` / `LinearAutomationCurve` / `StepAutomationCurve` | Automation planning, curves, and MIDI emission. |
| `MidiDriver` / `JavaxMidiDriver` / `MidiOutputDevice` / `MidiInputDevice` / `MidiPortManager` / `MidiNotePreview` / `SilentMidiDriver` | MIDI device/port infrastructure and test driver. |
