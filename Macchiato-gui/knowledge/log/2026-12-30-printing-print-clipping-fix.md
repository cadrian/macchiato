---
type: Log
title: "2026-12-30 — Fix CUPS PDF printing clipping, grouping clip, and phantom system-start state"
description: "Diagnosed printed PDF output: Java Printable is clipped to the printer imageable area; mapped score content into it, fixed brace/group clip, and suppressed phantom clef/key/time on staves with none authored."
---

**Status: DONE — 2026-12-30**

Follow-up to Phase 5 after user printed to the CUPS PDF driver.

# Diagnosis from ~/PDF/Java_Printing.pdf

- `pdfinfo`/`pdftotext`/`pdffonts` and rendered pages showed:
  - title/author missing, left clefs/keys missing on later systems, braces clipped, top systems on pages 2+ shifted/clipped at the page edge.
- `PrinterJob.defaultPage()` for the CUPS PDF printer reports `imageableX=72pt`, `imageableY=72pt`, `imageableWidth=451pt`, `imageableHeight=698pt`.
- Java `Printable` output is clipped to that imageable area, while `PrintDocumentPrintable` drew at paper origin using the score's smaller margins (0.51 cm top/left/right/bottom in Symphoman), so anything left of/above 72pt was cut away.

# Fixes

- `PrintablePageFormat.computePageTransform(settings, pageFormat)`:
  - measures the combined mirror-margin content box in points;
  - if it exceeds the printer imageable area, scales it down to fit and centers it inside the imageable area;
  - if it fits, keeps page coordinates and only shifts minimally if needed to stay inside imageable bounds.
- `PrintDocumentPrintable.print`:
  - fills the full printer page white, applies the transform plus `72 / printDpi` scaling, then paints the page.
  - prevents content clipping on CUPS PDF and physical printers with hardware margins.
- `PrintJobRunner` warning now says content is scaled to fit the imageable area instead of "margins may be clipped".
- `PageRenderer` grouping/system clip now starts at the page content-box left edge instead of `system.contentX()`, so brace/bracket grouping symbols left of the first barline are no longer clipped.
- `StaffStartState` now records whether clef/key/time were ever seen on each staff; `PageRenderer` synthesizes running clef/key/time only for staves that authored such elements, avoiding phantom default clef/time on the Tempo staff in `Symphoman-0.nwctxt`.

# Verification

- Added `TestPrintDocumentPrintable.scalesContentIntoPrinterImageableAreaWhenClipped`, simulating a 72pt printer clip and asserting ink stays inside the imageable area with title-top-left ink present.
- Full suite: `mvn -pl Macchiato-gui -am test` -> `Tests run: 606, Failures: 0, Errors: 0, Skipped: 0`.
- Printed `test/Symphoman-0.nwctxt` through the actual Java `PDF` print service to `~/PDF/MacchiatoPrintCheck.pdf`; rendered pages show title "Symphoman", author, brace, clefs, and full systems. Original `~/PDF/Java_Printing.pdf` remains the old clipped output.
