---
type: Log
title: "2026-12-30 — Printing Phase 4: print preview UI and actions"
description: "Added the Print Preview dialog with background pagination, cursor-page opening, page-format/scale controls, navigation/zoom, and File menu print actions."
---

**Status: DONE — 2026-12-30**

Commit message: `Add print preview and print actions`

- Added print preview pipeline/model:
  - `PrintDocumentPaginator`: cancellable pagination stages over a detached `PrintView`.
  - `PrintPreviewModel`: working `PageSetup`/page format/print scale, visible-staff `PrintSettings`, document snapshot, cursor-tick page selection, page navigation, zoom clamping, page-format change detection, and undoable `applyToScore` via `ScoreEditor.editPrintPageFormat` (which uses `editPageSetup`).
  - `PrintPreviewSettingsPanel`: shared mode (NWC-compatible/explicit), paper size (A4/Letter/Custom with mm dimensions), orientation, DPI, and print scale controls.
  - `PrintPreviewDialog`: modeless dialog with Print/Export PDF/Page Setup toolbar, previous/next page, page label, zoom −/+/Fit, settings panel, status, Close/Escape handling, background `SwingWorker` pagination with cancellation, EDT cursor-tick capture on open/rebuild, page-image cache, and white-page preview rendering scaled without changing page geometry.
  - Print/Export PDF dialog buttons are present and disabled until phases 5-6; File menu actions exist now (`Print Preview`, `Print…`, `Export PDF…`).
- Editor/action/menu wiring:
  - `ScoreEditor.getCursorTick()` (same insertion tick resolution as playback start), `showPrintPreview()`, and `editPrintPageFormat(mode, paperFormat)`.
  - Added `ActionId.FILE_PRINT_PREVIEW`, `FILE_PRINT`, `FILE_EXPORT_PDF`; `PrintPreviewAction` (Alt+F,V), `PrintAction` (Ctrl+P, mnemonic P), `ExportPdfAction` (mnemonic E).
  - `FileMenu` order: Info, Page Setup, Print Preview, Print…, Export PDF…, separator, History, separator, Quit.
  - `MainFrame.initActions()` registers the new actions.
  - `PrintView` snapshots `SongInfo` for title blocks.
- Tests:
  - New `TestPrintPreviewModel`: `.nwctxt` Nwc-compatible A4/300 defaults, explicit defaults and control updates, page navigation/clamping, cursor-tick page selection/clamping, zoom clamping, document clear, pagination cancellation checks, and off-EDT completion without deadlock.
  - New `TestPrintActions`: action IDs/names/mnemonics/Ctrl+P accelerator.
  - Updated `gap-analysis.md`: Print Preview now full; page-based layout partial.

Verification: `mvn -pl Macchiato-gui -am test` -> `Tests run: 601, Failures: 0, Errors: 0, Skipped: 0`.
