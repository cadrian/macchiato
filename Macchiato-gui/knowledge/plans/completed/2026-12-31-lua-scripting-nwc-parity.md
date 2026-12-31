---
type: Plan
title: "Lua scripting and User objects: NWC parity"
description: "Plan to implement NWC's Lua 5.2 object-plugin and user-tool runtimes, including lossless nwctxt handling, User object rendering/editing/playback, and script-driven score tools."
---

# Status

**DONE** (2026-12-31) — all seven phases implemented, verified, documented, and moved to completed.

# Goal

Reach NWC parity for its two Lua scripting surfaces and stop silently dropping
`|User|` elements:

1. **Object Plugin API** for custom staff objects (`|User|<Object-Type-Name>|...`),
   implemented by `*.nwcuser.lua` scripts: properties/property dialog, rendering
   and width in editor/viewer/print, MIDI playback, and editor hooks.
2. **User Tool API** for Lua and console tools that transform the selected
   notation or a whole file as `nwctxt` text.

The Lua runtime is a positive value, not a "questionable value" item: it is the
only path to NWC custom-object parity, it is the extension mechanism for
scripted notation edits and MIDI-producing objects, and it preserves existing
NWC plugin/user-tool workflows. The gap-analysis wording and statuses must be
corrected in the same work.

A real installed corpus of **33 `*.nwcuser.lua` scripts** from an NWC 2.75a Wine
installation is the compatibility baseline. These are not toy examples:
staff-signature generators, custom noteheads, melisma extenders, page-text
masters, tablature generation, guitar/ukulele chord diagrams, envelope
controllers, trills, tremolos, glissandi, slurs, arpeggios, and MIDI parameter
objects. They exercise both the Object Plugin API and embedded `nwcut` user
tools.

Macchiato's own DSL (`Macchiato/`) remains the separate MIDI humanization
engine. Lua is the NWC-compatibility and score-extension layer; an optional
Macchiato bridge can follow once NWC parity exists.

# NWC API analysis (verified from official sources)

Sources: NWC 2.75a help pages ("Program Customization with Lua", "User Tool
Command", "Introduction to User Tool Development", "Insert Object Command",
"Manage Objects", "Custom Object Properties"), the official Object Plugin API
repository (`github.com/nwsw/nwcplugin-api`), and the official Lua API site
(`lua.noteworthycomposer.com/usertool/`).

## Shared runtime facts

- NWC embeds **Lua 5.2**.
- Two separate entry points with different environments:
  - Object plugin scripts are loaded per object type from
    `<Object-Type-Name>.nwcuser.lua`.
  - User tools run against selected-staff or whole-file `nwctxt` text, either
    via the built-in Lua environment (`nwcut`) or as external console tools
    using stdin/stdout/stderr.
- The documented Lua environment exposes `string`, `table`, `math`, `bit32`,
  `StringBuilder`, and the NWC packages; it does not document `io`, `os`, or
  `debug`.
- NWC's model is line-oriented `nwctxt`: an object line consists of
  `|<ObjType>|[<UserType>|]|Key:Value|...`, with nested option trees encoded via
  `=`, commas, and quoted strings. Properties can be unknown to the GUI and must
  survive round-trips.

## Object Plugin API

An object line looks like:

```nwctxt
|User|xyAnalyzer.demo|Pos:8.5|Method:xyLyric|Parm1:2|Color:1
```

The type name is the second field; common properties include `Pos`, `Class`
(`Standard`, `StaffSig`, `Span`), `Color`, `Visibility`, and `Wide`. Custom
properties follow.

The script returns a table:

```lua
return {
	spec      = { ... },
	menu      = { ... },
	nwcut     = { ['Action'] = 'Clip' | 'File' },
	create    = function(t) end,
	audit     = function(t) end,
	spin      = function(t, dir) end,
	onChar    = function(t, c) end,
	transpose = function(t, semitones, notepos, updpatch) end,
	play      = function(t) end,
	span      = function(t) end,
	width     = function(t) end,
	draw      = function(t) end,
	menuInit  = function(t) end,
	menuClick = function(t, menuidx, choice) end,
}
```

- `spec` filters and defaults object properties: `text`, `enum`, `bool`, `int`,
  `float`, with `default`, `min`, `max`, `step`, `list`, `label`, `width`,
  `separator`, `labelFirst`. Bool accepts `y/yes/true/1`; numeric values clamp;
  enum falls back to default. `t` is filtered through `spec`; `nwc.isset` and
  `nwc.rawget` bypass it.
- Event contexts are restricted: `create/audit/spin/onChar/menuClick` are edit
  context; `play` has `nwcplay`; `width` is predraw context; `draw` has
  `nwcdraw`; `menuInit/span` are fetch context; `transpose` has read-only
  `nwcplay`.
- Support packages:
  - `nwc`: constants (`VERSION`, `VERSIONDATE`, `VERSIONTEXT`, `VERSIONKEY`),
    `txt` enumerations for NWC tokens (`NoteDuration`, `BarLineType`,
    `TextExpressionFonts`, `StaffProperties`, `SongInfoFields`,
    `PageSetupFields`, `UserObjClassTypes`, `UserPropValueTypes`, `SpanTypes`,
    etc.), `hasTypeface`, `isset`, `rawget`, `getRunContext`, debug/memory
    helpers, default `ntnidx` and `drawpos` references.
  - `nwc.ntnidx`: staff navigation/walk (`first/last/next/prior/span`), object
    inspection (`objType`, `objProp`, `propTable`, `userType`, `userProp`),
    note-position queries (positions, pitch notation, duration base, dots,
    accidentals via context, beams/triplets/ties/slurs/articulations, mute,
    grace, lyrics, stem direction), and `find` filters (`user`, `objType`,
    `duration`, `note`, `noteOrRest`, `noteRestBar`, `noteAt`, `bar`, `clef`,
    `key`, `timesig`, `dynamic`).
  - `nwc.drawpos`: geometry references for the current or neighboring item
    (`xyAnchor`, `xyTimeslot`, `xyRight`, `xyNoteHead`, `xyNoteAccidental`,
    `xyStemAnchor`, `xyStemTip`, `xyAlignAnchor`, `xyLyric`), lyric/bar counters,
    and visibility/auto-insert flags.
  - `nwcdraw`: coordinate system `(0,0)` at the object anchor; X in notehead
    widths and Y in staff positions. Text/font classes and metrics
    (`calcTextSize`, `setFontClass`, `setFont`, `setTypeface`, etc.), page/staff/
    song metadata, target and page/system counters, `isDrawing`, `isAutoInsert`,
    `isHidden`, `width`, and drawing primitives (lines, `lineBy`, curves,
    Bézier, rectangles, rounded rectangles, ellipses, paths with fill/stroke,
    `text`/`strokeText` with rotation, alignText, pen style/thickness, whiteout,
    opaque mode, `barSegment`, `hintline`, `moveTo/moveBy`, `xyPos`,
    `intersectBeam`). `width` event may only query; `draw` may render.
  - `nwcui`: modal `askbox`, `msgbox`, `prompt` (text/multiline/int/float/
    coordinate/list/multiselect), `fontdlg`; only in `create`/`menuClick`.
  - `nwcplay`: PPQ/SPP constants, current channel/port/clef/transposition/time
    signature/bar length/note velocity/performance style, `getNoteNumber`,
    `calcDurLength`, `note(offset, duration, midiNote[, velocity])`, and
    `midi(offset, command, data1[, data2])` with NWC command names or MIDI
    command bytes, restricted by `MAXSPPOFFSET`.
- Class behaviors: `Standard` is text-expression-like; `StaffSig` auto-inserts
  at printed system starts with `isAutoInsert` set; `Span` renders after normal
  items and optionally returns `(size, SpanTypes)` from `span`.
- `menu`/`menuInit`/`menuClick` provide right-click context commands; `spin`
  handles +/-; `onChar` handles selected-object key presses; `transpose` reacts
  to staff transposition.

## User Tool API

- NWC passes selected notation or the whole file as `nwctxt` text. Console
  protocol: stdin = clip text; stdout = replacement text or report; stderr =
  warnings; return codes `0` (output accepted), `1` (error), `99` (stdout is a
  report only). Prompt directives use `<PROMPT:label=*|#|#range|list>`.
- Built-in `nwcut` environment:
  - `nwcut.loadFile()` returns `nwcFile`; `nwctxt` item iteration
    (`setlevel(0..2)`, `items`, `getitem`), `objtyp`, classification helpers
    (`ClassifyLine/ObjType/OptTag`), text encode/decode, accidental/clef
    helpers, `writeline/write/warn`, `status` return codes, `prompt/msgbox/askbox`,
    `nwcversion`, `clock`, `typeOf`, properties (`Mode`, `FileName`,
    `StartingLine`, `EndingLine`, `HdrVersion`, `SavePending`, `ReturnMode`,
    `ItemLevel`).
  - `nwcFile`: `SongInfo`, `Editor`, `PgSetup`, `PgMargins`, `Font` map, `Staff`
    list, `getSelection/setSelection`, `forSelection(filterproc)` (replacement
    item, list of items, or `'delete'`), `load`, `save`.
  - `nwcStaff`: `AddStaff`, `StaffProperties`, `StaffInstrument`, `Lyrics`,
    `Lyric` lines, `Items`, `add`, `save`.
  - `nwcItem`: `ObjType`, `UserType`, `Opts` nested table, `Get/GetNum`,
    `Provide`, `Is/IsFake/IsNoteRestChord`, `HasDuration`, `NoteDurBase`,
    `NoteDots`, `AllNotePositions`, `ContainsNotes`, `GetUserType`, `WriteUsing`,
    `__tostring`; constructor from clip text.
  - `nwcNotePos`, `nwcNotePosList`, `nwcOptGroup`, `nwcOptList`: parse/write
    note positions (`Position`, `Accidental`, `Notehead`, `Tied`, `Color`) and
    option trees/lists.
  - `nwcPlayContext`: tracks clef/octave/key/run key/transposition/ties/slur/
    bar number/endings and computes note names, octaves, accidentals, MIDI
    pitch.
  - `StringBuilder`: append/prepend/reset and `WriteUsing` conversion.
- Level 2 item construction is required for `nwcPlayContext` and typed
  `Opts`/note-position manipulation.

## Installed plugin corpus findings (33 scripts)

The installed NWC `UserPlugins` folder contains 33 `*.nwcuser.lua` files (plus
`.dl` download copies and `.bak` backups, which must not be loaded). Observed
usage across the corpus:

| API/event | Scripts using it | Compatibility implication |
|---|---:|---|
| `draw` | 33/33 | Every object is rendered through `draw`. |
| `spec` | 32/33 | Property schemas are pervasive; at least one script relies on defaults without a spec. |
| `create` | 22/33 | New-object defaults and UI prompts happen at insertion. |
| `width` | 22/33 | **11 scripts omit `width` and compute width from `draw` when `not nwcdraw.isDrawing()`**. NWC must call `draw` in predraw/width context as a fallback. |
| `audit` | 16/33 | Callback also performs migrations (`Speed` -> `Rate`, old class/font fixes) and class recalculation (`Standard`/`Span`). |
| `spin` | 17/33 | `+`/`-` edits object parameters and must clamp through `spec` by reassigning the value. |
| `play` | 13/33 | MIDI playback is a major use case, not an edge case. |
| `nwcut` | 10 active (11 files contain an entry point, one commented out) | Plugin files embed user tools behind `if nwcut then ... return end`, expecting `arg[1]` = object type and `arg[2]` = action. |
| `nwcdraw` | 33/33 | All drawing primitives, `getMicrons`, font class/size/style, paths, pens, opaque/whiteout, `getTarget`, `isDrawing`, `width`, and `xyPos` are used. |
| `nwc.ntnidx` / `nwc.drawpos` | 25+ scripts | Navigation, geometry, note-position queries, lyrics, spans, and cross-staff/system scans are core, not optional. |
| `nwc.toolbox` | 12/33 | `nwc.toolbox.genSigName` and `nwc.toolbox.drawStaffSigLabel` are used by StaffSig objects. They are absent from the fetched 2.75a API docs, so they must be treated as an undocumented required surface and verified against the Wine/NWC install. |
| `StaffSig` class | 13/33 | Printed-system auto-insertion and the StaffSig label utility are required for common plugins. |
| `Span` / span geometry | 11 files reference span; `span` callback observed in Glissando, LineSpan, Trill | Cross-system span detection, `drawpos:find('span', ...)`, `isAutoInsert`, and span ordering are required. |
| `menu`/`menuInit`/`menuClick` | 5/33 | Brace, ChordPlay, GuitarChord, Ottavamatic, Slur use right-click context menus. |
| `onChar` | 4/33 | Envelope, Glissando, Slur, TremoloSingle handle direct character shortcuts. |
| `transpose` | 2/33 | ChordPlay and Ottavamatic respond to staff transposition. |
| `nwcui` | 6/33 | ChordPlay, DrumStaff, GuitarChord, Ottavamatic, PageTxt, Ukulele use prompts/askbox/font dialog during create/menu actions. |
| `nwcdraw` page/print context | PageTxtMaestro | `getPageRect`, `getPageCounter`, `getSystemCounter`, `getPageMargin('Mirror')`, and `getPageSetup('StartingBar')` are used to draw page text before/after systems on printed pages. |
| `nwcPlayContext` | TabStaff | User-tool script uses `nwcPlayContext.new()`, `:put`, `GetNoteMidiPitch`, `FindTieIndex`, `AllNotePositions`, `Items`, `StaffProperties.Opts`. |

Concrete quirks observed in the corpus that the plan must accommodate:

- **Load-time environment:** scripts run top-level code while loading, including
  `local userObjTypeName = ...` (type name vararg), `nwc.VERSIONDATE` checks
  (`assert((nwc.VERSIONDATE or '00000000') >= '20161207')`), `nwc.hasTypeface`,
  `nwc.txt`, `nwc.ntnidx.new()`, `nwc.drawpos.new()`, `nwc.toolbox.genSigName`,
  and `nwcdraw.user.new()`. The init context must expose these before the
  returned event table is read.
- **Encoding/line endings:** scripts include UTF-8 with BOM (`DrumStaff`) and
  CRLF files. Strip BOM before compiling; accept CRLF.
- **File naming:** type name comes from the filename (`ChordPlay.nw.nwcuser.lua`
  -> `ChordPlay.nw`) and is passed as `...`; scripts ignore `.dl` and `.bak`.
- **Legacy action names:** `nwcut` return action values use both documented
  `'Clip'`/`'File'` and observed legacy `'ClipText'`/`'FileText'`. Accept both.
- **Embedded user-tool dispatch:** when invoked as a user tool, the script is
  executed with a global `nwcut` and `arg[1]=objectType`, `arg[2]=action`; it
  runs its `if nwcut then ... return end` block and does not return an event
  table. This must be a distinct entry path from object-plugin loading.
- **`nwcdraw` font/style overloads:** scripts use full style words
  (`'Italic'`, `'Bold Italic'`) as well as `'b'`, `'i'`, `'r'`; negative font
  sizes (`setFont('Times', -size, 'b')`); and optional extra arguments such as
  `setFontClass('PageSmallText', 3)`. Support documented forms plus these
  observed forms, and verify the extra-argument behavior against NWC.
- **`nwcdraw` draw/width convention:** scripts return a number from `draw` when
  `nwcdraw.isDrawing()` is false, and use `nwcdraw.width()`/`nwcdraw.user:width()`
  for the reserved width inside `draw`.
- **Coordinate helpers:** `nwcdraw.getMicrons()` is used in almost every drawing
  script to convert staff units into pen thickness (`local _, my =
  nwcdraw.getMicrons(); thickness = my * factor`); `getAspectRatio()` is used to
  normalize X/Y. `nwcdraw.getTarget()` returns `edit`/`view`/`print`/`selector`
  and scripts branch on it; `drawpos:isAutoInsert()`/`isHidden()` are used for
  system-start and hidden behavior.
- **`drawpos`/`ntnidx` state:** scripts create references at load time and reuse
  them across events. NWC's documented rule is that references are bound to the
  current object on first use in an event; implement that reset semantics and
  keep references independent. Scripts also compare (`<`, `>`), cross-assign via
  `a:find(b)`, call `:reset()`, and dispatch methods dynamically by string
  (`drawpos[f](drawpos, i)` in Melismatic/VerseNumbers).
- **`nwcItem`/nwcut mutability:** user tools mutate root property tables and
  nested structures directly: `o.Opts.Pos`, `o.Opts.Class`, `o.Opts.Name`,
  `o.Opts.Dur[duration]`, `o.Opts.Dur2`, `o.Opts.Opts.Stem`,
  `o1:Provide('Opts', opts)`, `o:Provide('Pos', 0)`, and `item:Set('Pos', ...)`;
  `nwcItem:Get(...)`, `GetNum`, `Provide`, `Is`, `IsFake`, `GetUserType`,
  `AllNotePositions`, `__tostring`; `nwcStaff.Items` is a mutable Lua list
  (`table.insert`), `StaffProperties.Opts.BoundaryBottom` is mutable,
  `score:getSelection()` returns `(staff, start, end)`, `score:setSelection` and
  `forSelection` are used, and `score:save()` writes the edited model.
- **`nwc.txt` and bit32:** `TextExpressionFonts`, `NoteScale`, `DrawPenStyle`
  are used in script spec tables; `XText.hmm` uses `bit32.rshift/band` for UTF-8
  encoding. Lua 5.2 `bit32` must be present.
- **Print page drawing:** `PageTxtMaestro`/`PageTxt` objects render page-level
  text and margins using page counters, system counters, mirror margins, and
  `getPageRect`; this is also an instance of a broader existing Macchiato
  drawing-clipping limitation that must be fixed generally.

# Current Macchiato state (verified)

- `NwcTextParser` already special-cases `|User|<tag>|...` enough to parse the
  tag, but `NwcModelBuilder.parseUser()` is empty and no `User` model exists.
  Imported custom objects therefore vanish.
- `NwcTextElement` stores values in a `HashMap` and discards property order/raw
  representation; there is no nwctxt writer, no selection-clip extraction, and
  no line-level DOM for unknown/unsupported objects.
- `.mgz` has a model element codec for supported elements only; `formatVersion`
  is 1 and unknown element types fail.
- `VisitableElementVisitor` has no User visit method; `NoteEditorBuider`,
  `MgzElementCodec`, and `ScorePlayerVisitor` implement it and would need the
  new hook.
- `INSERT_OBJECT` is a `StubAction`; `Tools` has no `Manage Objects` or User
  Tools menu; no plugin/script folder option exists.
- `nwc.toolbox` (StaffSig label helpers), print page geometry (`getPageRect`,
  page/system counters), and the draw-as-width fallback used by 11 installed
  scripts do not exist in the current render pipeline.
- **Vertical clipping is staff-band based:** `ScoreEditor.paintComponent`
  culls a whole staff when the clip does not intersect `staffY..staffY+height`,
  and `PageRenderer` clips each printed system to `system.y() - zoom*0.25` plus
  `system.height() + zoom*0.5`. Standard elements that extend above/below the
  staff band (high/low ledger lines, tall beams/articulations, text, lyrics,
  page text) can be clipped or skipped. This is a general rendering defect, not
  only a user-object issue.
- Layout width/draw runs on two threads: `ScoreLayout.solve` on the layout
  worker and `draw` on the EDT. Lua states cannot be shared unsafely across
  them.
- Existing bundled sample `Macchiato/src/nwc2/MacchiatoFormula.nw.nwcuser.lua`
  documents the old plugin style (`userObjTypeName` hardcoded; incomplete
  `nwcplay.midi` call). It is useful as a compatibility fixture, not a
  functional reference.

# Architecture and integration design

```mermaid
flowchart TB
    subgraph MODEL["nwc model + text layer"]
        USERMODEL["UserObject model"]
        PARSER["NwcTextParser + lossless NwcTextElement"]
        WRITER["Nwctxt writer / line DOM"]
        MGZ["Mgz element codec"]
    end

    subgraph ENGINE["script engine (LuaJ)"]
        RUNTIME["LuaRuntime / LuaSession (Lua 5.2, sandbox, timeout)"]
        CATALOG["Plugin catalog + Manage Objects state"]
        PLUGIN["Object plugin loader + spec/event dispatch"]
        TOOLS["nwcut user-tool environment + console adapter"]
    end

    subgraph HOST["GUI / MIDI / IO adapters"]
        DRAW["draw/width host (Java2D + MusicFont + page context)"]
        NAV["ntnidx/drawpos host (StaffEditor/model)"]
        PLAY["nwcplay host (MidiMessages + playback context)"]
        UI["nwcui / plugin dialogs / Manage Objects / user tool dialogs"]
        CLIP["selection clip / file nwctxt"]
    end

    USERMODEL --> PARSER
    USERMODEL --> WRITER
    USERMODEL --> MGZ
    CATALOG --> PLUGIN
    PLUGIN --> RUNTIME
    TOOLS --> RUNTIME
    PLUGIN --> DRAW
    PLUGIN --> NAV
    PLUGIN --> PLAY
    PLUGIN --> UI
    TOOLS --> WRITER
    TOOLS --> CLIP
    CLIP --> PARSER
```

## Model and persistence

- Add `UserObject extends VisibleElement`:
  - `objectType` (the `|User|` tag);
  - `objectClass` (`STANDARD`, `STAFF_SIG`, `SPAN`) from `Class`;
  - ordered custom properties preserving field names, raw values, decoded text,
    and unknown fields; common `Pos`/`Wide`/`Color`/`Visibility` map to
    `VisibleElement`;
  - root fields and nested `Opts:` groups preserved separately, matching
    `nwcItem.Opts` access in real user tools (`o.Opts.Pos`, `o.Opts.Opts.Stem`,
    `o.Opts.Dur[...]`);
  - no dependency on a loaded script: a missing plugin still round-trips.
- The parser/visitor must carry the user tag through `NwcTextElement`. Upgrade
  `NwcTextElement` property storage to insertion order and expose raw
  serialization; keep the existing strict typed parser for model building while
  adding a generic line DOM for user tools that preserves unknown tags and
  fields (Spacer, PerformanceStyle, future objects).
- Add an nwctxt writer (`NwctxtWriter` or equivalent) able to serialize the model
  and selected staff ranges. It is required both for user tools and for future
  nwctxt export/clipboard parity. Unknown raw lines from imported nwctxt stay as
  raw lines until edited.
- `.mgz`: add `type: "userObject"` with object type, class, ordered properties,
  and common fields. **Keep `FORMAT_VERSION = 1`** (decision: Macchiato is not
  public yet; no migration burden). Round-trip must preserve property order and
  unknown properties.
- Extend `NwcTextParser` to accept a `Reader`/string as well as a path so clip
  text and in-memory user-tool output use the same parser.

## Plugin discovery and Manage Objects

- Add a **Plugin Catalog** owned by `ApplicationContext`/a dedicated service,
  populated from discovered plugin folders plus object types referenced by the
  current score (including missing-script entries).
- **Discovery folders:** support both native Windows NWC locations and Wine
  prefixes. Probe known NWC `UserPlugins` locations (for example Windows
  `C:\Users\Public\Application Data\Noteworthy Software\nwc2\UserPlugins` and
  equivalent Program Files/User Application Data locations) and Wine prefixes
  (`WINEPREFIX`, default `~/.wine`, searching `drive_c/users/Public/Application
  Data/Noteworthy Software/nwc2/UserPlugins` and per-user equivalents). If
  multiple installations exist, list/dedupe all discovered folders; allow manual
  folder overrides/additions in Options > Folders. Ignore `.nwcuser.dl` and
  `.bak` files.
- Add `Tools > Manage Objects…` (`ActionId.TOOLS_MANAGE_OBJECTS`), modeled after
  NWC's Manage Objects: a dialog listing each discovered object type (script
  name/path/status, version if present, found-in-current-file marker for missing
  scripts). Each row has exactly the two requested checkboxes:
  - **`Enabled`** — permits loading and executing the plugin (object rendering,
    playback, editor hooks, and embedded user-tool actions). When unchecked, the
    plugin is not executed; score objects of that type are preserved verbatim in
    the model and save, shown with a clear disabled/placeholder rendering in the
    editor, and omitted from `Insert Object…` and embedded tool lists. Missing
    scripts are listed as unavailable/disabled.
  - **`NWC 2.75a compatible`** — marks/enforces the strict NWC 2.75a API profile
    (documented 2.75a surface plus confirmed legacy aliases such as
    `ClipText`/`FileText` and `nwc.toolbox` once verified). The catalog's initial
    value is computed by an API-usage audit; the user can override it. Checked
    plugins run with strict API checks; unchecked plugins may use
    Macchiato extended/permissive surfaces and are visibly marked as
    non-2.75a-compatible. Both flags are persisted per object type in
    `ApplicationOptions`.
- Disabled or incompatible entries are diagnosable from the manager (warning
  text/tooltip and log), and changes invalidate the plugin catalog/caches and
  rebuild open editors so rendered objects update without reopening files.
- **Line-level model loss safety:** the user-tool runner computes a diff between
  the input and output line DOM before applying edits. If a tool changes or adds
  a field/tag/property that the model cannot faithfully represent (an unknown
  field), **abort the entire application** (leave the score untouched), show a
  warning identifying the plugin/tool, line, and field, and **mark that plugin
  disabled** (`Enabled=false`, persisted) in Manage Objects. Unchanged unknown
  fields/lines still pass through untouched. Re-enabling requires explicit user
  action in Manage Objects.
- **User-object timeout:** add a configurable timeout (`PluginTimeoutMs`, default
  1000 ms, positive value) in Options. Every Lua event invocation for a User
  object (`create`, `audit`, `spin`, `onChar`, `transpose`, `play`, `span`,
  `width`, `draw`, `menuInit`, `menuClick`) runs with a monotonic deadline guard
  in the Lua runtime (instruction-count hook/abort). Modal `nwcui` dialogs
  suspend the deadline while waiting for user input. On timeout: abort the
  callback, log a single warning, render/skip a safe fallback (no width/playback
  contribution) and cache the timed-out state for that element/render target
  until edit/rebuild so repeated paints cannot stall the UI. The guard must
  never let a stateful plugin block the EDT or layout worker indefinitely.

## Lua runtime

- Use **LuaJ** (`org.luaj:luaj-jse:3.0.1`, Lua 5.2-compatible, MIT), isolated
  behind a small `LuaRuntime`/`LuaSession` facade so the engine is replaceable.
- Sandbox globals: `string`, `table`, `math`, `bit32`, `StringBuilder`, and NWC
  packages; no `io`, `os`, `debug`, `package`, or JVM access unless a future
  explicit opt-in is designed. Route `print`/`nwc.debug` to SLF4J logging.
- Compile each script once into a cached chunk/prototype after stripping a UTF-8
  BOM. Support both entry paths: (a) object-plugin load with `... = objectType`
  and the init-context packages needed by the installed corpus (including
  `nwc`, `nwc.ntnidx`, `nwc.drawpos`, `nwcdraw.user`, `nwc.toolbox`,
  `nwc.hasTypeface`, `nwc.VERSIONDATE`), and (b) embedded user-tool entry with
  global `nwcut`, `arg[1]=objectType`, `arg[2]=action`, where the script runs
  its own `if nwcut then ... return end` block. Contain script errors per
  object/tool and log a single actionable warning.
- At the start of every event hook, re-bind all `ntnidx`/`drawpos`/`nwcplay.user`
  references created by that script to the current object on first use, preserving
  independent reference state within the event. Dynamic method lookup
  (`drawpos[methodName](drawpos, args)`) and reference comparisons/cross-finds
  must work.
- **Threading:** no Lua state is ever entered from two threads. Because layout
  solves run on a worker, `UserObjectElement.getPreferredWidth` must only return
  a cached width computed during editor/print view construction (on the EDT or
  in the print builder); it must never call Lua inside the solver loop. `draw`
  runs on the EDT. Playback script calls run on the thread building MIDI
  sequences through a serialized document session. Cache width per render
  target (`edit`, `view`, `print`, `selector`) and invalidate on element edit,
  zoom/viewer change, print rebuild, or script reload.
- `StringBuilder`, `nwc.txt` enumerations, and version constants are host-side
  Lua tables/objects matching documented NWC names; `VERSION*` report the
  compatibility target (2.75a) rather than Macchiato's version. `VERSIONDATE`
  must satisfy the installed corpus's `>= '20161207'` check.

## Drawing and clipping foundation

This is a general Macchiato rendering fix, not a plugin-only workaround. The
current editor culling and print system clip use staff/staff-band bounds, which
clips normal elements that legitimately extend outside the staff zone.

- Audit and fix vertical clipping in `ScoreEditor.paintComponent`,
  `StaffEditor.drawContent`, `PageRenderer.paintPage`/`paintSystem`, and PDF
  export:
  - replace staff-band-only staff culling with vertical extent including staff
    elements' drawn bounds/overhangs;
  - replace the print system clip
    (`system.y() - zoom*0.25 .. +system.height() + zoom*0.5`) with page/content
    bounds or a full page clip, and add an explicit page-level drawing pass so
    page text and out-of-system annotations are not clipped;
  - expose/extend vertical draw bounds (ledger lines, tall beams, articulations,
    text, lyrics, hairpins, slurs, custom objects) for culling, dirty-rect
    repaint, and print pagination/clipping;
  - preserve horizontal dirty-rect/culling performance and solver iteration
    guards.
- Extend the print context with page box (margins/mirror), page counter, and
  system counter so `nwcdraw.getPageRect`/page-printing APIs are backed by real
  page geometry and `PageTxt`/`PageTxtMaestro` can draw at page coordinates.
- For print, provide a page-level render context separate from staff-local
  transforms but sharing the same font/color/pen adapter; allow page-level
  drawing without staff-band clipping.
- Map `(x,y)` to the existing coordinate conventions for `nwcdraw`: X in
  notehead-width units, Y in staff positions, using `MusicFont`,
  `EditorUtils.getPosition/getWidth`, current zoom, staff anchor, and the
  current `Graphics2D`; implement `getMicrons` from the current staff/zoom scale.
- `nwc.toolbox`: implement `genSigName(type)` and `drawStaffSigLabel(label)` as
  first-class host helpers, including width reservation and printed-system label
  drawing; verify exact label text and colors against the Wine/NWC install.

## Host adapters

- **Fonts/text:** resolve font classes through `ScoreFonts`/`FontStyle` (bundled
  fonts first); arbitrary typefaces use AWT fonts with `nwc.hasTypeface` fallback
  semantics. Support both documented and observed font/style forms (full style
  words, negative sizes, optional extra font-class argument). `draw` honors
  visibility and colors; print/viewer contexts omit edit-only behavior. If a
  plugin has no `width` callback, evaluate its `draw` callback in predraw
  (`isDrawing() == false`) context to obtain the width.
- **Navigation (`nwc.ntnidx`, `nwc.drawpos`)**: implement over the live model
  and built `StaffEditor` view. `ntnidx` resolves object type/properties via the
  shared nwctxt field codec so `objProp` and `propTable` match imported text.
  `drawpos` queries positioned items after layout and must return nil/absent
  where NWC's context has no geometry (especially during `width`). Support
  cross-reference `find` between `ntnidx`/`drawpos`, `span` queries, and the
  per-event reference-reset rule.
- **Playback (`nwcplay`)**: add a `UserObject` path in `StaffPlaybackTimeline`
  assumptions and `ScorePlayerVisitor`; supply the entry context (clef, key,
  bar accidentals, time signature/bar length, channel/device, staff
  properties), and translate `nwcplay.note`/`midi` into `MidiMessages` with
  timestamp offset bounded by `MAXSPPOFFSET`, current device/channel, and
  velocity defaults. Plugin-emitted messages obey the same sequencing and UI
  highlight timestamp rules as built-in events. Use a PPQ/clock conversion
  that matches `nwcplay.PPQ`/`calcDurLength` calculations in the corpus.
- **UI (`nwcui` and dialogs)**: Swing dialogs only on the EDT; `prompt`
  variants map to text/multiline/spinner/combo/multiselect/coordinate controls;
  cancellation returns `nil` and aborts the event. Support observed call forms
  such as `nwcui.prompt(msg, '|a|b')` and `nwcui.prompt(msg, '|a|b', default)`.
  Plugin properties dialog is generated from `spec` plus
  Class/Placement/Visibility/Color; `Insert Object…` lists discovered scripts
  that are enabled (and marks compatibility status); editing goes through
  `EditElement`/undo and `rebuild`; `audit` runs on import/load and optional
  Refresh Score; `spin` can be wired to the existing increment/decrement
  selection keys; `onChar` and `menu` hooks add right-click context commands on
  a selected user object.
- **User tool execution**: build nwctxt from the selection (or whole score when
  no selection, mirroring NWC clip mode with context markers) and run the
  selected script/tool. Support both standalone Lua user tools and embedded
  plugin tools: for a plugin `<type>.nwcuser.lua` with an `nwcut` action table,
  execute the file with the embedded-tool entry (`nwcut` global + `arg[1]`/`arg[2]`).
  Expose mutable line-level objects (`nwcFile`/`nwcStaff`/`nwcItem` with root
  fields under `Opts`, nested `Opts`/`Dur`/`Pos` structures, `Items` list
  mutation, `Provide`/`Get`/`GetNum`/`Set`, `forSelection` replacement/delete
  semantics, `getSelection`/`setSelection`, `AllNotePositions`) and
  `nwcPlayContext` over level-2 items; `score:save()` serializes the mutated
  model/line DOM. Parse replacement output back through the nwctxt parser,
  perform the unknown-field diff/disable check, and apply as one undoable score
  edit, restoring selection when possible. Accept both `Clip`/`File` and legacy
  `ClipText`/`FileText` action modes. Report/error output goes to a
  result/warning dialog. **Include the external console-tool adapter**:
  stdin/stdout/stderr, exit codes `0`/`1`/`99`, `<PROMPT:...>` directives,
  cancellation/error handling, and the same unknown-field safety policy.

## Package placement

Add `net.cadrian.macchiatogui.script` with subpackages for engine/session,
plugin catalog/Manage Objects support, object-plugin host interfaces/adapters,
and user-tool objects; keep `nwc.model` free of Lua/Java2D dependencies.
`gui.editor.element` gains `UserObjectElement`; `gui.editor`, `gui.print`,
`midi.player`, `gui.dialog`, and `gui.main` implement/use the host interfaces.
`nwc.parser` gains the lossless text DOM and nwctxt writer; `nwc.mgz` gains the
user object codec. Update `knowledge/architecture/package-map.md` with the
dependency direction.

# Implementation phases

Each phase is independently verifiable and carries the commit message shown.

## Phase 0: Decisions and honest status — DONE (2026-12-31)

**Commit message:** `Correct Lua scripting gap analysis for NWC parity plan`

- Correct `knowledge/context/gap-analysis.md`: Lua scripting and Object Plugin
  API are planned deliverables, not out of scope or questionable value; `User`
  remains partially/planned until implemented. Update `nwc/objects.md`,
  `nwc/file-formats.md`, and `context/vision.md` ("Maybe Later" -> planned).
- Decisions are resolved (see "Resolved decisions"); no open design questions.
- No code changes yet.

## Phase 1: Lossless nwctxt layer, User model, persistence — DONE (2026-12-31)

**Commit message:** `Add lossless nwctxt text layer and User object model`

- Upgrade `NwcTextElement`/parser to preserve ordered properties and raw
  values; accept string/reader input; preserve quoted-string decoding and nested
  `Opts`/`Dur`/`Pos` structure for the user-tool DOM.
- Add line-level nwctxt DOM + writer for arbitrary clips/files (including
  unknown/unsupported lines), with quote/escape encoding/decoding and selection
  clip extraction. The DOM must expose mutable root `Opts`, nested property
  tables, `nwcStaff.Items` list, and `nwcFile` selection/state.
- Add `UserObject`, `UserObjectClass`, visitor hook `visitUserObject`; implement
  `parseUser` (including `Class`, direct custom properties, `Opts` if present,
  common visibility/color/wide/position).
- Add `.mgz` user-object codec with `FORMAT_VERSION = 1` (no version bump), and
  parser/model/mgz fixtures (including `xyAnalyzer.demo.nwctxt` and
  unknown-property round-trip).
- Add `UserObjectElement` placeholder/stub only where needed to compile
  visitors; no Lua execution yet.

**Verification:** parser/model/mgz/nwctxt round-trip tests; existing tests
unchanged; no User elements disappear on import; mutable line-DOM serialization
matches the installed-script patterns.

## Phase 2: Lua runtime, plugin catalog, Manage Objects — DONE (2026-12-31)

**Commit message:** `Embed sandboxed Lua 5.2 runtime and Manage Objects catalog`

- Add LuaJ dependency and `LuaRuntime`/`LuaSession` facade with 5.2 environment,
  sandbox loader, chunk cache (BOM/CRLF safe), script-folder resolution, error
  handling, execution guard, and configurable per-callback timeout
  (`PluginTimeoutMs`, default 1000 ms; modular `nwcui` wait excluded).
- Implement host-side `StringBuilder`, `nwc.txt` tables, `bit32` availability,
  compatibility version constants, and load-time/init context for the installed
  plugin corpus.
- Implement plugin discovery across native Windows NWC paths and Wine prefixes
  (plus manual folders), plugin catalog persistence, API-usage compatibility
  audit, and `Tools > Manage Objects…` with the `Enabled` and
  `NWC 2.75a compatible` checkboxes and refresh/reload behavior.
- Define script-facing host interfaces (drawing, navigation, toolbox, playback,
  UI, clip IO) independent of Swing where possible.
- Unit-test script loading (including load-time API access), sandbox, timeout
  abort, plugin manager persistence/behavior, Windows/Wine path detection using
  temp fixtures, and concurrency rule (single-threaded session access).

**Verification:** Lua engine tests run without a GUI; unsafe globals are absent;
an infinite-loop script aborts within the configured timeout; a bad script
cannot throw through layout/paint; real corpus scripts compile and reach the
returned table in init context; Manage Objects persists both checkboxes.

## Phase 3: Out-of-staff clipping and page drawing foundation — DONE (2026-12-31)

**Commit message:** `Draw elements and pages beyond staff bands without clipping`

- Fix vertical culling/painting in `ScoreEditor.paintComponent` and
  `StaffEditor.drawContent` so elements extending outside the staff band are
  painted and included in dirty-rect updates.
- Fix `PageRenderer`/print/PDF system clipping and add page-level render context
  (page box/margins, page/system counters, fonts/colors/pens) so items outside
  a system band and page text are not clipped.
- Add/extend vertical draw-extent reporting for existing elements (ledger
  lines, beams, articulations, slurs, lyrics, text, hairpins) and future
  `UserObjectElement`; keep horizontal dirty-rect culling/performance intact.
- Add regression tests/snapshots for extreme high/low notes, beams,
  articulations, lyrics, text, print/PDF, and page-level drawing.

**Verification:** elements outside declared staff/staff-band bounds render in
editor, viewer, print preview, and PDF; existing dirty-rect/layout perf tests
remain valid; no solver iteration cap changes.

## Phase 4: Object plugin core end-to-end — DONE (2026-12-31)

**Commit message:** `Render, edit, and play custom NWC User object plugins`

- Implement plugin descriptor loading (`<type>.nwcuser.lua`, ignore `.dl`/
  `.bak`), load-time init context, returned event table loading, `spec`
  filtering/defaulting/range clamping, width fallback through `draw` when
  `width` is absent, and plugin instance/session dispatch with per-event
  reference re-binding, honoring catalog `Enabled` and compatibility flags.
- Implement core `nwc.ntnidx`/`nwc.drawpos` (self + `next/prior/first/last`,
  `find` basics, object/type/property/note queries, geometry `xyAnchor`,
  `xyRight`, `xyTimeslot`, `xyNoteHead`, `xyStemTip`, `xyStemAnchor`,
  `xyAlignAnchor`, `xyLyric`, `lyricSyllable`, `staffPos`, `sppOffset`,
  `indexOffset`, comparisons, cross-finds) and `nwc.toolbox`
  (`genSigName`/`drawStaffSigLabel`).
- Implement core `nwcdraw`: font classes/sizes/styles (documented and observed
  variants), `calcTextSize`, `getMicrons`, `getAspectRatio`, align/move/text
  with rotation, lines/`lineBy`/curves/bezier/rect/roundRect/ellipse/path fill/
  stroke, pen style/thickness, whiteout/opaque, `hintline`, `xyPos`, `getTarget`,
  `isDrawing`, `isAutoInsert`, `isHidden`, `width`, page/staff/song getters, and
  basic `intersectBeam`.
- Implement core `nwcplay` (`PPQ`, `MAXSPPOFFSET`, `user`, `note`, `midi`,
  channel/clef/key/time/velocity/note-number helpers) and MIDI sequencing from
  `ScorePlayerVisitor`.
- Add `UserObjectElement` with cached width (per render target; never invoking
  Lua during solver iterations), rendering in editor/viewer/print, visibility/
  color/anchor behavior, StaffSig label/auto-insert behavior, timeout fallback,
  and disabled/missing-plugin placeholder.
- Implement `NoteEditorBuider`/`PrintViewBuilder`/`ScorePlayerVisitor` hooks;
  invoke `create` on insert, `audit` on import/load and refresh, `width`/`draw`
  for display, `play` for MIDI.
- Wire `Insert Object…` (`J`/`O`) and Properties dialog (`Alt+Enter`/`Ctrl+E`)
  from `spec` + placement/visibility/color; call plugin `create` on insertion;
  add `spin` hooks to the existing selection increment/decrement path.
- Acceptance smoke corpus: `Simple`/`HelloWorld` fixtures, plus
  `BarCounter.nw`, `BarLabel.ms`, `Breve.hmm`, `Acciaccatura.ms`, `CueHeads.ms`,
  and `Glissando.ms` (as coverage expands through the phase). Verify print/PDF
  rendering, viewer mode, undo of property edits, timeout isolation, and MIDI
  emission.

**Verification:** a representative subset of the installed corpus loads, renders
in edit/viewer/print, plays, and edits; disabling in Manage Objects preserves
existing objects but stops execution; missing plugin leaves the element intact.

## Phase 5: Complete Object Plugin API — DONE (2026-12-31)

**Commit message:** `Complete NWC object plugin geometry and editor hooks`

- Complete `nwc.ntnidx`: all `find` filters (including `span`, `user`,
  `objType`, `noteAt`, `duration`, `note`, `noteOrRest`, `noteRestBar`, `bar`,
  `clef`, `key`, `timesig`, `dynamic`), `propTable`/`objProp`, all
  note/articulation/tie/slur/beam/triplet/lyric/grace/stem queries, pitch
  helpers, and cross-reference `find` (`a:find(b)`).
- Complete `nwc.drawpos` geometry and counters, `drawpos:find('span', ...)`,
  `nwcdraw.intersectBeam`, bar segments, curves/Béziers/paths, pen styles
  (including `wavy` drawing in scripts), whiteout/opaque, page/system targets
  and counters, `getPageRect`/`getPageMargin`/`getPageSetup`/`getSystemCounter`,
  `isAutoInsert`/`isHidden`, and page-level print drawing (PageTxt/PageTxtMaestro).
- Implement `nwcui` dialogs and `menu`/`menuInit`/`menuClick`, `onChar`, and
  `transpose` hooks (the transpose hook is callable directly even while
  `Tools > Transpose Staff` remains a separate feature).
- Implement full `StaffSig` auto-insert on printed systems and `Span` class
  ordering/span query, including span-front/span-end detection across bars and
  systems as used by Glissando, LineSpan, Slur, Trill, and Ottavamatic.
- Verify `nwc.toolbox` behavior against the Wine/NWC install and resolve
  observed overloads (`setFontClass(name, extra)`, style words, negative font
  sizes).
- Test geometry/print behavior, context restrictions, error isolation, and the
  compatibility checkbox audit; load and execute the entire installed corpus in
  smoke/harness tests; verify `xyAnalyzer.demo.nwcuser.lua` and legacy
  `MacchiatoFormula` syntax diagnostics/fixtures.

**Verification:** documented API surface covered by focused tests; all 33
installed plugin scripts compile and load without host errors; representative
render/play/UI/print geometry behavior matches expected script output;
unsupported calls return documented nil/false or a logged warning without
crashing.

## Phase 6: Lua user tools (`nwcut`) and external console tools — DONE (2026-12-31)

**Commit message:** `Add NWC-compatible Lua and console user tool runtime`

- Implement `nwcut` environment: `loadFile`, `setlevel`/`items`/`getitem`,
  `writeline`/`write`/`warn`, `status`/return codes, `encodeText`/`decodeText`,
  prompt/message/askbox helpers, property access, classification helpers, and
  embedded-plugin user-tool entry (`nwcut` global + `arg[1]`/`arg[2]`).
- Implement `nwcFile`, `nwcStaff`, `nwcItem`, `nwcNotePos`/`List`,
  `nwcOptGroup`/`List`, `nwcPlayContext` (level 2), and `StringBuilder`.
  Preserve NWC's mutable structure: root properties under `Opts`, nested `Opts`/
  `Dur`/`Pos` tables, `Provide`/`Get`/`GetNum`/`Set`, `__tostring` raw
  serialization, `IsFake`, `GetUserType`, `AllNotePositions`, mutable
  `staff.Items`, `StaffProperties.Opts`, and `score:save()` serialization.
- Add Tools > User Tool UI: discover embedded actions in installed plugin
  scripts and standalone/user tools, manage entries, choose script/action, run
  against selection or whole score, show warnings/report, apply replacement clip
  as one undoable rebuild-scale edit.
- Implement selection semantics (`forSelection` with replacement items/list/
  `'delete'` and fake context items, `getSelection`/`setSelection`, 1-based
  indices), whole-file mode, and both `Clip`/`File` and legacy `ClipText`/
  `FileText` return modes.
- Implement the **external console-tool adapter**: stdin clip/file text,
  stdout replacement/report, stderr warnings, exit codes `0`/`1`/`99`,
  `<PROMPT:label=*|#|#range|list>` parsing, and the same unknown-field safety
  policy.
- Implement the unknown-field diff check: if a tool changes/adds an unknown
  field/tag, abort applying its output, warn with plugin/line/field details,
  and persist `Enabled=false` for the plugin/tool in Manage Objects; unchanged
  unknown fields survive.
- Test with the real embedded actions in the installed corpus: ChordPlay
  (`Convert Text Chords`), TabStaff (`Create Tablature` via `nwcPlayContext`),
  Arpeggio (`Toggle`), Tremolo/TremoloSingle (`Apply`), Slur (`Add slur`),
  LineSpan (`Add a line span`), Ottavamatic (`Apply`), Trill (`Toggle`), and
  Envelope (`Shift`), plus the documented `filterProc` example on
  `xyAnalyzer.demo.nwctxt`, prompts (mocked), invalid output rejection, and
  console-tool protocol fixtures.

**Verification:** embedded, standalone, and console Lua tools edit a selection
and apply the result with undo; `nwctxt` output preserves unknown fields/lines;
TabStaff-style item list mutation and ChordPlay-style property replacement work;
unknown-field edits are rejected and disable the plugin with a warning.

## Phase 7: Documentation, hardening, and follow-ups — DONE (2026-12-31)

**Commit message:** `Document and verify Lua scripting NWC parity`

- Update `context/gap-analysis.md` (User element, Lua user tool, Object Plugin
  API), `nwc/objects.md`, `nwc/file-formats.md`, architecture package map,
  parsing/rendering/playback pipelines, and `reference/known-issues.md`.
- Add an end-to-end sample plugin and user-tool fixture; document plugin/user
  tool folders (Windows and Wine discovery), Manage Objects checkboxes, timeout
  option, sandbox/trust model, supported API matrix, and differences.
- Benchmark layout/paint with many User objects; verify width caching, timeout
  isolation, and script error containment.
- Document a possible optional Macchiato DSL bridge (e.g. a Macchiato-specific
  plugin host function or built-in user tool) as follow-up, not part of NWC
  API parity.
- Append the dated knowledge log entry and export docs with
  `Macchiato-gui/bin/export_doc.sh`.

**Completed:** Updated `context/gap-analysis.md`, `nwc/objects.md`,
`nwc/file-formats.md`, `nwc/scripting.md` (new API/discovery/safety/differences
reference), `architecture/package-map.md`, `architecture/parsing-pipeline.md`,
`architecture/rendering-pipeline.md`, `architecture/playback-pipeline.md`,
`architecture/printing-and-page-layout.md`, `reference/known-issues.md`, and
`context/vision.md`. Added sample plugin/user-tool/score fixtures under
`src/test/resources/nwc/scripting/` with `TestSampleScriptingEndToEnd` and
`TestPluginHardening` (84-user-object layout/paint benchmark, width caching,
timeout isolation, error containment). Hardened plugin event invocation to run
under the Lua timeout guard and cached render-timeout state on
`UserObjectElement` until rebuild. Full suite: 716 tests, 0 failures/errors.

# Risks

- **Lua 5.2 fidelity:** LuaJ is a JVM reimplementation; string formatting,
  `bit32`, metamethod edge cases, and `StringBuilder`/metatable behavior must be
  conformance-tested against NWC samples. Replacing the engine later must stay
  behind `LuaRuntime`.
- **Two-thread layout/paint:** layout runs on a worker and paint on the EDT.
  Evaluating Lua inside `getPreferredWidth` would introduce races and could
  stall the solver. Width computation must be cached outside the solver and
  script sessions must be single-thread-owned.
- **Line-level model loss:** user tools expect to mutate arbitrary `nwctxt`
  fields, including objects Macchiato does not model yet. A model-only bridge
  would silently drop data; the raw line DOM must be the source of truth for
  clip editing, with model conversion only where needed. Detect and reject
  unknown-field mutations, disabling the offending plugin with a warning.
- **Geometry and typography:** NWC's notehead-width/staff-position coordinate
  system, font metrics, GDI behaviors, `getMicrons` thickness units, and
  auto-inserted StaffSig/Span drawing will not match pixel-for-pixel at first.
  Implement documented semantics, validate against fixtures, and tolerate small
  layout differences.
- **Stateful plugins and context:** scripts keep references and module-level
  state across events (`new()` at load time), rely on per-event binding of
  references to the current object, and may call blocking UI (`nwcui`) or
  mutate the user-tool document directly. Define per-document/per-target
  session lifetime, enforce EDT for UI, enforce configurable timeouts, and
  document behavior where NWC permits concurrent calls.
- **Undocumented API surface:** `nwc.toolbox.*` appears in 12/33 installed
  scripts but is absent from the fetched public API docs, and real scripts use
  extra arguments/full style names. Pin exact behavior against the Wine/NWC
  installation before freezing fixtures.
- **Print page-drawing and clipping model:** fixing out-of-staff clipping is a
  prerequisite for page text and custom objects. The current print pipeline is
  staff/system-centric and clips to staff bands; it needs a general draw-extent
  and page render-context fix, not a plugin-specific workaround.
- **Mutable line DOM:** real user tools mutate nested property tables and splice
  `staff.Items` directly; a read-only or model-only mapping would break them.
- **Plugin manager and compatibility flags:** auto-computing
  `NWC 2.75a compatible` must include confirmed legacy aliases (`ClipText`,
  `nwc.toolbox`) or valid 2.75a plugins will be misclassified; keep the checkbox
  user-overridable and audit changes persisted.
- **Dependency/offline build:** Macchiato-gui already uses system-scope JARs for
  PDFBox. LuaJ must be fetchable/vendored consistently with the build; verify
  before Phase 2.
- **Scope creep:** supporting NWC binary `.nwc`, arbitrary Windows typefaces,
  and an immediate Macchiato DSL bridge would delay parity. Keep those out of
  the core phases.

# Resolved decisions

1. **Engine:** LuaJ `org.luaj:luaj-jse:3.0.1` (Lua 5.2-compatible, MIT),
   wrapped behind an internal runtime facade.
2. **Format version:** keep `.mgz` `formatVersion = 1`; add `userObject` without
   a format bump (Macchiato is still in development, not public).
3. **Plugin location:** auto-detect NWC on native Windows and Wine prefixes
   (support both when present); keep manual folder override/additions.
4. **Priority:** Phases 1-2 first (text model, runtime/manage objects), then
   clipping foundation and User objects, then full API and user tools.
5. **User tools:** include embedded Lua `nwcut`, standalone Lua tools, and the
   external console-tool protocol (stdin/stdout/stderr, exit codes 0/1/99,
   `<PROMPT:...>`); unknown-field edits disable the plugin with a warning.
6. **Sandbox policy:** no JVM/FS/process access by default; user-installed Lua
   scripts are trusted local code for score operations only. Configurable
   timeout (default 1000 ms) guards User object callbacks.
