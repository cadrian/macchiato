---
type: Log
title: "2026-12-30 — Printing Phase 2a: print settings and deterministic page geometry"
description: "Added page-format model and persistence plus immutable PrintSettings with deterministic pixel geometry, margins, mirroring, and scaling."
---

**Status: DONE — 2026-12-30**

Commit message: `Add print settings and deterministic page geometry`

- Model/page format:
  - Added `PageFormatMode` (`NWC_COMPAT`, `EXPLICIT`), `PageOrientation` (`PORTRAIT`, `LANDSCAPE`), and immutable `PaperFormat` with paper name/custom dimensions in points, orientation, and `printDpi` (default 300).
  - `PageSetup` now carries `pageFormatMode` (default `EXPLICIT`) and `paperFormat` (default A4 portrait 300 dpi), both copied by `copyFrom`.
  - `.nwctxt` import sets `NWC_COMPAT` on the parsed score.
  - `.mgz` persists both fields via new `MgzPaperFormat` and optional `MgzPageSetup` components; old `.mgz` files without them load as `EXPLICIT` + A4 portrait 300 dpi.
  - `ApplicationOptions` stores/loads last-used `PrintPaperName`, width/height points, orientation, and dpi, falling back to A4 portrait 300 dpi on missing/invalid values.
- Print geometry:
  - Added `PrintSettings` and `PageBox` in `gui.print`: snapshots `PageSetup`, holds paper format, visible staff indices, print scale; page pixel box = paper inches * dpi; staff zoom = `StaffSize(pt) * dpi / 72 * printScale` (default 26.25 pt staff size when unset).
  - Margins are converted from score centimeters to page pixels; mirrored margins place inside edge left on odd/recto pages and swap on even/verso pages. `getContentBox(pageNumber)` uses 1-based physical page numbers and clamps negative dimensions to zero.
  - `PrintSettings.forScore(score, paperFormat, scale)` selects only visible staves.
- Tests:
  - New `TestPrintSettings` covers A4/Letter/custom sizes, orientation, 300 dpi scaling, staff zoom/defaults, centimeter margins, mirrored margins, oversized margins, visible staff selection/snapshot isolation, and invalid format/scale normalization.
  - Extended `TestApplicationOptions`, `TestTextAndPageSetupParsing`, and `TestTextAndPageSetupMgz` for app defaults/round-trip, `.nwctxt` `NWC_COMPAT`, `.mgz` round-trip, and legacy `.mgz` defaults.

Verification: `mvn -pl Macchiato-gui -am test` -> `Tests run: 564, Failures: 0, Errors: 0, Skipped: 0`.
