---
type: Log
title: "Architecture refactoring step 6a: reserve accidental left overhang in layout spacing"
description: "Status: DONE — 2026-12-29 (prevent rests/text/chords colliding with accidentals drawn left of element anchor)"
---

**Status: DONE — 2026-12-29**

# Root cause

`ChordLayout` draws accidentals left of a `PositionedMusicalElement` anchor, but
layout spacing only reserved right-hand width and lyric overhang. In the
`Symphoman-0-TEST.nwctxt` bar 27/28 right-hand area:

- a chord at `x=12761.92` had stacked accidentals starting at `12717.27` and
  overlapping the preceding chord (`x=12725.08`);
- rests/accidental chords had the same overhang intrusion.

# What changed

- Added `PositionedMusicalElement.getLeftOverhang(viewerMode, zoom)`, derived
  from laid-out item positions and accidental offsets
  (`solverExtraNoteSpace + min(positionX, accidentalOffset)`), while keeping the
  element anchor at the notehead column for cross-staff alignment.
- Included the left overhang in:
  - `MusicalEventsConstraintMinDistance` right-event overhang;
  - `TimeSlicesConstraintLayout.leftOverhang` (inter-slice spacing).
- Added `TestPositionedElementSpacing` covering rest -> sharp note,
  same-slice dynamic -> accidental chord, and previous chord -> stacked
  accidental chord.
- Updated `architecture/layout-engine.md`,
  `architecture/rendering-pipeline.md`, and `architecture/package-map.md`.
- No layout anchor/alignment semantics changed beyond reserving the required
  left space.

# Verification

- `mvn -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestPositionedElementSpacing test` -> 3 tests, 0 failures.
- Full `Symphoman-0-TEST.nwctxt` staff 0/1 consecutive-element check -> 0
  accidental/rest/chord spacing violations.
- `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 419 tests, 0 failures, 0 errors.
- `./bin/export_doc.sh` succeeded.
