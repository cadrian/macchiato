---
type: Log
title: "2026-12-31 — Lua parity Phase 5: Complete Object Plugin API"
description: "Completed the NWC 2.75a Object Plugin API surface: ntnidx queries/filters, draw geometry and page metadata, nwcui dialogs, menu/onChar/transpose hooks, StaffSig/Span print auto-insert, corpus-wide edit/print smoke tests, and xyAnalyzer/legacy fixtures."
---

**Status: DONE — 2026-12-31**

Phase 5 of `plans/completed/2026-12-31-lua-scripting-nwc-parity.md`.

- Completed `nwc.ntnidx`: `noteAt`, `propTable`/`objProp` (visibility labels,
  Bar Style, Dur/Text/Class/User props, sound `Opts`), tie/slur/melisma/lyric
  queries, `syllableCounter`, `xyLyric`/`lyricSyllable`, and numeric/mixed
  comparisons (`idx > 0`) fixed for LuaJ by routing `RefTable` comparisons.
- Completed `nwc.drawpos`/`nwcdraw`: `isAutoInsert`, `getSongInfo`, page/staff
  getters, wavy pen lines, proper `curve` argument handling, Bézier/path/
  rectangle/roundRect/ellipse defaults, `barSegment` styles, and basic
  `intersectBeam`.
- Implemented `nwcui.msgbox`/`askbox`/`prompt`/`fontdlg` (only in `create`/
  `menuClick`, with timeout suspension and cancel propagation).
- Implemented `menu`/`menuInit`/`menuClick`, `onChar`, and `transpose` events
  in `PluginInstance`/`PluginRuntime`; wired the editor right-click menu,
  character key dispatch, undoable edits, and direct transpose hook.
- Implemented StaffSig auto-insertion and active Span auto-insertion at later
  printed system starts, reusing cached widths (no Lua in the layout solver),
  with `isAutoInsert` exposed and span end cached from the `span` hook.
- Added `ScoreViewContext.getSongInfo()` (editor/print) and page context
  support for `PageTxt`/`PageTxtMaestro` metadata substitution.
- Verified `nwc.toolbox` (`genSigName`/`drawStaffSigLabel`), `setFontClass`
  extra arg, style words, and negative font sizes via the installed corpus.
- Tests: `TestPluginApiHooks` (filters/propTable/geometry, menu/onChar/
  transpose/span, nwcui context restriction, StaffSig/Span auto-insert, ink),
  `TestInstalledPluginFullRender` (all 33 installed scripts load, audit,
  measure, and render in edit and print with no plugin host warnings),
  `TestPluginApiFixtures` (`xyAnalyzer.demo` geometry fixture over its nwctxt
  fixture + legacy `MacchiatoFormula` compile/load), plus existing playback and
  clipping tests.

Verification: `mvn -pl Macchiato-gui test` — 689 tests, 0 failures/errors.
