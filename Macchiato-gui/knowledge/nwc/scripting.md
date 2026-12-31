---
type: NWC Reference
title: "NoteWorthy Composer — Lua Scripting, Object Plugins, and User Tools"
description: "NWC 2.75a Lua scripting surfaces supported by Macchiato-gui: object plugins, nwcut user tools, external console tools, discovery, safety, and differences."
---

# Scope

This page describes the NWC 2.75a scripting compatibility layer implemented in
Macchiato-gui. It covers the Object Plugin API (`*.nwcuser.lua`), the embedded
and standalone `nwcut` User Tool API, and the external console tool protocol.
The implementation lives in `script/`, with host adapters in
`script.host`, `script.plugin`, `script.tool`, `gui.editor.element.UserObjectElement`,
`gui.print`, and `midi.player`.

# Runtime and sandbox

- Engine: LuaJ `3.0.1` behind `LuaRuntime` and `LuaSession`; Lua 5.2-compatible
  language and libraries (`string`, `table`, `math`, `bit32`, `StringBuilder`).
- Script files are read as UTF-8; a leading BOM is stripped and CRLF is
  accepted. Compiled chunks are cached per path/mtime/size.
- Sessions are single-thread-owned. Object-plugin width is computed once when
  the view element is attached (target `edit`, `view`, or `print`) and cached;
  layout solving never enters Lua. Drawing runs on the EDT and playback calls
  run on the MIDI sequence-building thread using the same serialized runtime.
- Sandbox: `io`, `os`, `debug`, `package`, `require`, `dofile`, `loadfile`,
  `load`, `loadstring`, and `collectgarbage` are unavailable. `print` and
  `nwc.debug` route to SLF4J logging. Scripts are trusted local score code, not
  a security boundary against malicious native code.
- Timeout: every Lua event invocation has a monotonic instruction-hook deadline
  from `ApplicationOptions.PluginTimeoutMs` (default `1000` ms, Options > Editor
  > User Object Timeout). Modal `nwcui` waits suspend the deadline. A timed-out
  object-plugin event is logged and contained; a render timeout is cached on
  that `UserObjectElement` until the next rebuild/edit so repeats do not stall
  the UI. User-tool and console-tool execution also have bounded timeouts.
- Script errors are contained per plugin/event: load and event failures are
  logged once per occurrence and fall back to a disabled/placeholder rendering
  or no width/playback contribution, never an exception through layout/paint.

# Plugin discovery and Manage Objects

## Folders

`PluginFolderLocator` resolves plugin folders in this order, deduplicating:

1. Manual folders from Options > Folders > Plugins Folder (`PluginFolders`).
   The UI currently edits one folder; the option stores a list.
2. Native Windows locations (when `os.name` contains Windows or `PUBLIC` exists):
   - `%PUBLIC%` and `%USERPROFILE%` +
     `Application Data/Noteworthy Software/nwc2/UserPlugins`
   - `%APPDATA%`, `%PROGRAMDATA%`, `%ALLUSERSPROFILE%` +
     `Noteworthy Software/nwc2/UserPlugins`
   - `%PROGRAMFILES%` / `%PROGRAMFILES(X86)%` +
     `NoteWorthy Composer/UserPlugins`
3. Wine locations:
   - `WINEPREFIX` (`File.pathSeparator`-separated list) or `~/.wine`
   - `~/.local/share/wineprefixes/*`
   - For each prefix: `drive_c/users/Public/Application Data/Noteworthy Software/nwc2/UserPlugins`,
     every existing `drive_c/users/*/Noteworthy Software/nwc2/UserPlugins`, and
     `drive_c/Program Files/NoteWorthy Composer/UserPlugins`.

Only regular files ending in `.nwcuser.lua` are plugins; `.dl`, `.bak`, and
other extensions are ignored. The object type is the filename with
`.nwcuser.lua` stripped (for example `ChordPlay.nw.nwcuser.lua` becomes
`ChordPlay.nw`). Object types present in a score but missing from discovery
are listed as `Missing script` and cannot execute.

## Tools > Manage Objects

`ManageObjectsDialog` lists discovered plugins plus missing types referenced by
the current score. Columns: Object Type, Script, Version (from a `-- Version`
comment), Status, Enabled, NWC 2.75a compatible.

- **Enabled** allows loading/executing the plugin (rendering, playback, editor
  hooks, and embedded user-tool actions). Disabled or missing plugins preserve
  `|User|` objects verbatim and show the editor placeholder; disabled embedded
  user-tool actions are omitted from Tools > User Tool.
- **NWC 2.75a compatible** enables the strict compatibility profile. Its
  initial value comes from `PluginApiAudit`, a source scan that rejects unknown
  `nwc`/`nwcdraw`/`nwcui`/`nwcplay`/`nwcut`/tool-class API members and sandboxed
  globals. The user can override it; unchecked plugins are not given NWC symbol
  translation and are marked by the status column.

Both flags persist in `ApplicationOptions` as
`PluginFlag.<ObjectType>.Enabled` and
`PluginFlag.<ObjectType>.Nwc275Compatible`. Refresh rescans folders; closing
the dialog saves options. Open editors must be rebuilt/reopened to reflect
changed flags (Manage Objects itself does not rebuild live editors).

# Object Plugin API

Scripts return an event table; the object type is passed as `...` and also
available as the predefined globals `userObjTypeName` and `userObjSigName`
(filename suffix stripped). Supported hooks:

| Hook | Context | Behavior |
|---|---|---|
| `spec` | load | property schema: `text`, `enum`, `bool`, `int`, `float` with `default`, `min`, `max`, `step`, `list`, `label`; values are defaulted, coerced, clamped, and enum fallbacks applied when building `t`. |
| `create` | edit | new object defaults/prompts; changes are synced back and undoable. |
| `audit` | edit/load | import/load and refresh migration; runs on each `UserObject` before editor build. |
| `spin` | edit | `+/-` changes selected object; synced back/undoable. |
| `width` | predraw | returns reserved width in notehead units; if absent, `draw` is called in predraw (`nwcdraw.isDrawing() == false`) as fallback. |
| `draw` | edit/view/print | renders with `nwcdraw`; targets `edit`, `view`, `print`, `selector`. |
| `play` | playback | emits MIDI via `nwcplay.note` / `nwcplay.midi`; routed through device/channel and `MAXSPPOFFSET`. |
| `span` | fetch | returns `(size, SpanTypes)`; `UserObjectElement` computes end tick once without Lua in layout. |
| `menu` / `menuInit` / `menuClick` | edit | right-click context commands/choices. |
| `onChar` | edit | selected-object key handling. |
| `transpose` | edit | staff transpose hook. |

`spec` filtering also supports Macchiato's single Preserve Width concept: a
boolean spec field named `Width`/`PreserveWidth` or labelled `Preserve Width`
is synchronized with built-in `Wide`; the Placement tab checkbox is the single
UI control and opening the dialog reflects actual reserved width.

Host packages:

- `nwc`: version constants (`VERSION`, `VERSIONDATE` = `20161207`,
  `VERSIONTEXT` = `2.75a`, `VERSIONKEY`), `txt` token enums, `ntnidx`,
  `drawpos`, `toolbox`, `hasTypeface`, `isset`, `rawget`, `getRunContext`,
  debug/memory helpers.
- `nwc.ntnidx` / `nwc.drawpos` / `nwcdraw.user` / `nwcplay.user`: object and
  geometry references with per-event re-binding, navigation/find filters,
  property tables, note/lyric/span/bar queries, `xy*` geometry, and reference
  comparisons/cross-assignment.
- `nwcdraw`: coordinate system `(0,0)` at the object anchor, X in notehead
  widths, Y in staff positions; font class/typeface/size/style, `calcTextSize`,
  align/move/text/strokeText, lines/lineBy/curves/bezier/rect/roundRect/
  ellipse/paths, pen style/thickness, whiteout/opaque, `barSegment`, `hintline`,
  `intersectBeam`, `xyPos`, page/staff/song getters, `getPageRect`,
  `getPageMargin`, `getPageSetup`, page/system counters, `getTarget`,
  `isDrawing`, `isAutoInsert`, `isHidden`, `width`. Text metrics use tight
  visual bounds for symbol fonts.
- `nwcui`: `askbox`, `msgbox`, `prompt`, `fontdlg`; modal and EDT-only in
  create/menuClick paths; timeout suspended while waiting.
- `nwcplay`: `PPQ` (`480`), `MAXSPPOFFSET`, channel/clef/transposition/time
  signature/bar length/velocity/performance style getters, note number and
  duration helpers, `note`, `midi` with NWC command names or MIDI bytes.
- `nwc.toolbox`: `genSigName` (suffix stripped) and `drawStaffSigLabel`
  (vertical rounded capsule label; width reservation in predraw; edit-only
  rendering).

Class behavior: `Standard` is expression-like (edit placeholder/anchor and
optional width); `StaffSig` auto-inserts at later printed system starts with
`nwc.drawpos:isAutoInsert()` and can render system-start labels; `Span` objects
are ordered/auto-inserted across later systems using `span`. Edit-mode plugin
objects show a tear-drop anchor, and width-preserving plugins show a dashed
anchor line; viewer/print omit both.

## Drawing, clipping, and symbols

- `UserObjectElement` participates in the general vertical draw-extent and
  full-page print clipping foundation: objects can draw outside staff bands and
  page-level `PageTxt`/`PageTxtMaestro` drawing uses `PageRenderContext`
  (page box, page/system counters) without system-band clipping.
- NWC symbol fonts are not redistributed or loaded. For plugins marked
  `NWC 2.75a compatible`, glyphs in `StaffSymbols`/`StaffCueSymbols` (ASCII and
  PUA `U+F0xx`) are mapped by `NwcSymbolMap` to bundled Bravura SMuFL
  equivalents (pedals, dynamics, noteheads, rests, flags, clefs, accidentals,
  articulations, ornaments). `NWC2STDA` requests alias to bundled Bravura.
  Incompatible plugins are left untranslated.
- Tear-drop anchors and dashed width lines are editor-only; standard zero-width
  plugins reserve an anchor slot in edit mode.

# User tools (`nwcut`)

## Discovery and invocation

`UserToolRuntime` discovers:

- Embedded actions: `nwcut = { ['Action'] = 'Clip'|'File'|'ClipText'|'FileText' }`
  tables returned by enabled `*.nwcuser.lua` plugins. They are executed with a
  global `nwcut` and `arg[1]=objectType`, `arg[2]=action`, matching the
  installed corpus's `if nwcut then ... return end` entry.
- Standalone Lua tools: `*.nwcut.lua` (and extensionless `*.nwcut`); mode
  defaults to `Clip`, or `File` when the source contains a `-- mode: file` /
  `--mode:file` / `@mode file` marker.
- External console tools: `*.nwcut.sh`, `*.nwcut.bat`, `*.nwcut.cmd`,
  `*.nwcut.exe`.

Tools run against the selected staff range as an nwctxt clip, or the whole
document in `File` mode. The lossless line DOM (`NwctxtDocument`) is the source
of truth so unsupported/unknown tags and fields survive unchanged. Output is
applied as one undoable `EditUserTool` edit; `Tools > User Tool…` provides the
chooser, report/warning display, and prompts.

## Supported API

- `nwcut`: `loadFile`, `setlevel`, `items`, `getitem`, `writeline`, `write`,
  `warn`, `status` (`rc_Success` 0, `rc_Error` 1, `rc_Report` 99),
  `encodeText`/`decodeText`, `prompt`/`msgbox`/`askbox`, `clock`,
  `nwcversion`, `objtyp`, `typeOf`, classification helpers
  (`ClassifyLine`/`ClassifyObjType`/`ClassifyOptTag`), accidental/clef helpers,
  `getprop`, `CaptureOptData`, `const`.
- `nwcFile`: song/editor/page/font/staff collections, `getSelection` /
  `setSelection`, `forSelection(filterproc)` with replacement items, lists, or
  `'delete'`, `load`, `save`.
- `nwcStaff`: `AddStaff`, `StaffProperties`, `StaffInstrument`, `Lyrics`,
  `Lyric*`, mutable `Items`, `add`, `save`.
- `nwcItem`: mutable root fields under `Opts` (`Opts.Pos`, `Opts.Class`,
  nested `Opts.Opts`, `Opts.Dur`, etc.), `Get`/`GetNum`/`Set`/`Provide`,
  `Is`/`IsFake`/`IsNoteRestChord`, duration/note queries, `GetUserType`,
  `AllNotePositions`, `WriteUsing`, `__tostring`, constructor from clip text.
- `nwcNotePos`/`nwcNotePosList`, `nwcOptGroup`/`nwcOptList`, `nwcPlayContext`
  (level-2 items, clef/key/tie/transposition/bar/MIDI pitch calculation), and
  `StringBuilder` (`add`/`prepend`/`reset`, `Writer`).

## Beyond Lua: external console protocol

`ConsoleToolAdapter` runs a child process with nwctxt on stdin, reads
replacement text from stdout, warnings from stderr, exit code `0` = success,
`1` = error, `99` = report-only; `stderr` lines are warnings. A stdout line
`<PROMPT:label=datatype>` asks the user via the prompt handler (nil/cancel
destroys the process and returns CANCELLED). Batch tools receive EOF if no
prompt is requested; the adapter has a 30-second process timeout.

## Unknown-field safety

Before applying any successful tool output, `UnknownFieldGuard` parses input
and output line DOMs and compares tags, fields, nested `Opts` keys, and values.
If a tool changes/adds an unknown tag/field/property, the whole output is
rejected with a warning naming the plugin/tool and field, and the offending
plugin/tool is persistently marked `Enabled=false`
(`PluginFlag.<key>.Enabled=false`), requiring explicit re-enable in Manage
Objects. Unchanged unknown data is allowed to round-trip. Invalid nwctxt output
is also rejected without applying edits.

# End-to-end fixtures and verification

Test fixtures live under `Macchiato-gui/src/test/resources/nwc/scripting/`:

- `SampleBadge.nwcuser.lua` — simple NWC-compatible width/draw/spin plugin.
- `SampleColorize.nwcut.lua` — standalone `nwcut` tool preserving unknown fields.
- `sample-scripting.nwctxt` — score with a `|User|SampleBadge|` object and a
  `FutureField` on a note.

`TestSampleScriptingEndToEnd` builds/renders/spins the sample plugin, runs the
tool directly and through `ScoreEditor.runUserTool` with undo, and verifies
unknown-field preservation. `TestPluginHardening` benchmarks 84 user objects on
two staves (width caching, repeated layout, headless paint) and verifies
timeout isolation/caching and script-error containment. `TestInstalledPluginCorpus`
and `TestInstalledPluginFullRender` skip automatically when the Wine NWC
`UserPlugins` folder is absent.

Observed smoke benchmark on this machine (not a performance SLA): 84 User
objects across 2 staves, build+layout ~180 ms, headless paint ~22 ms, repeated
layout solves stable.

# Differences from NWC 2.75a

- LuaJ is a JVM Lua 5.2 implementation, not NWC's embedded Lua; string
  formatting, metamethod edge cases, and `StringBuilder`/metatable behavior can
  differ. The engine stays behind `LuaRuntime`/`LuaSession`.
- NWC fonts (`NWC2STDA`/`MusikDings`) are not loaded; symbol translation to
  bundled Bravura is a compatibility subset (`NwcSymbolMap`), and arbitrary
  Windows typefaces depend on AWT font availability. Rendering geometry is
  approximated to NWC conventions, not pixel-identical.
- `.nwc` binary import/export and arbitrary Windows-only fonts are out of
  scope for this layer; nwctxt/mgz are the supported score formats.
- `nwc.toolbox` is an undocumented surface implemented for the installed
  corpus (`genSigName`, `drawStaffSigLabel`); unknown host calls return nil or
  log a contained warning.
- Plugin folder UI edits one manual folder even though the option stores a
  list; auto-discovered Windows/Wine folders are included automatically.
- Disabled/missing plugins preserve data but do not execute; Manage Objects flag
  changes require reopening/rebuilding an editor to invalidate cached plugin
  widths/draws.
- Timeout fallback suppresses plugin width/draw and uses the placeholder/skip
  behavior; modal `nwcui` suspends the deadline while open.

# Optional Macchiato DSL bridge

A Macchiato-to-Lua bridge (for example an explicit host function or built-in
user tool exposing Macchiato's MIDI humanization DSL) is a follow-up idea only.
It is not part of NWC 2.75a API parity and requires its own design/log before
implementation; the NWC compatibility layer must remain independent so existing
NWC plugins and user tools keep working unchanged.
