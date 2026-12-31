---
type: Log
title: "2026-12-31 — Coda symbol and label stay left aligned inside their block"
description: "Coda's glyph and text align to the block's left edge; Justify positions the whole block."
---

**Status: DONE — 2026-12-31**

- `FlowElement` paints the Coda glyph and `Coda` label at the same left
  coordinate within the block; `Justify` offsets the block as a whole.
