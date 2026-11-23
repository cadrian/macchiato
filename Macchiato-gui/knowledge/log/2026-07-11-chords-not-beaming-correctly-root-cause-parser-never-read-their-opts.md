---
type: Log
title: "2026-07-11 — Chords not beaming correctly (root cause: parser never read their Opts)"
description: "User reported (comparing against real NWC): \"more problems with beams. "
---


# Symptom
User reported (comparing against real NWC): "more problems with beams.
Sometimes they are not properly strung together. Some have flags and go
the other way." Confined to passages containing **chords** — single-note
beam groups render correctly.

# Wrong first hypothesis (corrected by user)
I initially guessed that NWC leaves middle beam notes unmarked, so
`NoteEditorBuider` skipped them. User corrected: a bare valueless `Beam`
in `Opts` (e.g. `Opts:Stem=Up,Beam`) means "Middle" — already handled by
`NwcModelBuilder.parseNoteOptions` at the `NwcTextString` `"Beam"` branch
(sets `BeamPosition.MIDDLE`). All beam notes *do* carry a `BeamPosition`.
That theory was wrong.

# Root cause
`NwcModelBuilder.parseChord()` never called `parseNoteOptions()`. Every
`Opts:` field on a chord line — `Beam`, `Stem`, `StemLength`, `Slur`,
`Tie`, `XNoteSpace`, `Muted` — was silently dropped. So a `|Chord|` with
`Opts:Stem=Up,Beam=First` parsed as a chord with no beam position and an
AUTO stem direction: it never entered a beam group, fell through to
individual flagged-note rendering, and picked its own per-note stem
direction — exactly "has flags and goes the other way."

Confirmed by comparing `parseNote` vs `parseChord`:
```
parseNote:  parsePosition → parseNoteOptions → parseVisibility(false)
parseChord: parsePosition → parsePosition(Pos2) → parseVisibility(true)  ← no parseNoteOptions!
```

Two more bugs found adjacent to the fix while reading the same code:

1. **`parseChord` double-parsed `Pos`.** It called
   `parseVisibility(chord, element)` (the one-arg overload, which defaults
   to `parsePosition=true`), re-parsing `Pos` into the chord a second time
   and corrupting the positions list. `parseNote` correctly uses the
   `false` overload. Fixed: `parseVisibility(chord, element, false)`.

2. **`parsePosition` had `index++` outside the for loop**, so every
   comma-separated position in a multi-position value (e.g. `Pos:-2,5`)
   inserted at index 0, reversing their order. Pre-existing (affects
   notes too, but a single position never exposed it). Fixed by moving
   `index++` inside the loop body.

# Why the drawing side needed no change
`PositionedMusicalElement` was already designed for multiple noteheads —
`items` is a list, `itemsUp`/`itemsDown` partition it, `minYup`/`maxYup`
/`minYdown`/`maxYdown` compute stem bounds across all items, and beam
accumulation is at the element (not per-item) level. A single note is
just the N=1 case. Once `visitChord` feeds it all the chord's noteheads,
the existing draw chain (`draw` → `drawStem` → beam flush) handles the
rest. The previous `visitChord` had a `// TODO For now, just display the
first note` — it created exactly one `NoteHeadItem` from
`chord.getPosition(0)` and dropped the rest.

# Implemented (user confirmed to proceed)

1. **`NwcModelBuilder.parseChord()`** — added `parseNoteOptions(element,
   chord)` between the position parsing and `parseVisibility`, and
   changed `parseVisibility(chord, element)` → `parseVisibility(chord,
   element, false)`. `Chord extends SoundingElement`, so
   `parseNoteOptions` accepts it directly.

2. **`NwcModelBuilder.parsePosition()`** — moved `index++` inside the
   for loop so multi-position values assign correct indices.

3. **`VisibleElement`** — added `getPositionCount()` (the number of
   positions/noteheads), needed by `visitChord` and the new
   `furthestPosition` helper.

4. **`NoteEditorBuider.visitChord()`** — removed the `// TODO` and the
   single-notehead fallback; now iterates `chord.getPositionCount()`
   creating one `NoteHeadItem` per position (position, accidental,
   courtesy-accidental all per-notehead). The AUTO stem-direction
   fallback now uses `furthestPosition(chord)` instead of
   `chord.getPosition(0)`, so a chord's most extreme notehead decides
   its stem direction (standard "furthest note wins" convention) —
   matching what `resolveBeamGroupStemDirection` already does for beam
   groups, now extended to the per-chord fallback too.

5. **`NoteEditorBuider.resolveBeamGroupStemDirection()`** — extracted
   the per-element "furthest notehead from the middle line" logic into a
   static `furthestPosition(SoundingElement)` helper (iterates all
   positions, not just index 0), and call it both here and in
   `visitChord`'s AUTO path. This means a chord inside a beam group now
   contributes its true most-extreme notehead to the group's shared
   direction decision, not just its first notehead.

Files touched: `NwcModelBuilder.java`, `VisibleElement.java`,
`NoteEditorBuider.java`.

# Known limitations (not addressed now)
- Adjacent noteheads a second apart (e.g. positions -2 and -3) should be
  horizontally offset per standard engraving ("voicing"); currently
  they'd overlap. No such case in the test file.
- Two-voice chords (`Pos2`/`Dur2`) are not handled by `visitChord` — it
  only reads `Pos` (the first voice). Not present in the test file.

---
