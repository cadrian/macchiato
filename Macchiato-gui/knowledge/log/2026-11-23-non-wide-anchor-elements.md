---
type: Log
title: "2026-11-23 — Non-preserve-width elements draw as a small anchor in edit mode"
description: "Dynamic, tempo and sustain elements without Preserve Width now reserve a cursor-sized (+2px) slot and draw a small NWC-style anchor in edit mode instead of having zero width / drawing their full text on top of the score."
---


**Status: DONE — 2026-11-23**

# Problem

Non-preserve-width marks (`Wide:N` in nwctxt; `!isWide()` in elements) returned
`0` from `getPreferredWidth` but still drew their full text/glyph in edit
(non-viewer) mode. That made them invisible to the layout / selection model and
let their drawn text overlap neighboring elements.

# Fix

- `AbstractMusicalElement` gained two shared helpers:
  - `getAnchorWidth(zoom)` = cursor width (same formula as `Cursor.computeBounds`)
    + 2px.
  - `drawAnchor(g2, x, y, zoom)` = a small ship anchor glyph (U+2693) drawn just
    left of the mark's staff height.
- `DynamicElement`, `TempoElement` and `SustainPedalElement` now:
  - in **edit mode with `!isWide()`**: center the ship anchor in the element's
    reserved `getAnchorWidth(zoom)` slot and draw the mark beside it (to the
    right), so the selection band covers only the anchor.
  - in **viewer mode**: keep the previous behavior (no reserved width, full
    render in print).

# Verification

- Added `gui/editor/element/TestNonWideAnchor`.
- `mvn -pl Macchiato-gui -am test` → `Tests run: 247, Failures: 0, Errors: 0`.
