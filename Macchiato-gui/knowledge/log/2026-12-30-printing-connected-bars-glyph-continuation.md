---
type: Log
title: "2026-12-30 — Printing: connected barline continuation uses glyph strokes"
description: "Changed printed connected-bar continuation between staves to reuse the editor's barline glyph stretching/repetition logic instead of drawing a simple vertical line."
---

**Status: DONE — 2026-12-30**

- `PageRenderer.drawConnectBars` now follows the editor algorithm:
  - uses the actual `BarElement` glyph/style from the current system;
  - solid bars stretch the glyph vertically across the two staves and clip it to the inter-staff gap, preserving double/repeat bar strokes via `getVerticalStrokes`;
  - broken/dashed bars repeat the glyph at its natural tile height through the gap;
  - uses the bar/staff print color and per-system `musicX` coordinates.
- This replaces the previous single generic vertical line that made double bars and decorated barlines look wrong between staves.

Verification: `mvn -pl Macchiato-gui -am test` -> `Tests run: 607, Failures: 0, Errors: 0, Skipped: 0`; refreshed `~/PDF/MacchiatoPrintCheck.pdf` via Java PDF print service.
