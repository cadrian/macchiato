---
type: Plan
title: "Printing and page layout: pagination, print preview, direct printing, and PDF export"
description: "Plan for an NWC-compatible paged layout and print pipeline, direct printer output, PDF export, and closure of the related page/layout gaps in the gap analysis."
---

# Status

**PROPOSED** (2026-12-30) - design only, no code changes yet. Updated with user decisions; awaiting final go-ahead.

Commit messages are listed per step. Each commit message is repeated in the completion report for that step so it can be copied directly.

# Goal

Produce printed and PDF scores that look like NWC output instead of the editor's infinite horizontal canvas:

- Paginate the score into paper pages with margins, systems, title block, labels, measure numbers, and page numbers.
- Print directly through Java's printing API (`Ctrl+P`), printing the visible staves.
- Export vector PDF with embedded fonts.
- Provide Print Preview with zoom and page navigation.
- Implement the existing but unused `PageSetup` print fields and `Bar.sysBreak`.
- Close the related gap-analysis items: system breaks, page margins, vertical and horizontal justification, printing visible staves, print scale, system separator marks, bar-count exclusion, and staff print color handling.

Printing is a reader-mode rendering of the score: invisible/conditional items are omitted using print visibility, layered staves print layered, and no editor-only artifacts (cursor, selection, crosshair, anchors, sticky reminders, hidden-notation color) appear.

The editor remains an infinite horizontal editing canvas. Page layout is a separate, deterministic projection of the same model for preview, print, and PDF.

# User decisions locked

1. **Page format has two modes**:
   - **NWC-compatible**: assigned when importing `.nwctxt`; keeps NWC page-setup semantics and uses a deterministic internal page format (default A4 portrait, 300 dpi) rather than depending on a previous print job or the system printer defaults.
   - **Explicit**: default for new/`.mgz` scores; A4 portrait, 300 dpi by default; user can choose paper size, orientation, and resolution.
   - Preview never requires having printed before and never depends on the OS printer's initial page setup. Printing may still use the selected printer, but the preview page is determined by the page format in `PrintSettings`.
2. **Title block is on the same first page**, controlled by `PageSetup.titlePage`:
   - Title: centered.
   - Lyricist: left, Author: right, on the same line.
   - Copyright lines 1 and 2: bottom of the first page.
   - Comments: not printed.
   - Uses `PageTitleText`, `PageText`, `PageSmallText`.
3. **Page numbers**: top right; with mirrored margins, alternate right/left (outer edges). Page 1 never shows a number. `PageSetup.pageNumbers == 0` disables numbering; otherwise physical page index 1 is suppressed and later pages display `pageNumbers + (physicalPageIndex - 1)`.
4. **`StaffLabels.TOP_SYSTEMS`**: labels on the top system of each page.
5. **Vertical justification**: justify all pages with at least two systems, except the last page.
6. **"Fit more on printed page" / "Change print staff size"**: add a print-time scale percentage (presets plus custom) that scales printed notation without changing the score or editor. No automatic fit-to-N-pages mode unless requested later.
7. **Print scope**: print only the visible staves (`StaffProperties.Visible`, edited in Page Setup Contents). No transient print-only staff selection UI. "Print one staff" means making only that staff visible via Page Setup before printing.
8. **Boundary object**: deferred to a later plan.
9. **Pixel-level NWC compatibility is not an objective.** Verify layout semantics and general appearance, not pixel-exact glyph positions.
10. **Print Preview opens on the cursor's page**: the page containing the active editor cursor is selected and scrolled into view when the preview opens.

# Resolution and coordinate model

Points (1/72 inch) are page-geometry units for PDF/printer coordinates, not the rendering resolution. The user-configurable print resolution (default 300 dpi) drives the layout/rendering pixel space:

- `printDpi` from `PrintSettings` (default 300).
- Page pixel box = paper inches * `printDpi`; staff zoom = `StaffSize(pt) * printDpi / 72 * printScale`.
- Printer and PDF output apply the inverse transform `72 / printDpi`, so shapes and text remain vector and print at the correct physical size.
- Preview renders pages at the configured print resolution/zoom; bitmap preview scaling does not affect printed output.
- PDF uses vector text/paths with embedded fonts, so the resolution setting affects layout quantization, not rasterization quality.

# What NWC does and what the code already has

NWC edits a free-width horizontal score, but printing always flows notation into paper pages. Page Setup controls margins, fonts, staff size, labels, measure numbers, page numbers, title-page information, vertical justification, last-system extension, system separator marks, and duration-based spacing. Print Preview shows the paginated result; Print outputs visible staves.

Evidence from the current tree:

| NWC feature | Current state in Macchiato-gui | Work needed |
|---|---|---|
| Page margins and mirroring | `Margins`/`MarginUnits` modeled, parsed, saved in `.mgz`, editable in `PageSetupDialog` | Use margins in page layout; no model work for margins |
| Paper size, orientation, resolution | Not modeled; no page format at all | Add `PrintSettings` page format (NWC-compatible vs explicit; default A4 portrait 300 dpi); persist explicit format in `.mgz`/app options, never query printer for preview |
| Staff size and fonts | `PageSetup.staffSize` drives editor base zoom; `ScoreFonts` resolves bundled fonts | Use print zoom/scale in paged output |
| Staff labels | `PageSetup.staffLabels` (`NONE`, `FIRST_SYSTEM`, `TOP_SYSTEMS`, `ALL_SYSTEMS`) modeled/edited | Render labels in print according to mode; `TOP_SYSTEMS` = top system of each page |
| Measure numbers | `PageSetup.barNumbers`/`startingBar` drive editor bars header | Share measure numbering with print; honor `Bar.excludeFromBarCount` |
| Page numbers | `PageSetup.pageNumbers` modeled/edited | Render top right (mirrored outer edge), suppress page 1 |
| Title page info | `PageSetup.titlePage` and `SongInfo` fields modeled/edited | Render first-page title block per locked layout; comments excluded |
| Justify printed systems vertically | `PageSetup.justifyVertically` modeled/edited | Distribute system spacing on non-final pages with at least two systems |
| Extend last system | `PageSetup.extendLastSystem` modeled/edited | Justify the final system horizontally when enabled |
| Print system separator mark | `PageSetup.printSystemSeparatorMark` modeled/edited | Draw separator between systems on a page |
| Duration padding | `PageSetup.durationPadding` modeled/parsed/saved but ignored (`EditorUtils.getDurationWidth` always pads) | Honor the flag in spacing; default true to preserve current layout unless confirmed otherwise |
| Force system break | `Bar.sysBreak` modeled, parsed, `.mgz` round-trips, editable in `BarDialog` | Break systems after flagged measures in paged layout |
| Exclude bar from measure counter | `Bar.excludeFromBarCount` modeled/parsed/saved/edited | Use in shared measure-number computation (editor + print) |
| Print visible staves | `StaffProperties.visible` filters editor/painting | Print visible staves only; recompute grouping and visibility context for that subset |
| Print Preview | Missing | Add preview window driven by the page renderer |
| Direct printing | Missing; no `PrinterJob` code | Add `Printable` + `PrinterJob` pipeline |
| Print to PDF | Missing; no PDF dependency | Add PDF export using the same page renderer |
| Print scale / fit more on page | Missing; `StaffSize` drives base size only | Add print-time scale percentage; update gap-analysis rows |
| Staff line color in print | `StaffProperties.color` parsed/saved and mapped through `ThemeColor.highlight` in editor | Audit arbitrary NWC color codes and print color palette; ensure print rendering uses same rule |
| `Boundary` object | Parser stub; no model/rendering | Deferred to a later plan |
| Print-only Page Setup fields | `PageSetupDialog` has fields but no Preview tab | Wire into print pipeline and preview |

Verified code touchpoints:

- `nwc/model/PageSetup.java`, `Margins.java`, `SongInfo.java`, `Bar.java`, `StaffProperties.java`.
- `nwc/parser/NwcModelBuilder.java`: `PgSetup`, `PgMargins`, staff `Visible`, `BoundaryTop/Bottom`, `Bar` `SysBreak`/`XBarCnt` already parsed. `parseBoundary` is still empty.
- `gui/editor/layout/ScoreLayout.java` solves one horizontal score and stacks all staves vertically; no page/system concept.
- `gui/editor/ScoreEditor.paintComponent` paints the interactive viewport with theme backgrounds, cursor, selection, and sticky overlays.
- `gui/editor/StaffEditor`/`StaffGeometry`/element draw methods contain the notation rendering logic, but read live `ScoreEditor` state (`zoom`, `ScoreFonts`, `viewerMode`, toolbar state, theme colors).
- `gui/editor/ScoreEditorBarsHeader` paints measure numbers but ignores `excludeFromBarCount`.
- `gui/main/ThemeColor` uses light/dark editor palettes; print must not depend on the active UI theme.
- `gui/menu/FileMenu` has New/Open/Save/Info/Page Setup/History/Quit only. `nwc/keyboard-shortcuts.md` lists `Ctrl+P` for Print and `Alt+F, V` for Print Preview.

# Architecture

```mermaid
flowchart TD
    SCORE["Score model + PageSetup + PrintSettings snapshot"] --> VIEW["PrintViewBuilder (reader-mode print view)"]
    VIEW --> MEASURES["MeasureIndex (bars, sysBreak, numbering)"]
    MEASURES --> BREAK["SystemBreaker (forced breaks + width fit)"]
    BREAK --> SOLVE["PagedScoreLayout (reuse constraint solvers)"]
    SOLVE --> COMPOSE["PageComposer (pages, vertical justify, title/footer)"]
    COMPOSE --> DOC["PrintDocument (immutable pages/systems)"]
    DOC --> RENDER["PageRenderer (Graphics2D at printDpi)"]
    RENDER --> PREVIEW["PrintPreviewPanel"]
    RENDER --> PRINT["PrinterJob Printable (72/printDpi transform)"]
    RENDER --> PDF["PdfExporter (PDFBox + graphics2d, vector)"]
```

## Core design decision: keep editing and page layout separate

Do not turn `ScoreEditor` into a paginated component. The interactive editor keeps its horizontal flow, cursor, selection, dirty-rect painting, and sticky overlays. Printing builds an immutable snapshot and a dedicated page model. This avoids regressing editing performance, scrolling, and solver behavior.

## Reader-mode printing

Print mode behaves like the viewer/reader page:

- `VisibilityResolver` omits non-printable items and collapses their width;
- layered staves are printed layered when `PageSetup.allowLayering` is true, same as viewer mode;
- hidden conditional items use `TOP_STAFF`/`SINGLE_STAFF_PRINTS`/`MULTI_STAFF_PRINTS` relative to the printed visible staff set and count;
- no cursor, selection band, crosshair, edit anchors, sticky clef/key reminder, hidden-notation color, or editor backgrounds;
- element colors use a fixed print palette (default black); layered staves use the same print geometry/band rules as the viewer.

## Reuse view rendering, decouple it from the live editor

The element classes (`NoteEditorBuider`, `StaffEditor`, `StaffGeometry`, `PositionedMusicalElement`, `BarElement`, `TextElement`, etc.) already implement notation rendering and spacing. Duplicating that in a print renderer would drift immediately. Instead:

1. Introduce a narrow render-context contract (for example `ScoreViewContext`) used by view elements/staff geometry for render-time queries:
   - music font and `ScoreFonts`;
   - `PageSetup`, `ApplicationOptions`, and score staff count;
   - current render zoom and print mode;
   - element color resolution (print palette vs editor theme);
   - visibility context (staff index/count relative to printed visible staves).
2. Implement it in two ways:
   - `ScoreEditor` (and its staff) delegates to existing live state, preserving editor behavior.
   - `PrintViewContext` holds fixed print zoom/dpi, print mode, visible staff list, and print colors.
3. Make `NoteEditorBuider` able to fill either live `ScoreEditor` staff views or detached print staff views. Print builds its view from a snapshot of the `Score` model on the EDT, then is independent of the editor.
4. Fix places that currently bypass the context:
   - `MultiBarRestStartElement` checks global `ToolBarActions.isViewerMode()`; it must use the view context.
   - `StaffGeometry`/element text metrics read `ScoreEditor.getZoom()`; they must use the current render zoom.
   - Colors resolve through `ThemeColor`; print uses a deterministic print color map, not dark/light theme colors.
5. Keep the shared `MusicFont` typeface handling safe: apply the score's notation typeface for the print snapshot and restore the active editor's typeface afterward.

Special care: `VisibilityResolver.Context` currently uses `staffIndex` and `scoreEditor.getScore().getStaffCount()`. In a print snapshot it must use the printed visible staff index and printed visible staff count so `TOP_STAFF`, `SINGLE_STAFF_PRINTS`, and `MULTI_STAFF_PRINTS` work for selected parts, not just the full score.

## Reuse the constraint solver

Extract the solver core from `ScoreLayout` into a reusable layout object (time-slice map construction, intra/inter-slice solver passes, grouping, size computation) with the same iteration caps (`SLICE_SOLVER_MAX_ITERATIONS = 200`, outer cap `nt + 1`, monotonic spacing). `ScoreLayout` remains the editor's use of it. `PagedScoreLayout` is the print use:

- solve a system's time slices at the page content width;
- keep same-time alignment across staves;
- preserve accidental/lyric/slur overhang constraints;
- then justify horizontally when required.

No solver loop may lose its guard.

# Detailed implementation plan

Each step below carries a one-line commit message.

## Phase 1: Render-context extraction and print view snapshot

**Commit:** `Refactor rendering context for reader-mode print snapshots`

Files: `gui/editor/*`, `gui/editor/element/*`, new `gui/print/PrintViewBuilder.java`, `PrintViewContext.java`.

Steps:

1. Add the render-context interface and adapt `ScoreEditor`/`StaffEditor` to implement/delegate it. Keep all editing APIs on `ScoreEditor`.
2. Adapt `NoteEditorBuider` so it can fill a target staff view using a supplied context and staff factory. Live editor output must remain equivalent in existing render tests.
3. Add a print/reader mode:
   - print visibility and widths via `VisibilityResolver`, with staff count/index based on printed visible staves;
   - layered staves printed layered when allowed;
   - no cursor, selection, crosshair, anchors, or sticky reminders;
   - MPC and always-hidden elements omitted as in viewer mode;
   - fix `MultiBarRestStartElement` to use the view context instead of global toolbar state.
4. Add a print color resolver. Default ink is black; named item/staff highlight colors use a fixed print palette. Never use dark/light theme backgrounds.
5. Apply the score's notation typeface for the print snapshot and restore the active editor's typeface afterward.
6. Add tests proving editor behavior is unchanged and print mode hides/prints the right items, including layered staves and single/multi-staff visibility variants.

## Phase 2: Measure index, page geometry, system breaking, and paged layout

New package: `gui/print` or `gui/layout/paged` (choose one responsibility package, keep `gui.editor.layout` for the editor).

### 2a. PrintSettings and page geometry

**Commit:** `Add print settings and deterministic page geometry`

- `PageFormatMode`: `NWC_COMPAT` (set on `.nwctxt` import) or `EXPLICIT`.
- `PaperFormat`: paper name/custom width and height, orientation, `printDpi` (default 300).
- Defaults: A4 portrait, 300 dpi for both explicit and NWC-compatible paths; preview never queries a printer or prior print job.
- Persist explicit format in optional `.mgz` fields (backward compatible when absent) and last-used defaults in application options; `.nwctxt` import sets NWC-compatible mode. Existing margin values remain in `PageSetup`.
- `PrintSettings`: page format, score margins converted from cm/inches to page units, visible staff indices, print scale, `printDpi`.
- Page pixel box = paper inches * `printDpi`; staff zoom = `StaffSize(pt) * printDpi / 72 * printScale`. Printer/PDF apply `72 / printDpi`.
- Mirror margins: odd/recto pages use inside=left/outside=right; even/verso pages swap.
- Tests for A4/Letter/custom sizes, orientation, 300 dpi scaling, margins, mirrored margins, and old `.mgz` files without page format.

### 2b. MeasureIndex

**Commit:** `Index measures for print numbering and breaks`

- Derive measure boundaries from barlines/time slices across printed visible staves.
- Record per measure: start/end tick, bar model element, measure number, `excludeFromBarCount`, forced system break, multi-measure-rest grouping.
- Measure numbers start at `PageSetup.startingBar` and skip bars with `excludeFromBarCount`.
- Expose a shared `MeasureCounter` used by both the editor bars header and print layout.
- Tests for starting measure, excluded bars, pickup measures, multi-measure rests.

### 2c. SystemBreaker

**Commit:** `Break printed scores into forced and fitted systems`

1. Compute natural measure widths from the reused solver at print zoom (measure width = barline-to-barline extent, including overhang).
2. Break before a measure when:
   - the previous measure's bar has `sysBreak` on the top printed staff, or
   - adding the measure would exceed the page content width after label/group indentation.
3. Never split a measure; never create an empty zone; if one measure exceeds content width, keep it alone and log a warning (do not clip or loop).
4. Horizontal justification:
   - normal systems spread extra space between time slices/gaps up to the right margin;
   - the last system stays ragged unless `PageSetup.extendLastSystem` is true;
   - preserve minimum constraints from the solver when distributing extra space.
5. At each system start, synthesize the running state: clef (including octave shift), key signature, and time signature (first system and after changes, or every system if NWC requires it; verify generally, not pixel-exact). Avoid duplicating an authored clef/key/time element already at that boundary.
6. Ensure automatic breaks never split a beam group; ties/slurs crossing a system break are represented explicitly for continuation rendering.
- Tests for forced breaks, width breaks, oversized-measure warning, horizontal justification, extend last system, system-start state, no solver hang.

### 2d. PagedScoreLayout

**Commit:** `Solve paged systems with existing layout constraints`

- Reuse the extracted solver core on each system's time slices.
- Keep same-time alignment, overhang constraints, monotonic spacing, and solver iteration caps.
- Apply horizontal justification after solving, without violating minimum spacing.
- Tests comparing editor layout entries with paged layout for representative single/multi-staff scores.

### 2e. PageComposer

**Commit:** `Compose print pages with headers, footers, and justification`

- Compute system heights from printed staff bands using existing boundary/lyrics/grouping rules, including annotations and group indents.
- Reserve first-page title-block space when `PageSetup.titlePage` is enabled and footer space for page numbers when enabled.
- Stack systems onto pages; break when the next system would cross the bottom content limit. A single oversized system gets its own page and a warning.
- `justifyVertically`: distribute leftover vertical space among inter-system gaps on every non-final page with at least two systems; the last page stays top-packed.
- `printSystemSeparatorMark`: draw the separator between systems on the page, not below the last system.
- `staffLabels` modes:
  - `NONE`: none;
  - `FIRST_SYSTEM`: labels only on the first system of the score;
  - `TOP_SYSTEMS`: labels on the top system of each page;
  - `ALL_SYSTEMS`: every system.
- Staff labels occupy a left column before system content/group indent; single-label brace/bracket groups center as in the editor; long labels shorten to abbreviation then truncate consistently with `ScoreEditorStavesHeader`.
- Title block on the first page:
  - Title centered;
  - Lyricist left and Author right on the same line;
  - Copyright lines 1 and 2 at the bottom of the first page;
  - Comments excluded;
  - fonts `PageTitleText`, `PageText`, `PageSmallText`.
- Page numbers: top right, or alternating outer edge when margins are mirrored; page 1 never numbered; subsequent pages show `pageNumbers + (physicalPageIndex - 1)`.
- Record each `PrintSystem`/`PrintPage` source time range (and printed staff mapping) so `PrintDocument.findPageForTick(long tick)` resolves a cursor tick to its page; clamp before first system to the first page and past the last system to the last page.
- Output immutable `PrintDocument`, `PrintPage`, `PrintSystem`, per-staff layout records, text blocks, and geometry. All computation is pure and off-EDT capable.
- Tests for page breaking, vertical justification on non-final pages only, separator marks, label modes, title block layout, page numbers/mirroring, oversized system warning.

## Phase 3: Page renderer

**Commit:** `Render paginated score pages in reader mode`

`PageRenderer.paintPage(Graphics2D, PrintPage, PrintSettings)`:

- fill white page background;
- paint title block, systems in order, staff groups (brace/bracket/connected bars), staff lines, elements, lyrics, hairpins, bar numbers, system-start state, separators, page-number header;
- use the print view context (fixed print zoom/dpi, reader mode, print colors);
- draw no editor overlays, cursor, selection bands, anchors, hidden-notation colors, or sticky clef/key reminders;
- layered staves render layered per viewer rules;
- handle cross-system ties/slurs with continuation arcs/stubs at system edges; record any remaining limitation;
- clip hairpins/lyrics to system/page bounds;
- handle multi-measure rests with print visibility/`PrintOnce` semantics.

Test by painting pages into `BufferedImage`s at configured dpi and asserting dimensions, non-blank ink, white background, no editor colors, page boundaries, layered/single-staff visibility, and selected-staff output. Reuse existing draw tests for notation details.

## Phase 4: Print Preview UI and actions

**Commit:** `Add print preview and print actions`

Add:

- `ActionId.FILE_PRINT`, `FILE_PRINT_PREVIEW`, `FILE_EXPORT_PDF`.
- `PrintAction` (`Ctrl+P`, mnemonic `P`), `PrintPreviewAction` (File menu, mnemonic `V`), `ExportPdfAction`.

File menu order: File Info, Page Setup, Print Preview, Print..., Export PDF..., separator, History, separator, Quit.

`PrintPreviewDialog` (or non-modal frame):

- toolbar: Print, Export PDF, Page Setup, zoom/fit, page navigation, page count;
- scrollable page view rendering through `PageRenderer` into cached images per visible page/zoom; preview uses the page format's configured dpi but renders at screen zoom without changing print geometry;
- on open, capture the active editor cursor tick on the EDT (using the same insertion-time resolution as playback start), then select that page in the page navigator and scroll it into view after pagination; if the cursor is on a hidden/unprinted staff, map by timeline tick, clamping to the first/last page when outside the document;
- page-format controls: NWC-compatible vs explicit; paper size, orientation, resolution (default A4 portrait 300 dpi); print scale percentage/presets;
- rebuild preview after Page Setup changes (recompute cursor-page mapping from the live cursor), close button/Escape;
- pagination runs on a background worker with busy state and cancellation; errors are shown in a dialog/log, not silently swallowed.

`PrintSettingsDialog` (or shared options panel used by preview/print/export) shares the same page-format and print-scale controls. Print scope is fixed to visible staves; no temporary staff-selection UI.

`PageSetupDialog` keeps all existing fields; no NWC file-format changes are required for printing. Optional explicit page format fields persist only in native `.mgz` (nullable/backward-compatible) and app defaults.

Tests: action registry/menu/mnemonic coverage, preview page navigation/zoom/page-format state, initial page selection from cursor tick across page boundaries (including hidden staff, end-of-score clamp, empty score), background pagination cancellation, no EDT deadlock, imported `.nwctxt` gets NWC-compatible mode with A4/300 dpi default.

## Phase 5: Direct printer output

**Commit:** `Print scores directly through PrinterJob`

Use `java.awt.print.PrinterJob` and `Printable`:

- Resolve `PageFormat` from the selected `PrintSettings` page format (paper, orientation, margins) and printer's imageable area; warn if content falls outside the printable area.
- Convert the configured `printDpi` logical page to printer points with the `72 / printDpi` transform; support portrait/landscape/reverse-landscape and non-uniform paper sizes.
- Pass the immutable `PrintDocument`/`PrintSettings` snapshot into `PrintDocumentPrintable`.
- Return `PAGE_EXISTS` for valid pages and `NO_SUCH_PAGE` past the end; support repeated calls from the print service.
- Run `PrinterJob.printDialog()` on the EDT as required by Swing, then execute `PrinterJob.print()` off the EDT with a progress/cancel dialog and `PrinterException` handling.
- Print only visible staves; recompute staff groups for the printed visible subset; `VisibilityResolver` sees printed count/index.
- Never mark the score dirty, never mutate the model, never open MIDI devices.
- Automated tests render `Printable` into `BufferedImage` for portrait/landscape/scale/dpi cases; manual verification on a real or virtual printer.

## Phase 6: PDF export

**Commit:** `Export scores to vector PDF`

Use the Debian-packaged libraries installed on the system; do not fetch PDFBox from Maven Central:

- `libpdfbox2-java` 2.0.29-1 -> Apache PDFBox 2.0.29 and FontBox 2.0.29 (`/usr/share/java/pdfbox2.jar`, `/usr/share/java/fontbox2.jar`, `/usr/share/java/commons-logging.jar`; Apache 2.0, GPLv3-compatible);
- `libpdfbox-graphics2d-java` 0.43-2 -> `pdfbox-graphics2d` 0.43 (`/usr/share/java/pdfbox-graphics2d.jar`; Apache 2.0, GPLv3-compatible; depends on `libpdfbox2-java`).

Wire `Macchiato-gui/pom.xml` to the Debian-provided artifacts using standard Maven coordinates resolved from Debian's local repository `/usr/share/maven-repo` (`org.apache.pdfbox:pdfbox:2.0.29`, `org.apache.pdfbox:fontbox:2.0.29`, `de.rototor.pdfbox:graphics2d:0.43`, with `commons-logging` supplied transitively/by Debian), or system-scoped references to the `/usr/share/java` jars if Maven repository resolution is unreliable. The build must pass offline without downloading these jars.

Update Debian packaging metadata (`pkg.sh` / `pom-debian.xml` runtime dependencies) so the GUI installation depends on `libpdfbox2-java` and `libpdfbox-graphics2d-java` instead of bundling jars.

Spike first: verify PDFBox 2.0.29 font embedding with bundled `Bravura.otf` and text fonts (`Linux Libertine O`, `EB Garamond`). If CFF/OTF embedding is unreliable, render glyphs as vector shapes to guarantee portable, non-raster PDF output. Keep the Debian license notices for Apache 2.0 and the bundled OFL fonts.

`PdfExporter`:

- input: the same immutable `PrintDocument` + `PrintSettings`;
- output: one PDF page per `PrintPage`, MediaBox matching paper size/orientation, embedded fonts, document metadata from `SongInfo`;
- render in `printDpi` space and scale by `72 / printDpi` for PDF points; keep text/shapes vector;
- File > Export PDF...: save dialog defaulting to sibling `.pdf` of the current score, overwrite confirmation, background worker, atomic temp-file move, error dialog;
- no score mutation or dirty flag change.

Tests: write a small score to a temp PDF, load with PDFBox, assert page count, page dimensions, text presence, and non-empty content; verify orientation, mirrored page numbers, multi-staff visible-only output, and no temp file left behind.

## Phase 7: Adjacent gap-analysis features

### 7a. Forced system breaks and excluded measures

**Commit:** `Honor forced system breaks and excluded measures`

- Verify existing `Bar.sysBreak` parsing, `.mgz`, and `BarDialog` editing; wire into `SystemBreaker`; add parser/save/layout tests; update gap-analysis row.
- Implement shared `MeasureCounter` respecting `Bar.excludeFromBarCount` in editor bars header and print; add tests with `XBarCnt`.

### 7b. Print scale and staff print colors

**Commit:** `Add print scale and print color handling`

- Print-time scale percentage/presets change print layout/rendering without changing `PageSetup.staffSize` or editor zoom.
- Update the overlapping "Fit more on printed page" / "Change print staff size" gap rows to describe `StaffSize` plus print scale.
- Audit `StaffProperties.color` handling (highlight palette vs raw NWC color codes). Support NWC color values consistently in editor and print, and update the gap row if the existing palette already satisfies it.
- Confirm staff line color and item colors print via the fixed print palette.

### 7c. Title block, labels, numbers, separators, padding

**Commit:** `Complete print layout page-area features`

- Exercise and verify title block, staff label modes, measure/page numbers, system separator marks, vertical justification, margin mirroring, and duration padding through tests.
- Honor `PageSetup.durationPadding` in spacing; default true to preserve current layout.
- Update gap-analysis rows only after behavior is verified.

## Phase 8: Documentation and verification

**Commit:** `Document printing and page layout`

- Update `knowledge/context/gap-analysis.md` only after verifying implementation behavior (page/layout rows, Display Print Preview, File PDF export, Staff & System break/separator/color, Bar Lines break/exclude).
- Add/update architecture documentation: new `knowledge/architecture/printing-and-page-layout.md` and links from `_index.md`, `rendering-pipeline.md`, and package map.
- Update `knowledge/reference/file-locations.md` if new packages are significant.
- Run full tests: `mvn -pl Macchiato-gui -am test`.
- Manual checks: open `Macchiato-gui/tmp/sol-score.nwctxt` (if present), preview/print/PDF multi-page multi-staff score; verify forced breaks, margins, title block, page numbers, visible-only staff output, landscape, 300 dpi defaults.
- Append a dated `knowledge/log/` entry with test counts and verification commands; run `bin/export_doc.sh`.

# Verification commands

- Focused tests while developing: `mvn -pl Macchiato-gui -am -Dtest=<TestClass> -Dsurefire.failIfNoSpecifiedTests=false test`
- Full module tests: `mvn -pl Macchiato-gui -am test`
- Knowledge export after documentation changes: `../bin/export_doc.sh` from `Macchiato-gui/`, or `./bin/export_doc.sh` from `macchiato/`.

# Risks and mitigations

- **Render-context refactor touches many element classes.** Mitigate by introducing the contract behind `ScoreEditor` first, keeping live behavior as the default implementation, and running the full existing render/layout test suite before adding pagination.
- **Solver regressions.** Keep existing solver classes and guards; extract without changing constraints. Add regression tests comparing editor layout positions before/after refactor for representative scores.
- **PDF font embedding.** OTF/CFF + bundled SMuFL fonts are the main uncertainty. Run the dependency/font spike before UI work; fall back to vector outlines if embedding cannot be made reliable.
- **Print resolution vs file size.** The default 300 dpi affects preview layout/caching; PDF remains vector. Preview caching should be bounded per page/zoom, not store every page at full 300 dpi indefinitely if memory is tight.
- **Cross-system ties/slurs and system-start clef/key/time.** Handle explicitly with a system-start state model and continuation arcs; add visual/render tests.
- **Threading.** Pagination and PDF generation can run off the EDT; Swing components and printer dialogs stay on the EDT. Snapshot model/view state on the EDT before starting background work. Never touch shared `MusicFont` concurrently without synchronization or a safe copy/restore.
- **Dependency footprint.** PDFBox 2.0.29 and pdfbox-graphics2d 0.43 are provided by Debian packages, not bundled. Document/declare `libpdfbox2-java` and `libpdfbox-graphics2d-java` as runtime dependencies, and verify `pkg.sh`/`.deb` installation and offline Maven build before merge.

# Remaining assumptions to verify during implementation

- Exact general placement of staff labels relative to the left margin and group indentation (no pixel parity required).
- Whether system-start clef/key are printed on every system and whether time signatures repeat only on changes; follow general NWC behavior.
- Whether the first page is suppressed in numbering only for display while the counter still advances (locked above as physical page 1 hidden, later pages `start + index - 1`).
