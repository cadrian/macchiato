---
type: Log
title: "2026-07-12 — Chord notehead & accidental placement"
description: "Reference: standard engraving (Gould-style conventions, not NWC parity). "
---


# Scope (confirmed with user)
Reference: **standard engraving** (Gould-style conventions, not NWC
parity). Priority: **usable over pixel-perfect** (consistent with
earlier rounds). All four placement bugs in scope; ledger lines folded
in (see below).

# Root cause
Chord placement is computed **per-notehead independently**, but the four
problems are inherently *coordinated* across noteheads — no per-item
computation can solve them:

- `NoteHeadItem.position` (notehead X offset) is **never set** → always
  0 → all noteheads stacked at one X. (The "Known limitations" item
  above.)
- `accidentalOffset` is set per-notehead to *its own* accidental width
  (`PositionedMusicalElementConstraintAccidental`) → noteheads with and
  without accidentals misalign within a chord.
- No accidental **stacking**: colliding accidentals (≤ a third apart)
  overlap at the same X.
- `stemUpX`/`stemDownX` read from `items.get(0)` only
  (`PositionedMusicalElementConstraintsSolver:82-83,94-95`) → wrong once
  noteheads split sides.

# Ledger lines (folded in, found during design)
`NoteHeadItem.draw()` draws a `legerLine` glyph per notehead at the
*unadjusted* `posx = x`. Three issues:

1. **X tracking breaks under the new data model** — once `position`
   shifts a notehead, the ledger would detach. Mandatory to fix.
2. **No span across split noteheads** — a chord with a second draws two
   broken short ledgers instead of one continuous line.
3. **Size is glyph-fixed** — the `legerLine` glyph width is whatever
   Bravura ships, unrelated to the actual notehead width. Standard
   engraving: a ledger extends ~half a notehead-width beyond the
   notehead on each side. (The Y math, `pos+3`/`pos+5`, is correct.)

# Decision: one deterministic chord-layout pass (Approach B)
The placement problems are coordinated-by-nature, and an iterative
solver risks the oscillation/hang class that bit this codebase earlier
(the accidental constraint currently converges trivially in 1 pass only
because it's independent; coordinating across items while staying
monotone is fiddly). Decision: a **single deterministic pass** that sees
the whole chord at once. Stem-direction partitioning stays in the
solver; the per-item accidental constraint is removed.

# Data model change (`NoteHeadItem`)
Keep the two existing fields, **redefine their semantics** (contained to
this class):

| field | old meaning | new meaning |
|---|---|---|
| `position` | unused (always 0) | **notehead X** — absolute offset from the element's `x` (includes voicing side + shared accidental space) |
| `accidentalOffset` | gap to accidental (shifts notehead right) | **accidental X** — absolute offset from `x` where the accidental glyph is drawn (per notehead; meaningful only if `hasAccidental`) |

Invariant: `accidentalOffset + accidentalWidth <= position`.

Update in `NoteHeadItem`: `draw()` (notehead at `x + position`,
accidental at `x + accidentalOffset`, no ledger — moved out),
`getWidth()`, `getStemPositionX()`, `getNotePositionX()`.
`AbstractPositionedMusicalItem.drawExtraGlyphs` already uses `position`
— now correct.

# The deterministic layout (new `ChordLayout`, one-shot)
Runs after stem-direction partitioning, **per stem side**
(`itemsUp` / `itemsDown`), in 4 steps:

**1. Voicing (seconds).** Sort the side's noteheads by pitch. Group runs
where consecutive `|ΔPos| == 1` (a second). Within a group, **alternate
sides**, the lowest placed **opposite the stem** — i.e. the **upper
note of a second sits on the stem side** (standard engraving / Gould;
confirmed with user). Net offsets within a 2-note second group:
- Stem up (stem on right): lower at `0`, upper at `+noteheadW`.
- Stem down (stem on left): lower at `+noteheadW`, upper at `0`.
- Clusters of 3+ alternate L-R-L-R continuing the pattern.
- Isolated notes (≥ a third from neighbors): offset `0`.

**2. Accidental stacking.** Of the side's noteheads, take those with
accidentals, sorted bottom-up. Walk upward; when one is within
`≤ ACCIDENTAL_COLLIDE_THRESHOLD` position-steps (a third or less,
default `2`) of the previous, push it one **column further left**;
otherwise reset to column 0. `maxCol` = deepest column reached. Column
width = `max(accidentalWidth) + zoom/10` (uniform; right-edge-aligned
glyphs within a column).

**3. Per-notehead assignment.**
- `sideAccSpace = (maxCol+1) * colWidth` if any accidentals on the
  side, else `0`.
- Each notehead: `position = voicingOffset + sideAccSpace`.
- Each accidental: right edge aligned at
  `noteheadLeftEdge − zoom/10 − column * colWidth`;
  `accidentalOffset = thatRightEdge − thisAccidentalWidth`.

→ All noteheads on a side share `sideAccSpace` → **vertically
aligned**; colliding accidentals **step left**.

**4. Stem X (from all laid-out noteheads, not `items.get(0)`):**
- `stemUpX   = max(position + noteheadW)` over `itemsUp`
- `stemDownX = min(position)` over `itemsDown`

# Ledger lines — moved to element level, drawn as rectangles
`PositionedMusicalElement.draw()` computes, for the whole chord, the
ledger Y values needed (union of every notehead with `|Pos| > 4`, even
Y's only: `-6,-8,...` below, `6,8,...` above). For each ledger Y, one
filled **rectangle** spanning the **union of the laid-out notehead X's**
(`min(position)` to `max(position + noteheadW)`) plus an **extension**
of `noteheadW / 2` on each side, thickness from the
`legerLineThickness` engraving default (`0.16` fallback — matches the
existing `stemThickness`/`beamThickness` convention). Same idiom as the
filled rectangles already used for stems/beams.

Noteheads no longer draw their own ledgers
(`AbstractPositionedMusicalItem.ledgerLineGlyphs` / the per-item loop in
`NoteHeadItem.draw()` removed).

# File changes
1. **`NoteHeadItem.java`** — field semantics + `draw`/`getWidth`/
   `getStemPositionX`/`getNotePositionX` formulas; ledger loop removed.
2. **`AbstractPositionedMusicalItem.java`** — remove
   `ledgerLineGlyphs` (no longer drawn per-item).
3. **`ChordLayout.java`** (new, `editor/element` package) — the
   algorithm above. Takes partitioned items + zoom; sets each item's
   `position`/`accidentalOffset`, returns `stemUpX`/`stemDownX`.
4. **`PositionedMusicalElementConstraintsSolver.java`** — keep
   partitioning (detector/dispatcher); after partition, call
   `ChordLayout`; compute `stemUpX`/`stemDownX` from all items.
   `solve()` returns `false` (no iteration).
5. **Delete** `PositionedMusicalElementConstraintAccidental.java`.
6. **`PositionedMusicalElement.refreshLayout()`** — `while(solver.solve())`
   loop exits immediately; left structurally (harmless).
7. **`PositionedMusicalElement.draw()`** — add the element-level ledger
   rectangle pass before/after drawing items.

# Single-note preservation
N=1: no seconds, no stacking →
`sideAccSpace = hasAccidental ? accWidth + gap : 0`,
`position = sideAccSpace` — matches today's `accidentalOffset` exactly;
`stemUpX = position + noteheadW`, `stemDownX = position` — identical to
current. No regression for the `visitNote` path. Ledger: one rectangle
per ledger Y, spanning `position` to `position + noteheadW + extension`
— visually equivalent to the single `legerLine` glyph, sized to the
notehead.

# Tunable constants (defaults, "usable over perfect")
- `VOICING_SECOND_THRESHOLD = 1` (certain: `|ΔPos| == 1`)
- `ACCIDENTAL_COLLIDE_THRESHOLD = 2` (a third or less → offset; tunable)
- `baseGap = zoom/10` (matches existing convention)
- `ledgerExtension = noteheadW / 2` (half a notehead each side)
- `legerLineThickness` default `0.16` (matches stem/beam convention)

# Out of scope
Two-voice chords (`Pos2`/`Dur2`), cross-staff accidental collisions,
pixel tuning against NWC, `RestItem` ledger handling (rests use a
different path — `RestItem.draw()` lines 77-87 — unchanged).

# Implemented (plan: docs/superpowers/plans/2026-07-12-chord-placement.md)
All four scope items + ledger lines, per the design above. Files touched:
`NoteHeadItem.java` (field semantics, `getNoteheadWidth`, ledger loop
removed), `AbstractPositionedMusicalItem.java` (`ledgerLineGlyphs`
removed), `ChordLayout.java` (new), `PositionedMusicalElementConstraintsSolver.java`
(deterministic layout, `solve()` no-op, stem-X from all items),
`PositionedMusicalElementConstraintAccidental.java` (deleted),
`PositionedMusicalElement.java` (element-level ledger rectangles),
`RestItem.java` (own `ledgerLineGlyphs` field). New tests:
`TestNoteHeadItem`, `TestChordLayout`,
`TestPositionedMusicalElementConstraintsSolver`.

Awaiting visual confirmation against a chord-containing test file before
closing.

---
