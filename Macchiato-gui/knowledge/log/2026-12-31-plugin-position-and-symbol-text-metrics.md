---
type: Log
title: "2026-12-31 — Plugin text position and SMuFL text metrics"
description: "Bravura symbol text now uses tight glyph visual metrics instead of the huge SMuFL line metrics, and reserved plugin width is exposed through nwcdraw.width() with plugin-origin placement matching NWC."
---

**Status: DONE — 2026-12-31**

- Root cause of the misplaced Pianoteq pedal: `nwcdraw.alignText('bottom', ...)`
  used Java `FontMetrics.getDescent()` on Bravura, whose global ascent/descent
  are ±2012 units (the full notation em box). The pedal text was shifted about
  two staff heights upward, ignoring the object's `Pos` anchor.
- `PluginEventBridge.measureText` now uses `GlyphVector.getVisualBounds()` for
  StaffSymbols/StaffCueSymbols text (`calcTextSize` and top/middle/bottom
  alignment), while normal text fonts keep regular font metrics. Pedal text now
  sits at the object's `Pos` (verified: expected anchor Y 280.84, ink bottom 281).
- Implemented `nwcdraw.width()` reserved width: `UserObjectElement` exposes its
  cached plugin width units; `PluginEventBridge` sets `reservedWidthUnits` on
  draw and places the plugin coordinate origin at the right edge of the reserved
  box (matching NWC plugin examples using `moveTo(-nwcdraw.width())` and
  `-width()/2`). `geometryX`/`xyRight`/`xyLyric` are relative to that origin.
- Ctrl+Shift+Up/Down selection movement already routes through
  `MoveSelectionAction` → `ScoreEditor.moveSelectionUp/Down` →
  `EditMoveSelection`, which moves `UserObject.Pos`; added explicit test
  coverage for moving a selected plugin up/down and for pedal vertical/reserved
  placement.
- Tests: `TestNwcSymbolTranslation` extended; full suite 704 tests pass.

Verification: `mvn -pl Macchiato-gui test` — 704 tests, 0 failures/errors.
