---
type: Log
title: "2026-12-31 — Flow symbol rendering follows NWC layout"
description: "Flow elements now render SMuFL coda/segno symbols with NWC-style labels and justification."
---

**Status: DONE — 2026-12-31**

- `FlowElement` renders SMuFL `coda`/`segno` glyphs with NWC-style text
  segments (`To Coda`, `D.C.`, `D.C. al Coda`, `D.S.`, etc.).
- Coda draws the coda glyph above its label; Segno draws the segno glyph.
- Right/center justification now offsets the full rendered width.
