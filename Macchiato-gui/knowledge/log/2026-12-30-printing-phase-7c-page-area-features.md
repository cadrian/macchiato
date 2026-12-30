---
type: Log
title: "2026-12-30 — Printing phase 7c: page-area features and duration padding"
description: "Honored PageSetup.durationPadding in note/rest spacing with default true (and backward-compatible .mgz), verified title block/labels/numbers/separators/vertical justification/mirroring tests, and updated page-layout gap rows."
---

**Status: DONE — 2026-12-30**

Plan step: `Complete print layout page-area features`.

- Duration padding:
  - `PageSetup.durationPadding` now defaults to `true` (preserves existing layout) and can be disabled (`DurationPadding:N`).
  - `EditorUtils.getDurationWidth(duration, zoom, durationPadding)` returns 0 when disabled;
  - `AbstractPositionedMusicalItem` carries the view context (set for both noteheads and rests by `PositionedMusicalElement`), so `NoteHeadItem`, `RestItem`, and cursor-right-edge geometry honor the flag in editor and print/PDF.
  - `.mgz` backward compatibility: missing `durationPadding` defaults to `true`; explicit false round-trips.
  - Added tests: `TestPagedScoreLayout.durationPaddingChangesPrintedSpacingAndDefaultsTrue`, parser default/false coverage, and `.mgz` old-file default / false round-trip.
- Verified existing page-area tests cover title block (anchors, comments excluded), staff label modes (`NONE`, `FIRST_SYSTEM`, `TOP_SYSTEMS` per page, `ALL_SYSTEMS`, abbreviation fitting), printed measure numbers and page numbers/mirrored side, system separator marks between same-page systems, vertical justification (non-final pages only, last page top-packed), and margin mirroring.
- Updated gap analysis:
  - Staff & System Features `System separator mark` and `Custom staff size / print size` -> ✅ (13/17, 76%);
  - Page & Score Layout: `Page-based layout`, `Page margins`, `Justify printed systems vertically`, `Right-align last system` (`extendLastSystem`), `Print 1 staff` (visible-staves scope), and `Print to PDF` -> ✅, category now 9/9, 100%;
  - refreshed stale Display notes for Print Preview / Page setup.

Verification: `mvn -o -pl Macchiato-gui -am test -Dsurefire.rerunFailingTestsCount=3` -> `Tests run: 623, Failures: 0, Errors: 0, Skipped: 0`.
