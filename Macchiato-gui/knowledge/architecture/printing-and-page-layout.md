---
type: Architecture
title: "Macchiato-gui — Printing and Page Layout"
description: "Paged print/PDF projection: reader-mode print view, measure/system breaking, page composition, vector page rendering, direct printing, PDF export, preview, and page-setup settings."
---

# Purpose and design

The editor stays an infinite horizontal editing canvas. Printing, Print Preview
and PDF export use a **separate deterministic projection** of the same score
model into paper pages. No editor overlays (cursor, selection, crosshair,
edit anchors, sticky reminders, theme backgrounds) are printed, and print
visibility omits invisible/conditional items while respecting the printed
staff subset.

```mermaid
flowchart TD
    SCORE["Score model + PageSetup + SongInfo"] --> SETTINGS["PrintSettings snapshot\npaper, orientation, dpi, margins, scale, visible staves"]
    SETTINGS --> VIEW["PrintViewBuilder\nreader-mode PrintViewContext + StaffEditors"]
    VIEW --> INDEX["MeasureIndex\nmeasures, numbering, forced breaks, multi-rests"]
    INDEX --> BREAKER["SystemBreaker\nwidth fit + Bar.sysBreak + Boundary breaks + beam guards"]
    BREAKER --> PAGED["PagedScoreLayout\nper-system solver + horizontal justification"]
    PAGED --> COMPOSER["PageComposer\npage breaks, title block, labels, page numbers,\nseparators, vertical justification"]
    COMPOSER --> DOC["PrintDocument\nimmutable pages + systems + placed staves"]
    DOC --> RENDER["PageRenderer\nreader-mode Java2D page painting"]
    RENDER --> PREVIEW["Print PreviewDialog"]
    RENDER --> PRINT["PrintDocumentPrintable + PrintJobRunner"]
    RENDER --> PDF["PdfExporter (PDFBox 3 + Graphics2D)"]
```

# Resolution and coordinate model

- Paper geometry is in points (`72/inch`); `PaperFormat` holds portrait size,
  orientation and `printDpi` (default 300).
- `PrintSettings.getStaffZoom()` is `StaffSize(pt) * printDpi / 72 * printScale`.
  Layout and painting therefore happen in page pixels at `printDpi`; printer
  and PDF adapters apply the inverse `72 / printDpi` scale.
- `PrintSettings` is an immutable snapshot: `PageSetup` is copied, visible staff
  indices are captured and print scale is separate from `PageSetup.staffSize`
  and editor zoom.
- Margins convert from centimetres to page pixels; mirrored margins swap
  left/right on verso (even) pages.
- `PrintablePageFormat` resolves a real printer `PageFormat`, preserves its
  imageable area, and maps content into it when it would otherwise be clipped.
  `computePdfPageTransform` applies the same print-safe notion for PDF export
  and preview rendering (1-inch nominal safe area, no upscaling, preserving
  already-larger margins).

# Reader-mode print view

`PrintViewBuilder` builds a detached `PrintView` containing only visible staves,
reindexed for print (`StaffEditor.getIndex()`), a copied `PageSetup`, and a
`PrintViewContext` implementing `ScoreViewContext`:

- fixed print zoom and `isPrintMode() == true`, `isViewerMode() == true`;
- fixed `PrintColorPalette` (ink black + NWC highlight palette) independent of
  the editor light/dark theme;
- printed staff count/index for `VisibilityResolver` (`TOP_STAFF`,
  `SINGLE_STAFF_PRINTS`, `MULTI_STAFF_PRINTS`);
- no live `ScoreEditor` reference, so print never mutates editing state or the
  dirty flag.
- `durationPadding` from the snapshot page setup is consulted by note/rest width
  calculation so duration-based spacing can be disabled consistently in editor
  and print.

# Measure and system layout

- `MeasureIndex` scans bars, closing bars and multi-measure rests across the
  printed staves, derives measure intervals and shared `MeasureCounter`
  numbering (`startingBar`, skipping `Bar.excludeFromBarCount`), records
  `forcedSystemBreak` from the top printed staff (or multi-rest end), and
  groups consecutive multi-rest measures.
- `SystemBreaker` solves natural widths at print zoom, subtracts page content
  margins, staff label/group indent and the system-start gap, breaks on forced
  flags (`Bar.sysBreak`, top-staff `Boundary` `NewSystem`) or width overflow
  (guarding beam groups across barlines), and stretches non-final systems (and
  the final system when `extendLastSystem`) to the available width.
- `PrintBoundaries` projects visible Boundary instructions: `NewSystem` /
  `NewPage` forced breaks, shared-time `Gap` widths, per-system `NewSize` /
  `Reset` staff boundary offsets, and `Collapse` / `EndCollapse` per-system
  staff subsets. A leading `Collapse` hides a staff from print until the first
  `EndCollapse` (or forever when absent).
- `PagedScoreLayout` solves each system with the shared `ScoreTimeSolver`:
  synthetic system-start clef/key/time/open-repeat elements are prepended to the
  start `TimeSlice` and solved with normal events (so accidental/lyric
  left-overhang constraints apply); systems start after a small left-barline gap,
  and non-ragged systems distribute leftover space with `HorizontalJustifier`.
- `SystemStartState` / `StaffStartState` capture running clef/key/time state and
  authored-at-boundary flags; `CrossSystemArc` records slurs/ties crossing
  system boundaries for continuation stubs.

# Page composition

`PageComposer` stacks systems into pages, computes system bands (including
layered staves and lyrics height), and builds immutable `PrintDocument`,
`PrintPage`, `PrintSystem`, `PrintStaffLayout`, `PrintTextBlock` records:

- **Title block** on page 1 when `titlePage`: centered title (`PageTitleText`),
  lyricist left / author right on one line (`PageText`), copyright lines 1/2 at
  the bottom (`PageSmallText`); comments are never printed.
- **Page numbers** (`pageNumbers != 0`): page 1 suppressed; later pages show
  `pageNumbers + pageIndex - 1` at the top outer edge (right or mirrored left).
- **Staff labels**: `NONE`, `FIRST_SYSTEM`, `TOP_SYSTEMS` (top system of each
  page), `ALL_SYSTEMS`; label/abbreviation fitting and truncation with ellipsis.
- **Vertical justification**: non-final pages with at least two systems spread
  leftover height across the top gap, inter-system gaps and bottom gap; the
  final page stays top-packed.
- **System separator marks** between systems on the same page when
  `printSystemSeparatorMark` is enabled: the SMuFL `systemDivider` glyph at the
  left edge of the staves.
- **Page lookup**: `PrintDocument.findPageForTick` maps cursor ticks to pages
  (at system boundaries the following system wins; out-of-range ticks clamp).

# Page rendering

`PageRenderer.paintPage(Graphics2D, PrintPage, PrintSettings)` paints the paper
in reader mode using the same element rendering classes as the editor:

- white page background, fixed print palette, page clipping;
- staff lines, brace/bracket groupings, connected barline glyph continuation
  (solid stretched strokes, dashed repeated tiles), bare left system barline and
  right closing barline;
- solved events (synthetic + authored starts, notes/chords/rests, clef/key/time,
  dynamics, tempo, text, endings, instruments, pedals, multi-rests), hairpins,
  lyrics; Boundary markers are edit-only and omitted from print;
  per-system included staff subsets and staff gaps are respected;
- bar numbers at measure starts/left edge, page small font, optional circles or
  boxes; cross-system slur/tie continuation stubs; separators; text blocks.
- full-page clipping rather than per-system-band clipping, with
  `ScoreDrawContext.setPageRenderContext(PageRenderContext)` exposing page size,
  content box, page/system numbers, margins, and page setup to
  `nwcdraw.getPageRect`/`getPageMargin`/`getPageSetup` and page-level
  `PageTxt`/`PageTxtMaestro` plugin drawing;
- `SystemStartElements` inserts `StaffSig` and active `Span` `UserObjectElement`
  copies at later printed system starts using cached plugin width/span state
  (no Lua during layout/solve).

`PrintPreviewDialog` displays pages, zooms/fits, navigates, edits page format /
DPI / print scale (`PrintPreviewSettingsPanel` with scale presets and custom
spinner), cancels/rebuilds background pagination, opens at the cursor's page,
and applies page-format changes as undoable score edits on close.

# Output adapters

- **Direct printing**: both printing and PDF export use `PdfExporter`.
  `PrintJobRunner` shows the print dialog on the EDT, exports the vector PDF in
  a background worker, and submits it to the selected CUPS printer with `lp`
  on Linux (named so PDF printers produce `<source>.pdf`); Java
  `PrintDocumentPrintable` remains the vector `Printable` fallback on other
  platforms.
- **PDF export**: `PdfExporter` writes vector PDF via Apache PDFBox 3.0.8
  and PDFBox-Graphics2D 3.0.5 from Maven Central, one page per
  `PrintPage`, MediaBox matching paper/orientation, metadata from `SongInfo`,
  and embedded Type0 font subsets. EB Garamond is embedded directly; Bravura,
  Bravura Text, and Linux Libertine OTF/CFF fonts are converted locally on
  first use into a per-user `FontCache` TTF (`~/.cache/macchiato-gui/fonts`,
  SHA-256 + converter-version keyed, atomic, corruption-recovering) and then
  embedded as subsets. If conversion is unavailable, the renderer falls back
  to outline glyphs. Export uses a sibling temp file and atomic move;
  `PdfExportRunner` handles save dialog, default sibling `.pdf`, overwrite
  confirmation, background export and errors. Printing shares this exporter and
  cache; converted fonts are never stored in the repo or distributed. The GUI
  jar ships only the referenced font files and licenses; packaged Linux and
  Windows builds bundle the same jar with a Java 21 runtime.
- **Actions/menu**: `File > Print Preview`, `Print…` (`Ctrl+P`), `Export PDF…`
  are wired through the action registry; preview export uses the working
  preview document/settings.

# Persistence and settings

- NWC-compatible page format defaults on `.nwctxt` import; explicit format
  defaults to A4 portrait 300 dpi for new/`.mgz` scores and is persisted in
  `.mgz` plus last-used paper options in `ApplicationOptions`.
- `PageSetup` fields (`titlePage`, `justifyVertically`, `extendLastSystem`,
  `durationPadding`, `pageNumbers`, `staffLabels`, `barNumbers`, `startingBar`,
  `printSystemSeparatorMark`, margins/mirroring, fonts/staff size) are parsed
  from `.nwctxt`, round-tripped in `.mgz`, and edited through Page Setup and
  Print Preview controls.
- `Bar.sysBreak` / `Bar.excludeFromBarCount` (`SysBreak`/`XBarCnt`) are parsed,
  editable in `BarDialog`, saved in `.mgz`, and honored by print layout/numbering.
- `Boundary` instructions (`Collapse`, `EndCollapse`, `Gap`, `NewSystem`,
  `NewSize`, `Reset`) are parsed, modeled, `.mgz` round-tripped, editable via
  `BoundaryDialog`, and honored by print layout.

# Tests

`gui.print` tests cover: render-context/visibility/color (`TestPrintView`),
page geometry (`TestPrintSettings`), measure indexing/numbering/forced breaks
(`TestMeasureIndex`), system breaking (`TestSystemBreaker`), per-system solving
and duration padding (`TestPagedScoreLayout`), page composition
(`TestPageComposer`), page rendering (`TestPageRenderer`), preview state
(`TestPrintPreviewModel`), printer `Printable` (`TestPrintDocumentPrintable`),
PDF export/vector/metadata/orientation (`TestPdfExporter`) and source-based
naming (`TestPrintJobRunner`); page-area coverage also lives in
`TestMeasureCounter`, `TestDialogPanels` and parser/`.mgz` tests.
