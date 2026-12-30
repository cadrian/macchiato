---
type: Log
title: "2026-12-30 — Printing Phase 3: page renderer in reader mode"
description: "Added PageRenderer for composed print pages with white paper, fixed print colors, staff lines/groupings, system-start state, bar numbers, lyrics/hairpins, arc stubs, separators, and text blocks."
---

**Status: DONE — 2026-12-30**

Commit message: `Render paginated score pages in reader mode`

- Added `PageRenderer.paintPage(Graphics2D, PrintPage, PrintSettings)`:
  - fills the full page white and clips to page bounds; no editor backgrounds, cursor, selection, anchors, hidden notation colors, or sticky overlays;
  - paints `PrintTextBlock` entries (title/author/lyricist/copyright/page numbers/staff labels) using `ScoreFonts`, black print ink, and anchor-aware positioning;
  - paints each `PrintSystem` in reader mode: staff lines, brace/bracket/connected-bar groupings, elements from that system's time slices, hairpins, and lyrics, clipped per system/page;
  - draws optional system separator marks between systems on the same page using `separatorAfter`;
  - paints bar numbers per `BarNumbers` mode plus measure-number/exclusion data;
  - synthesizes running clef/key/time system-start elements when not authored at the system boundary, and shifts that system's rendered events to the right by the synthetic start width;
  - suppresses full arcs that cross systems via `ScoreDrawContext` arc filtering and draws continuation stubs at system edges instead;
  - supports layered/single-staff reader output through the existing print view/layout rules.
- Supporting changes:
  - `PrintStaffLayout` now carries the `StaffEditor`; `PageComposer` sets per-system staff geometry and group indentation.
  - `StaffEditor` exposes public staff geometry/group helpers needed by the page renderer; `ScoreDrawContext` supports an arc filter; `SlurTieArc.getChainElements()` is public for cross-system checks.
- Tests:
  - New `TestPageRenderer`: fixed page pixel dimensions, white background/ink, fixed print highlight colors (not theme highlight colors), multi-page title/page-number rendering, layered + hidden-staff rendering, and system-start/slur-stub rendering smoke coverage.

Verification: `mvn -pl Macchiato-gui -am test` -> `Tests run: 594, Failures: 0, Errors: 0, Skipped: 0`.

Remaining limitations recorded for follow-up: synthetic system-start elements are rendered by shifting content within the existing system geometry rather than reserving width during phase 2 layout (wide content can overflow the right margin); reader-mode multi-measure rests currently follow the existing viewer-mode per-bar rest/bar expansion, and `PrintOnce` is not separately interpreted.
