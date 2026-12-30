---
type: Log
title: "2026-12-30 — Printing phase 6: vector PDF export"
description: "Added PDF export using Debian PDFBox 2.0.29 + PDFBox-Graphics2D 0.43, wired Export PDF menu/preview with sibling default name, background worker and atomic temp-file move; tests and vector/embedding spike results."
---

**Status: DONE — 2026-12-30**

Plan step: `Export scores to vector PDF`.

# Dependencies

- `Macchiato-gui/pom.xml` now declares the Debian-packaged jars as system-scoped dependencies (offline build; no Maven Central fetch):
  - `org.apache.pdfbox:pdfbox:2.0.29` -> `/usr/share/java/pdfbox2.jar`
  - `org.apache.pdfbox:fontbox:2.0.29` -> `/usr/share/java/fontbox2.jar`
  - `de.rototor.pdfbox:graphics2d:0.43` -> `/usr/share/java/pdfbox-graphics2d.jar`
  - `commons-logging:commons-logging:1.3.0` -> `/usr/share/java/commons-logging.jar`
- Verified offline build/tests with `mvn -o -pl Macchiato-gui -am test`.
- Packaging note: this tree has no Debian packaging for `Macchiato-gui` (`pkg.sh` / `Macchiato/pom-debian.xml` only package the core `Macchiato` module), so there is no GUI runtime-dependency manifest to edit. When GUI packaging is added it must depend on `libpdfbox2-java` and `libpdfbox-graphics2d-java` rather than bundling jars.

# Font embedding spike

- PDFBox 2.0.29 `PDType0Font.load` rejects the bundled CFF/OTF fonts (`Bravura.otf`, `Linux Libertine O`): `'loca' table is mandatory; this an OpenType CFF font, but we expected a TrueType font here`.
- EB Garamond `.ttf` embeds cleanly as a subsetted CID TrueType font (`EBGaramond12-Bold`/Regular/Italic), and its text is extractable.
- `PdfExporter` therefore maps EB Garamond TTF styles to embedded `PDType0Font` subsets; all other fonts (Bravura, Linux Libertine O, synthetic bold/italic styles) are returned as `null` by the font drawer, so `PdfBoxGraphics2D` draws them as vector glyph outlines. Output contains no raster images.

# Implementation

- `PdfExporter.export(PrintDocument, PrintSettings, SongInfo, Path)`:
  - one PDF page per `PrintPage`, MediaBox matching paper size/orientation in points;
  - renders through `PageRenderer` on `PdfBoxGraphics2D` scaled by `72 / printDpi`;
  - metadata from `SongInfo` (title/author/subject=lyricist/keywords=copyright), creator/producer;
  - writes to a sibling temp file then atomically moves into place (fallback replace), leaving no temp files.
- `PdfExportRunner`: save dialog with default sibling `.pdf` (current directory for unsaved scores), `.pdf` extension normalization, overwrite confirmation, background `SwingWorker`, progress dialog, error dialog.
- `ExportPdfAction` now calls `ScoreEditor.exportPdf()` directly; `PrintPreviewDialog` Export PDF button exports its current working document/settings.
- `ScoreEditor` tracks the source path (set by `MainFrameFileController`) so the export dialog defaults to the source file's `.pdf` sibling; no score mutation or dirty-state change.
- Added `TestPdfExporter` covering metadata/page size, embedded font, no image XObjects, title text extraction, temp-file cleanup, landscape orientation, mirrored page numbers, and visible-only staves; added `PdfExportRunner.normalizedPdfPath` test.

# Verification

- `mvn -o -pl Macchiato-gui -am test` -> `Tests run: 613, Failures: 0, Errors: 0, Skipped: 0`.
- Exported `test/Symphoman-0.nwctxt` to `~/PDF/Symphoman-0.pdf`: 29 pages, ~1.05 MB, vector (no images), export ~0.5 s; inspected rendered pages 1/2/18.
