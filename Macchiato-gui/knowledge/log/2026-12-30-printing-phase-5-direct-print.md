---
type: Log
title: "2026-12-30 — Printing Phase 5: direct printer output"
description: "Added PrinterJob-based Printable output, printer page-format resolution, background print job with cancel/progress, and wired Ctrl+P/Print Preview print."
---

**Status: DONE — 2026-12-30**

Commit message: `Print scores directly through PrinterJob`

- Printer output (`gui.print`):
  - `PrintablePageFormat`: builds an AWT `PageFormat` from `PrintSettings` (paper size, orientation, DPI-derived page geometry) while preserving the printer default's hardware imageable margins; detects content outside the imageable area for both mirror-margin sides.
  - `PrintDocumentPrintable`: `Printable` adapter over immutable `PrintDocument`/`PrintSettings`; scales logical `printDpi` page pixels by `72 / printDpi`; supports repeated calls, returns `NO_SUCH_PAGE` past the end, and throws `PrinterException` when cancelled.
  - `PrintJobRunner`: native `PrinterJob.printDialog()` on EDT, page-format/imageable warning, modeless progress dialog with Cancel, and `PrinterJob.print()` on a `SwingWorker` off EDT; errors are logged and shown to the user.
  - `PrintPreviewDialog` Print button now prints the current immutable preview document via `PrintJobRunner`; Export PDF remains disabled until Phase 6.
  - `PrintAction` (`Ctrl+P`) now performs direct printing from the active editor via `ScoreEditor.printScore()` using a detached view snapshot and background pagination before opening the native print dialog.
- Tests:
  - New `TestPrintDocumentPrintable`: portrait and landscape `Printable` rendering into printer-points `BufferedImage`s, DPI/scale mapping, repeated calls, out-of-range `NO_SUCH_PAGE`, cancellation `PrinterException`, printer imageable-margin preservation, and content-outside-imageable detection.

Verification: `mvn -pl Macchiato-gui -am test` -> `Tests run: 605, Failures: 0, Errors: 0, Skipped: 0`. System `lpstat` reports available printers (`PDF`, `TR4600`, `TR4600USB_klotz`); physical printer output was not manually triggered in this session.
