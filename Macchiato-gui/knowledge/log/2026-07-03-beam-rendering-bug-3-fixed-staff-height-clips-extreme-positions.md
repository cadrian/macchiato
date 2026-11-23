---
type: Log
title: "2026-07-03 — Beam rendering bug #3: fixed staff height clips extreme positions"
description: "Secondary-beam fix confirmed good for bars 1-3 of beam-test-bars1-4.nwctxt. "
---


Secondary-beam fix confirmed good for bars 1-3 of `beam-test-bars1-4.nwctxt`.
Bar 4 (the extreme-leap 2-note beam, `Pos:-2` to `Pos:8`) is still wrong —
screenshot shows it cut off / clipped, unlike the secondary-beam "junk"
looked before. Different bug, unrelated to the secondary-beam fix.

# Root cause (confirmed by code reading, `ScoreLayout.setSizes()`)

```java
final int sh = (int) (2 * zoom + .5);
staff.setHeight(sh);
```

Every staff gets a **fixed** height of exactly `2 * zoom` pixels, regardless
of how far actual note positions (and their stems/beams/ledger lines) extend
above or below the 5-line staff. Bars 1-3 stay within a modest pitch range
and happen to fit inside that fixed band; bar 4 goes well below (`Pos:-2`)
and well above (`Pos:8`) the staff, so its content gets clipped by the
component's reported bounds/viewport.

# Proposed fix — awaiting confirmation

`PositionedMusicalItem.getPositionY()` already exposes each note/rest's
staff-position (used e.g. by `NoteHeadItem` for ledger-line placement), so a
real content-based height is computable:

1. Add a way to query the min/max staff-position of a `MusicalEvent`'s
   content — e.g. `getMinStaffPosition()` / `getMaxStaffPosition()` on
   `MusicalEvent`, meaningfully implemented on `PositionedMusicalElement`
   (min/max across its items), defaulted to a small fixed range (e.g. 0) for
   non-note elements (clef, bar, key/time signature) for now.
2. In `ScoreLayout.setSizes()`, compute `sh` per staff as
   `Math.max(2 * zoom, contentSpanInPixels + margin)`, where
   `contentSpanInPixels` comes from converting the min/max staff-position
   across all events in that staff via `EditorUtils.getPosition()`, and
   `margin` is a fixed allowance for stems/flags/ledger-line glyphs beyond
   the notehead itself.

This is a pragmatic fix (good enough to stop clipping, not pixel-perfect
bounding boxes) — a more thorough version (exact rendered bounding boxes via
a measure-then-paint pass, covering every element type) would be a natural
follow-up during the broader "all elements display prettily" pass, not
needed just to fix this clipping.

---
