---
type: Log
title: "2026-12-31 — Multi-page printing rasterizes each page before CUPS output"
description: "Vector Graphics2D output from PageRenderer caused Java/CUPS-PDF to emit only the first page; printing now renders each page to an image first."
---

**Status: DONE — 2026-12-31**

- Reproduced the one-page CUPS output with a direct `PrinterJob` + `Book`
  diagnostic: the print service called the `Printable` for all pages, but
  CUPS-PDF produced one page when `PageRenderer` drew directly to the
  PostScript path graphics. The same page content rendered to a
  `BufferedImage` and drawn with `drawImage` produced all pages.
- `PrintDocumentPrintable` now renders each page to an image at the print
  pixel size and draws that image with the existing page transform, avoiding
  the CUPS/Java vector multi-page issue.
- Kept the `Book` pageable fix in `PrintJobRunner`.
- Full `Macchiato-gui` suite passes: 637 tests, 0 failures.
