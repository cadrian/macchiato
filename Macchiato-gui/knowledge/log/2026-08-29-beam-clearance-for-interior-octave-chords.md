---
type: Log
title: "2026-08-29 — Beam clearance for interior octave chords"
description: "Beam drawn through interior chord's outer notehead (sol-score bars 36, 40). "
---


# Problem
Beam drawn through interior chord's outer notehead (sol-score bars 36, 40). Stem-up 8ths: first/last tip at staff pos 5, interior chord (5+12) tip at pos 12. `straightenBeamPositions` set all tips to first's tip (pos 12) — beam sat through the octave head.

# Root cause
`straightenBeamPositions` computed slope from first/last, then set every tip to `first.posy1 + slope·dx`. Interior extremes were ignored — beam cleared only the first/last note, not the tallest interior chord.

# Fix
After slope computation and cap, compute **envelope intercept**: up = `min(posy1 − slope·(x−x0))` across all notes; down = `max(posy0 − slope·(x−x0))`. Assign adjusted Y from that line. Slope unchanged; only lengthens stems, never pulls beam into heads.

# Files changed
- `PositionedMusicalElement.java` — `BeamPosition` + static `straightenBeamPositions` package-private; envelope after slope cap
- `TestBeamStraighter.java` — 9 tests covering interior octave, sloped groups, slope cap, empty, uniform

# Verification
All 36 tests pass. Manual: bars 36, 40 → beam above Pos:12 heads, stems lengthened on Pos:5 notes.

---
