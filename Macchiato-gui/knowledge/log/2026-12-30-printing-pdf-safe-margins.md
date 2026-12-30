---
type: Log
title: "2026-12-30 — Printing: PDF export/preview use print-safe page margins"
description: "PDF export and print preview now map page content into a 1-inch print-safe area when configured page margins are smaller, matching printed/NWC output instead of edge-to-edge pages."
---

**Status: DONE — 2026-12-30**

- User review of exported PDF: margins looked too small on `Symphoman-0.nwctxt` (page-setup margins are 0.51 cm left/right/bottom and 0 cm top; direct print via CUPS/NWC reference already fits content into the printer imageable area with ~1 inch margins).
- Added `PrintablePageFormat.computePdfPageTransform(PrintSettings)`:
  - computes a print-safe area with a 1-inch (`72 pt`) nominal margin (clamped to 15% of the smaller page dimension for tiny custom pages);
  - reuses `computePageTransform` so content is scaled down/centered only when it exceeds the safe area; already-larger configured margins are preserved with no upscaling.
- `PdfExporter` now applies that transform to each PDF page before rendering (`PageRenderer` still draws in `printDpi` space).
- `PrintPreviewDialog` applies the same transform to preview images so preview matches PDF/direct-print margins.
- Refactored `PrintablePageFormat.computePageTransform` to expose the imageable-rectangle overload used by the PDF-safe transform.

Verification:
- `mvn -o -pl Macchiato-gui -am test` -> `Tests run: 614, Failures: 0, Errors: 0, Skipped: 0`.
- Regenerated `~/PDF/Symphoman-0.pdf`; page 1 ink bounds now ~86 pt left / 96 pt top / 72 pt right / 145 pt bottom vs NWC reference ~87 / 97 / 73 / 147 pt.
