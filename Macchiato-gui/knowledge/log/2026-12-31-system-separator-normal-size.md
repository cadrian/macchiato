---
type: Log
title: "2026-12-31 — System divider uses the normal score font size"
description: "Reverted the systemDivider scale to the score font zoom while keeping it left-aligned to the staves."
---

**Status: DONE — 2026-12-31**

- `PageRenderer.paintSeparators` draws `systemDivider` at the normal
  `zoom`, aligned with `system.contentX()`.
