---
type: Log
title: "2026-12-31 — Internal font cache Phase 3"
description: "Printing and PDF export now share the same compact vector PDF pipeline via PdfExporter."
---

**Status: PHASE 3 DONE — 2026-12-31**

- `PrintJobRunner` exports the vector PDF with `PdfExporter` and submits it to
  the selected CUPS printer with `lp` on Linux; Java `PrintDocumentPrintable`
  remains the vector fallback.
- `PrintDocumentPrintable` restored to vector rendering (no raster path).
- Conversion runs off the EDT inside the existing print/export background
  workers.
- Full suite passes.
