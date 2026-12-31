---
type: Log
title: "2026-12-31 — objProp('Visibility') for unset visibility"
description: "Fixed NPE in PluginEventBridge.objProp when Visibility is unset; returns ItemVisibility 'Default' so PedalLine.fso and other plugins draw cleanly."
---

**Status: DONE — 2026-12-31**

- `PedalLine.fso.nwcuser.lua` calls `nwc.ntnidx:objProp('Visibility')` for
  StaffSig objects whose visibility is unset. `PluginEventBridge.objProp`
  passed the nullable `objVisibilityName(null)` result to `LuaValue.valueOf`,
  throwing `NullPointerException: Cannot invoke String.toCharArray() because
  "<parameter1>" is null`, which aborted the plugin draw.
- `objProp("Visibility")` now returns `"Default"` when no explicit visibility is
  stored, matching the documented `ItemVisibility` value set.
- Verified with PedalLine StaffSig rendering and added
  `TestNwcSymbolTranslation.pluginObjPropVisibilityReturnsDefaultForUnsetVisibility`.
  Full suite: 710 tests pass.

Verification: `mvn -pl Macchiato-gui test` — 710 tests, 0 failures/errors.
