---
type: Log
title: "2026-12-31 — Multi-page printing uses a Book pageable"
description: "PrinterJob now receives a Book with the full page count instead of an unbounded Printable, so the print dialog and CUPS printer emit every page."
---

**Status: DONE — 2026-12-31**

- The Nocturne05 print job rendered only page 0 in the GUI log and the CUPS PDF
  contained one page, although pagination produced five pages.
- `PrintJobRunner` now builds a `java.awt.print.Book`, appends
  `PrintDocumentPrintable` with `document.getPageCount()`, and calls
  `PrinterJob.setPageable(book)` instead of `setPrintable(...)`.
- Full `Macchiato-gui` suite passes: 638 tests, 0 failures.
