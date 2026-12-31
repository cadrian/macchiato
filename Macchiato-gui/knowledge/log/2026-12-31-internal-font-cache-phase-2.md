---
type: Log
title: "2026-12-31 — Internal font cache Phase 2"
description: "PdfExporter now loads cached converted TTF fonts for Bravura and Linux Libertine as embedded Type0 subsets."
---

**Status: PHASE 2 DONE — 2026-12-31**

- `EmbeddingFontDrawer` now maps Bravura, Bravura Text, and Linux Libertine
  families through the local TTF cache and loads them as embedded Type0
  subsets; EB Garamond keeps direct TTF embedding.
- Conversion failure falls back to the existing outline renderer.
- Verified Nocturne05 export now embeds Bravura as CID TrueType subsets and
  drops from ~928 KB to ~624 KB.
- Full suite passes.
