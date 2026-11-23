---
type: Task Guide
title: "Task Guide: Drawing Performance"
description: "Task guide for drawing-performance work: reading order and related performance logs."
---


# Read in this order

1. `knowledge/log/` - 2026-08-31 (dirty-rect + clip) and 2026-09-01 (clef/key lookup cache)
2. `gui/editor/StaffEditor.java`
3. `gui/editor/ScoreDrawContext.java`

# Related log entries

- `2026-08-31-dirty-rect-clip-rendering.md` — dirty-rect + clip culling
- `2026-09-01-clef-key-lookup-cache.md` — O(log n) clef/key lookup
