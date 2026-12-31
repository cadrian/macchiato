---
type: Log
title: "2026-12-31 — Lua scripting NWC parity Phase 7: docs, fixtures, hardening"
description: "Wrapped up Phase 7 with scripting reference docs, end-to-end sample fixtures, hardening tests, and event-timeout enforcement/caching."
---

**Status: DONE — 2026-12-31**

Phase 7 of `plans/completed/2026-12-31-lua-scripting-nwc-parity.md`.

# Documentation

- Added `nwc/scripting.md` covering runtime/sandbox/timeout, Windows/Wine/manual
  plugin discovery, Tools > Manage Objects (`Enabled`, `NWC 2.75a compatible`,
  persisted `PluginFlag.*` keys), Object Plugin API hooks/packages/classes,
  drawing/clipping/SMuFL symbol translation, `nwcut`/embedded/standalone/console
  user tools, unknown-field safety, sample fixtures, verification, NWC
  differences, and the optional Macchiato DSL bridge follow-up.
- Updated `knowledge/_index.md`, `context/gap-analysis.md` (User ✅, section 6
  statuses/counts 60% full, implemented status), `context/vision.md`,
  `nwc/objects.md`, `nwc/file-formats.md`, `architecture/package-map.md`,
  `architecture/parsing-pipeline.md`, `architecture/rendering-pipeline.md`,
  `architecture/playback-pipeline.md`, `architecture/printing-and-page-layout.md`,
  and `reference/known-issues.md`.
- Moved the completed plan to
  `plans/completed/2026-12-31-lua-scripting-nwc-parity.md`.

# Fixtures and tests

- Added `test/resources/nwc/scripting/SampleBadge.nwcuser.lua`,
  `SampleColorize.nwcut.lua`, and `sample-scripting.nwctxt`.
- Added `TestSampleScriptingEndToEnd`: builds/renders/spins the sample plugin,
  runs the standalone tool directly preserving `FutureField`, and applies it
  through `ScoreEditor.runUserTool` with undo.
- Added `TestPluginHardening`: 84 User objects across 2 staves (build+layout
  ~180 ms, headless paint ~22 ms, repeated `getPreferredWidth`/layout solves
  with cached width), plus timeout isolation/error containment tests.

# Hardening fix

- Root cause found by the timeout test: plugin events invoked `LuaValue.invoke`
  directly, bypassing `LuaSession`'s `LuaTimeoutGuard.start()/finish()`, so
  plugin callbacks had no timeout deadline and an infinite loop hung layout.
  Added `LuaSession.invoke` (thread check + timeout guard) and switched
  `PluginInstance` event invocation to it.
- `PluginInstance` now tracks whether the last event timed out; `PluginRuntime`
  exposes it and `UserObjectElement` caches the timeout per element build
  (`pluginTimedOut`), skipping repeated Lua width/draw calls until rebuild.

# Verification

- `mvn -pl Macchiato-gui test`: 716 tests, 0 failures, 0 errors.
- Docs exported with `bin/export_doc.sh`.
