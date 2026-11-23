---
type: Log
title: "2026-08-29 — Optical-center whole noteheads"
description: "Whole noteheads (noteheadWhole) are wider than black/half heads in Bravura. "
---


# Problem
Whole noteheads (`noteheadWhole`) are wider than black/half heads in Bravura. `ChordLayout` left-aligns every head using a single `noteheadWidth`. A whole next to a quarter in the same chord or layered staff looks right-shifted.

# Root cause
`PositionedMusicalElementConstraintsSolver` used the first `NoteHeadItem`'s glyph width for `noteheadWidthOf`, making whole heads sit further right than adjacent quarter heads when `GroupPosition` aligns their event left edges.

# Fix
- `NoteHeadItem.getReferenceNoteheadWidth(zoom)` → always Bravura `noteheadHalfFilled` width.
- `PositionedMusicalElementConstraintsSolver` passes reference width to `ChordLayout`, not first-head width.
- `ChordLayout`: after voicing + accidental space, WHOLE-only shift: `position += (referenceWidth - getNoteheadWidth(zoom)) / 2`. Stem X computed only from stemmed heads.
- All-whole chords get the same optical shift; accidentals stay on the column, not the oval.

# Files changed
- `NoteHeadItem.java` — `getReferenceNoteheadWidth`, `hasStem()` unchanged
- `PositionedMusicalElementConstraintsSolver.java` — reference width, stem X from all items
- `ChordLayout.java` — optical shift, stemless skip
- `TestChordLayout.java` — whole/mixed cases

# Verification
All 36 tests pass. Manual: layered whole over quarter at same beat → ovals centered.

---
