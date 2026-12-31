---
type: Log
title: "2026-12-31 — Lua scripting parity Phase 0: gap analysis correction"
description: "Corrected NWC parity status docs to mark Lua user tools and Object Plugin API as planned, and recorded the approved Lua parity plan decisions."
---

**Status: DONE — 2026-12-31**

Phase 0 of `plans/completed/2026-12-31-lua-scripting-nwc-parity.md`.

- Updated `context/gap-analysis.md`:
  - marked `|User|` as planned with lossless preservation and Lua Object Plugin
    runtime coverage;
  - changed `Lua user tool scripting` and `Object Plugin API` from out-of-scope
    to planned;
  - replaced the "questionable value" assessment with the approved positive
    value and staged plan reference;
  - added the `Planned` column to the category summary and corrected the User
    Tools row counts.
- Updated `nwc/objects.md` `User` and Object Plugin API sections.
- Updated `nwc/file-formats.md` `|User|` row.
- Updated `context/vision.md` moving Lua plugins from "Maybe Later" to
  "Planned".
- Recorded resolved decisions in the plan (LuaJ, `.mgz` format version 1,
  Windows/Wine plugin detection, phase order, external console tools, sandbox
  and timeout).
- Re-exported documentation with `bin/export_doc.sh`.
