---
type: Log
title: "2026-12-31 — Lua parity Phase 4: User object plugin core"
description: "Wired the Lua object-plugin lifecycle into User objects: spec filtering, create/audit/spin/width/draw/play events, drawing/navigation/playback bridge, Insert Object and properties dialog, cached layout widths, and MIDI emission."
---

**Status: DONE — 2026-12-31**

Phase 4 of `plans/completed/2026-12-31-lua-scripting-nwc-parity.md`.

- Added `PluginRuntime`, `PluginInstance`, `PluginEventBridge`, `PluginSpecField`,
  and `PluginPlaybackContext`: per-thread plugin sessions, spec defaulting/
  clamping/filtering, model table sync for create/audit/spin, cached width
  computation, draw dispatch, and playback dispatch.
- Extended the Lua env with a `LuaHostBridge` and reference methods for
  `nwc.ntnidx`/`nwc.drawpos`, `nwcdraw` primitives/fonts/paths/page metadata,
  `nwcplay` MIDI/note emission, toolboxes, and playback context.
- `UserObjectElement` now computes width once during build (no Lua in solver),
  renders through the active plugin in editor/viewer/print, falls back to the
  placeholder when disabled/missing, and reports vertical extent.
- `NoteEditorBuider`/`PrintViewBuilder` build plugin objects and run `audit`;
  `ScorePlayerVisitor`/`PlayerSequencerImpl` invoke `play` and emit plugin MIDI
  notes/messages.
- Added `Insert Object…` (`InsertObjectAction` + `InsertObjectDialog`) and
  spec-driven `UserObjectDialog` (common placement/visibility/color + plugin
  fields); `Alt+Enter`/`Ctrl+E` edits existing User objects; `+`/`-` invokes
  `spin` on a selected User object with undo.
- Tests: `TestPluginObjectIntegration` (spec/audit/width/draw/spin),
  `TestPluginPlayback` (score playback MIDI), `TestInstalledPluginRendering`
  (representative installed plugins: BarCounter, BarLabel, Breve,
  Acciaccatura, CueHeads, Glissando), plus phase-2 corpus loading/audit.

Verification: `mvn -pl Macchiato-gui test` — 684 tests, 0 failures/errors.
