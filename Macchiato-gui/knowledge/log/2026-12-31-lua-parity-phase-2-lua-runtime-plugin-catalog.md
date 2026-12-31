---
type: Log
title: "2026-12-31 — Lua parity Phase 2: Lua runtime, plugin catalog, Manage Objects"
description: "Added the sandboxed LuaJ 5.2 runtime with timeout guard and NWC init API, Windows/Wine plugin discovery, API compatibility audit, and Tools > Manage Objects."
---

**Status: DONE — 2026-12-31**

Phase 2 of `plans/completed/2026-12-31-lua-scripting-nwc-parity.md`.

- Added LuaJ 3.0.1 dependency and `script` package: `LuaRuntime` (prototype
  cache, BOM-safe compilation), `LuaSession` (single-thread ownership),
  `LuaEnvironment` (Lua 5.2 sandbox with string/table/math/bit32,
  `StringBuilder`, `nwc` constants/txt tables/init APIs, `nwcdraw`/`nwcui`/
  `nwcplay` init tables), and `LuaTimeoutGuard` (configurable wall-clock
  instruction abort, suspend/resume for modal UI waits).
- Added script-facing host interfaces: `DrawingHost`, `NavigationHost`,
  `ToolboxHost`, `PlaybackHost`, `UiHost`, `ClipHost`, `ScriptHosts`.
- Added `PluginCatalog`, `PluginDescriptor`, `PluginApiAudit`, and
  `PluginFolderLocator`: scans Windows and Wine NWC UserPlugins paths plus manual
  folders; ignores `.dl`/`.bak`; audits APIs (including confirmed legacy
  `nwc.toolbox`, `ClipText`/`FileText` surface); persists per-plugin `Enabled`
  and `NWC 2.75a compatible` flags.
- Added `Tools > Manage Objects…` (`ShowManageObjectsAction`,
  `ManageObjectsDialog`) with the two checkbox columns, Refresh/Close, and
  missing-script entries from the current score; added `PluginTimeoutMs`
  (`default 1000 ms`) and Plugins Folder options UI/persistence.
- Added tests: `TestLuaRuntime` (sandbox, BOM/CRLF loading, timeout, error
  containment, thread ownership, custom hosts), `TestPluginCatalog` (Windows /
  Wine discovery, audit, persistence, missing types), `TestInstalledPluginCorpus`
  (all 33 installed plugins compile, audit compatible, and load to an event
  table in init context), and `TestApplicationOptions` plugin options.

Verification: `mvn -pl Macchiato-gui test` — 677 tests, 0 failures/errors.
