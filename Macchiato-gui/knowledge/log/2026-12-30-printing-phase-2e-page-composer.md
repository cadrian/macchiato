---
type: Log
title: "2026-12-30 — Printing Phase 2e: page composition"
description: "Added PageComposer and immutable print document/page/system/text models with vertical pagination, justification, title block, page numbers, staff labels, separators, and cursor-page lookup."
---

**Status: DONE — 2026-12-30**

Commit message: `Compose print pages with headers, footers, and justification`

- Print document model (`gui.print`):
  - `PrintDocument` with immutable pages and `findPageForTick(tick)` (clamps before first/past last; at a system boundary the following system's page wins).
  - `PrintPage`, `PrintSystem`, `PrintStaffLayout`, `PrintTextBlock`, `PrintTextRole`, `TextAnchor`.
  - `PrintView` now snapshots `SongInfo` (copied by `PrintViewBuilder`) for title-page metadata.
- Layout helpers:
  - Exposed `ScoreLayout.computeStaffHeight(staff, zoom)` for reuse.
- `PageComposer`:
  - Computes staff band heights/offsets using the editor's boundary + lyric rules, including layered staff bands and group indentation.
  - Paginates systems by remaining vertical space; an oversized system is placed alone and logs a warning.
  - Vertical justification applies only on non-final pages with at least two systems; the last page stays top-packed.
  - System separator markers (`printSystemSeparatorMark`) are recorded only between systems on the same page.
  - Staff labels follow `NONE`/`FIRST_SYSTEM`/`TOP_SYSTEMS`/`ALL_SYSTEMS`; labels shorten to abbreviation or truncate with ellipsis; single-label brace/bracket groups center vertically as in the editor.
  - First-page title block (when `titlePage`) lays out centered title, lyricist left/author right on one line, and centered copyright lines 1/2 at the bottom; comments are excluded. Header/footer space is reserved so systems do not overlap.
  - Page numbers (`pageNumbers != 0`) appear from page 2 onward, top right (top left on even pages when margins are mirrored), and reserve top header space on numbered pages.
  - Every placed system records absolute page geometry, local content origin, label column width, staff layouts, and event time slices.
- Tests:
  - New `TestPageComposer`: page breaks + oversized systems alone, non-final-only vertical justification, separator placement, all staff label modes, label abbreviation, title/copyright/author/lyricist layout and comments exclusion, page number start/mirroring, and `findPageForTick` boundary/clamp behavior.

Verification: `mvn -pl Macchiato-gui -am test` -> `Tests run: 590, Failures: 0, Errors: 0, Skipped: 0`.
