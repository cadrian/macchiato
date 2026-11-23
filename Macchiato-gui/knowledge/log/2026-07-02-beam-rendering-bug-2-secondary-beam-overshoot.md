---
type: Log
title: "2026-07-02 — Beam rendering bug #2: secondary-beam overshoot"
description: "With the hang fixed, real beam rendering is now visible. "
---


With the hang fixed, real beam rendering is now visible. User confirms bars
1-2 of `beam-test-bars1-4.nwctxt` (flat 2-note beam, ascending 4-note beam)
look correct; bar 3 (mixed 16th/16th/8th/16th/16th — secondary-beam group)
renders as a tangled/overlapping wedge (screenshot).

# Root cause (confirmed by code reading, `PositionedMusicalElement.drawBeams()`)

`BeamPosition.n` = flag count for that note (1=8th, 2=16th, 3=32nd, ...),
set from `flagCount` at the call site (line 275).

The secondary-beam loop (lines ~428-459) scans for contiguous runs of notes
with `n >= b` (needing beam level `b`) and draws one segment per run. Bug:
when a run ends (`bpi.n < b`), it draws the segment ending at `bpi` — the
note that just *failed* the test — instead of the *previous* note (the last
one that actually qualified):

```java
} else if (bps != null) {
    final double xs = bps.posx;
    ...
    final double xi = bpi.posx;   // wrong: bpi failed n>=b
    ...
    drawBeam(g2, xs, ys, xi, yi, beamWidth);
```

Every secondary-beam segment therefore overshoots by one full note-width,
extending into the following (unrelated) note's stem/notehead — matching
the tangled wedge in bar 3 exactly (16th,16th end their run at the 8th note,
overshooting onto it).

Related gap, not the same bug but adjacent: this loop only handles
*contiguous runs* of ≥2 qualifying notes. A genuinely isolated note needing
a higher beam level should get a short partial "beamlet" stub, not a full
segment. Currently there's no beamlet logic at all — after fixing the
overshoot alone, an isolated qualifying note (run length 1) would produce a
zero-length (invisible) extra beam instead of a correct short stub.

# Proposed fix — awaiting confirmation on scope

1. **Overshoot fix (confirmed bug, high confidence):** track the last
   qualifying `BeamPosition` seen in the run and use *that* as the segment
   end point, not the disqualifying one.
2. **Beamlet support (adjacent gap, more design needed):** for a run of
   exactly one qualifying note, draw a short stub (~half the gap to a
   neighbor) instead of a zero-length segment. Needs a direction convention
   (which side to point toward) — proposing: point toward the previous note
   if this isn't the first note in the beam group, else point toward the
   next note. Can be done now or as a follow-up after part 1 is verified.

# Implemented — both parts together (confirmed by user)

Rewrote `PositionedMusicalElement.drawBeams()`'s secondary-beam loop:
- Tracks `runStart`/`runEnd` (indices into `beamPositions`) instead of a
  single `bps` pointer, so `runEnd` is always the last note that actually
  qualified for the beam level — fixes the overshoot bug.
- Extracted the per-run drawing into a new helper,
  `drawSecondaryBeamSegment()`: for a run of ≥2 notes, draws the full
  segment between the first and last qualifying note (as before, just with
  the correct endpoint); for a run of exactly 1 note (isolated), draws a
  short beamlet stub instead — half the horizontal distance to its nearest
  neighbour in the beam group (previous note, unless it's the very first
  note of the group, in which case the next note).

Patch: `beam-secondary-fix.patch` (touches only
`PositionedMusicalElement.java`, `drawBeams()` region).

---
