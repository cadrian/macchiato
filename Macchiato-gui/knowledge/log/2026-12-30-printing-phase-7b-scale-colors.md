---
type: Log
title: "2026-12-30 — Printing phase 7b: print scale and print color handling"
description: "Added print-scale presets in Print Preview, verified layout/rendering scale without mutating StaffSize/editor zoom, and made NWC color tokens consistently parse/resolve in editor and fixed print palette."
---

**Status: DONE — 2026-12-30**

Plan step: `Add print scale and print color handling`.

- Print scale:
  - Existing `PrintPreviewModel` / `PrintSettings` print-time scale already changes paginated layout and rendering without touching `PageSetup.staffSize` or editor zoom.
  - `PrintPreviewSettingsPanel` now offers scale presets (`50`, `75`, `90`, `100`, `110`, `125`, `150`, `Custom`) alongside the 5%-step percentage spinner; preset/spinner stay synchronized and trigger preview rebuild.
  - Added `TestPrintPreviewModel.printScaleChangesPaginationWithoutMutatingScoreStaffSize` and `TestDialogPanels.previewSettingsPanelScalePresetsUpdateModel`.
- Color handling:
  - `NwcModelBuilder` now accepts NUMERIC/SPECIAL/STRING color values via `parseColorValue` for both `StaffProperties.color` and `VisibleElement.color` (not just numeric items / special staff entries), so raw NWC tokens (`1`..`7`, `Highlight N`, `Default`) round-trip consistently.
  - `ScoreEditor.resolveElementColor` treats `Default`/blank as no explicit override so default/inactive staff colors work; numeric and `Highlight N` tokens resolve through the theme highlight palette.
  - Confirmed print item and staff colors resolve through the fixed `PrintColorPalette`; added `TestPageRenderer.printsStaffLineColorViaFixedPrintPalette` and print/editor token-resolution assertions in `TestPrintView`.
  - Added `TestTextAndPageSetupParsing.parsesColorTokensForStaffAndItemsConsistently`.
- Updated gap-analysis rows/counts:
  - Staff & System Features `Staff line color` -> ✅ (12/17, 71%);
  - Page & Score Layout `Fit more on printed page` and `Change print staff size` -> ✅, noting `StaffSize` + print-time scale (3/9, 33%).

Verification: `mvn -o -pl Macchiato-gui -am test -Dsurefire.rerunFailingTestsCount=3` -> `Tests run: 620, Failures: 0, Errors: 0, Skipped: 0`.
