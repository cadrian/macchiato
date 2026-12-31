---
type: Log
title: "2026-12-31 — System divider glyph scaled and left-aligned to staves"
description: "System separator marks are smaller and aligned with the left edge of the printed staves."
---

**Status: DONE — 2026-12-31**

- `PageRenderer.paintSeparators` scales the SMuFL `systemDivider` glyph to
  30% of the normal music font size and draws it at `system.contentX()`
  (left edge of the staff lines).
