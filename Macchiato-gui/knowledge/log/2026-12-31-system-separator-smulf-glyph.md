---
type: Log
title: "2026-12-31 — System separator marks use the SMuFL systemDivider glyph"
description: "Print system separator marks now render as NWC's small left-margin SMuFL divider glyph instead of a full-width horizontal rule."
---

**Status: DONE — 2026-12-31**

- `PageRenderer.paintSeparators` now draws the SMuFL `systemDivider` glyph
  (Bravura) at the page content left edge, vertically centered between
  systems, matching NWC output, instead of a full-width horizontal line.
- `TestPageComposer` and `TestPageRenderer` pass; full suite 638 tests, 0
  failures.
