---
type: Log
title: "2026-12-31 — Default visibility for InstrumentChange and Flow"
description: "InstrumentChange defaults to Never; Flow defaults to Top Staff Only."
---

**Status: DONE — 2026-12-31**

- `InstrumentChange` constructor defaults visibility to `NEVER`.
- `Flow` constructor defaults visibility to `TOP_STAFF`, so only the first
  visible printed staff shows flow symbols.
- Explicit `Visibility` properties still override the defaults.
- Added `TestVisibilityDefaults`; full suite passes.
