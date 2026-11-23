---
type: Log
title: "2026-08-10 — Better accidental computation: avoid noteheads"
description: "The previous ChordLayout implementation (2026-07-12) had a limitation: when accidentals appeared on notes that were a second apart (voicing threshold), the noteheads could collide with their accidentals. "
---


# Problem
The previous ChordLayout implementation (2026-07-12) had a limitation: when
accidentals appeared on notes that were a second apart (voicing threshold),
the noteheads could collide with their accidentals. The static API also made
it difficult to propagate extra note spacing from the parser through to the GUI.

# Decision
Refactored `ChordLayout` from a static utility method to an instance-based API
that returns both stem position and side accidental space. This allows:

1. **Pre-setting positions before accidental computation** — notehead positions
   are established first (step 1: voicing), then used to compute accidental
   offsets (steps 2-3), preventing notehead/accidental collisions.

2. **Voicing alternation detection** — when a run of seconds triggers alternating
   placement (L-R-L-R pattern), the stem X is adjusted by subtracting one
   notehead width to account for the alternating offset pattern.

3. **Extra note space propagation** — the `extraNoteSpace` value from the parser
   (already propagated to `PositionedMusicalElement` in 3eddb8c) is now passed
   through `PositionedMusicalElementConstraintsSolver` and used to compute a
   `solverExtraNoteSpace` that offsets all drawing operations in
   `PositionedMusicalElement`.

4. **Accidental column computation improvement** — `computeAccidentalColumns` now
   accepts `colWidth` and `zoom` parameters, and handles the case where notes
   with accidentals are a second apart by accounting for the notehead X spacing
   in the column calculation.

# API Change
```java
// Before (static method):
double stemX = ChordLayout.layout(items, noteheadWidth, zoom, up);

// After (instance with getters):
ChordLayout layout = new ChordLayout(items, noteheadWidth, zoom, up);
double stemX = layout.getStemX();
double sideAccSpace = layout.getSideAccSpace();
```

# New fields in ChordLayout
- `private final double stemX` — cached result, stem X position
- `private final double sideAccSpace` — cached result, side accidental space

# New fields in PositionedMusicalElementConstraintsSolver
- `private final double extraNoteSpace` — from parser, used to compute solver extra space

# New fields in PositionedMusicalElement
- `private double solverStemUpX` — renamed from `stemUpX`
- `private double solverStemDownX` — renamed from `stemDownX`
- `private double solverExtraNoteSpace` — extra space computed by the solver

All drawing in `PositionedMusicalElement` (ledgers, noteheads, stems, rests,
debug text) is now offset by `solverExtraNoteSpace`, ensuring consistent
spacing across the entire chord.

# Test updates
`TestChordLayout.java` updated to use the new instance-based API:
- Changed all `ChordLayout.layout(...)` calls to `new ChordLayout(..., true/false)`
- Updated assertions for `testStemXFromAllItemsStemUp` — stem X now accounts
  for the alternating voicing adjustment (subtracts noteheadWidth when
  alternation occurred)
- Added `getStemX()` calls to retrieve results from the layout instance

# Files changed
- `ChordLayout.java` — refactored to instance-based API with improved accidental
  column computation and voicing alternation detection
- `PositionedMusicalElementConstraintsSolver.java` — updated to use new API
  and compute extra note space
- `PositionedMusicalElement.java` — updated field names, propagate extra note
  space to all drawing operations
- `TestChordLayout.java` — updated to use new API and adjust expectations


---
