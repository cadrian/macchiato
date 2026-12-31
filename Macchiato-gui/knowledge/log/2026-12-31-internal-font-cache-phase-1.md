---
type: Log
title: "2026-12-31 — Internal font cache Phase 1"
description: "Added per-user font conversion cache with content-hash keys, atomic writes, corruption recovery, and a converter fallback."
---

**Status: PHASE 1 DONE — 2026-12-31**

- Added `FontConverter` and `FontCache`: per-user cache under
  `~/.cache/macchiato-gui/fonts` (or `$XDG_CACHE_HOME/macchiato-gui/fonts`),
  SHA-256 + converter-version keyed, atomic writes, corruption recovery and
  concurrent access locking, no repository/distribution writes.
- Added `PythonFontToolsConverter` using the locally installed `python3`
  `fontTools` module to convert OTF/CFF to cached TTF; unavailable conversion
  yields `null` so callers can retain outline fallback.
- Added `TestFontCache` covering cache hit/version invalidation, corrupt-cache
  recovery, missing-resource fallback, and local default conversion.
- Full suite passes: 644 tests.
