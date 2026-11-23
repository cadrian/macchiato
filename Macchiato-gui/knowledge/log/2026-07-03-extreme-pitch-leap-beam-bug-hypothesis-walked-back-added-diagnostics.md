---
type: Log
title: "2026-07-03 — Extreme-pitch-leap beam bug: hypothesis walked back, added diagnostics"
description: "Confirmed with user: the report is about bar 4 specifically (Pos:-2 beamed to Pos:8) — first note's stem starts ~one octave too high, and the beam sits at notehead level instead of extending to a proper stem tip. "
---


Confirmed with user: the report is about bar 4 specifically (`Pos:-2` beamed
to `Pos:8`) — first note's stem starts ~one octave too high, and the beam
sits at notehead level instead of extending to a proper stem tip. This
matches a bug already flagged (unconfirmed) in earlier design notes: "stem
foot anchored to shared minYup/maxYup rather than the note's own notehead
position."

On closer reading, that specific mechanism doesn't hold up for this case:
bar 4's two notes are sequential (not a chord), so each is a separate
`PositionedMusicalElement` with its own single-item `itemsUp`, meaning
`minYup`/`maxYup` in `draw()` are already per-note, not shared. And in
`straightenBeamPositions()`, the first note's own `posy0`/`posy1` are left
completely unchanged (`bp.posx - first.posx == 0` for itself) — so the
group-wide slope adjustment shouldn't be able to corrupt the first note's
own foot position either, at least not through the mechanism written down
previously.

Rather than implement a fix aimed at a mechanism I can't actually confirm
in the current code (already got two hypotheses wrong earlier tonight —
beams, then bar 1), added temporary diagnostic prints instead:
- In `drawStem()`: prints `y0`, `y1`, `posy0`, `posy1`, `flagCount`,
  `isDefaultStem` for every stem drawn.
- In `straightenBeamPositions()`: prints each `BeamPosition`'s `posx`,
  `posy0`, `posy1` before and after the slope adjustment.

Both marked `TEMPORARY DIAGNOSTIC`, trivial to remove. Waiting on console
output from opening the bar-4 file to see the actual numbers before
proposing a fix.

---
