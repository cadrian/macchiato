---
type: Log
title: "2026-12-31 — Lua parity Phase 6: nwcut user tools and console tools"
description: "Implemented the NWC user-tool runtime: mutable nwcut object model, embedded and standalone Lua tools, external console tool protocol, Tools > User Tool UI with undoable apply, and unknown-field rejection/disable safety."
---

**Status: DONE — 2026-12-31**

Phase 6 of `plans/completed/2026-12-31-lua-scripting-nwc-parity.md`.

- Added `script.tool`: `UserToolBridge` implements the `nwcut` environment
  (`loadFile`, `setlevel`/`items`/`getitem`, `writeline`/`write`/`warn`,
  `status`/const return codes, `encodeText`/`decodeText`, prompts/messages,
  classification/accidental/clef helpers, `getprop`, `CaptureOptData`) and
  mutable `nwcFile`, `nwcStaff`, `nwcItem`, `nwcNotePos`/`List`, `nwcOptGroup`/`List`,
  `nwcPlayContext`, and `StringBuilder.Writer` over the lossless nwctxt line DOM.
- Implemented `forSelection` replacement/list/delete semantics, fake clip
  context items, `getSelection`/`setSelection`, mutable `Items`/metadata,
  `Provide`/`Get`/`GetNum`/`Set`, duration/key/clef/tie playback context, and
  raw `__tostring`/`WriteUsing`/`save()` serialization.
- Added `UserToolRuntime` discovery for embedded plugin `nwcut` actions,
  standalone `*.nwcut.lua` scripts, and console executables; added
  `Tools > User Tool…` (`ShowUserToolAction`, `UserToolDialog`,
  `UserToolPromptDialog`), `ScoreEditor.runUserTool` with clip/file input,
  result/report/warning dialogs, and one-undo `EditUserTool` score replacement.
- Added `NwctxtModelWriter` (plus unsupported-line filtering for model apply)
  and retained source nwctxt documents on imported scores.
- Added `ConsoleToolAdapter` supporting stdin clip/file text, stdout
  replacement/report, stderr warnings, exit codes 0/1/99, interactive
  `<PROMPT:...>` parsing, and prompt-handler cancellation.
- Added `UnknownFieldGuard`: changed/added/removed unknown tags, unknown fields,
  and unknown nested `Opts` keys abort applying output, warn with plugin/line/
  field details, and persist `Enabled=false` through `PluginCatalog`; unchanged
  unknown fields/lines survive.
- Tests: `TestUserToolRuntime` (filterProc example, all listed installed
  embedded actions, TabStaff `nwcPlayContext`, xyAnalyzer fixture, helpers,
  invalid output), `TestUserToolObjects` (note positions, play context, object
  model, metadata mutation), `TestUserToolSafetyAndConsole` (unknown-field
  rejection + disable, unknown tag, console protocol/prompts),
  `TestUserToolEditorIntegration` (selection tool apply + undo).

Verification: `mvn -pl Macchiato-gui test` — 701 tests, 0 failures/errors.
