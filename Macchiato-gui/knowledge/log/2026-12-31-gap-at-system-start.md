---
type: Log
title: "2026-12-31 — Ignore gap spacing at printed system start"
description: "A tick-zero Gap instruction no longer prepends an empty horizontal band before the first system's clef."
---

**Status: DONE — 2026-12-31**

- `PagedScoreLayout.applyGaps` ignores Gap instructions exactly at the system
  start tick, avoiding the leading blank bar/offset created when the shared
  time slice at tick 0 was shifted before the clef/key/time.
- Full suite passes: 640 tests, 0 failures.
