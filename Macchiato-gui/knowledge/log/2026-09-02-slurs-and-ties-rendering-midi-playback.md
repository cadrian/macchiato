---
type: Log
title: "2026-09-02 — Slurs and ties: rendering + MIDI playback"
description: "Slurs and ties were fully parsed (NwcModelBuilder.parseNoteOptions: Opts:Slur=.../Opts:Tie=... "
---


# Problem
Slurs and ties were fully parsed (`NwcModelBuilder.parseNoteOptions`: `Opts:Slur=...`/`Opts:Tie=...` → `SlurDirection`/`TieDirection`; per-pitch `^` markers → `SoundingElement.setTie(index, true)`, chords' second stem → `Chord.setTie2`) but were dead ends: the GUI builder never read them, nothing drew arcs, and the MIDI player played every note at full written duration.

# Model
- `SoundingElement`: new `boolean slur` / `boolean tie` presence flags (the existing `SlurDirection`/`TieDirection` fields could not distinguish "AUTO" from "absent"). Parser sets them in the `Opts` `Slur`/`Tie` cases.

# Rendering
- New `gui/editor/element/SlurTieArc.java`: one arc between a source element and the next sounding element. Holds type (SLUR/TIE), forced direction, the source's effective stem direction (null for whole notes), the source's furthest staff position, and the tied staff positions (null = all positions, for `Opts:Tie`).
- `NoteEditorBuider` links arcs while visiting staves: a source note/chord carrying a slur or tie gets an outgoing arc, the next sounding element gets the matching incoming arc. Rests and multi-rest bars break the chain (no slur/tie across a rest). Non-sounding elements (bars, clefs) do not.
- `PositionedMusicalElement.draw` now ends with `drawSlurTies`: the source element registers its notehead anchors in the `ScoreDrawContext` (same deferred-draw mechanism as beams), the target element retrieves them and draws the curves. If the source was culled from the current draw pass, the arc is skipped (same fragility as beams under clip culling — accepted for v1).
- Direction rules (Gould, *Behind Bars*): forced direction always wins; otherwise the arc is on the side opposite the effective stem (beamed groups use the group stem direction, so the arc lands outside the beam); stemless notes (wholes) use the pitch rule — at/above the middle line → arc below, below → above. Logic lives in the testable `SlurTieArc.computeAbove`.
- Geometry: quadratic Bézier (`QuadCurve2D`), stroked with `slurThickness` × pixels-per-staff-space. Ties are flatter (height 0.5 staff space) than slurs (1.0). Endpoints are inset a quarter notehead width from the notehead centers, offset 0.75 staff space toward the arc side. Slurs anchor at the extreme notehead toward the arc side; per-pitch ties pair noteheads of equal staff position; when every source notehead ties to a matching target notehead, a single arc spans the outer noteheads.

# MIDI playback (`ScorePlayerVisitor`)
- NWC semantics implemented (user-confirmed): standard notes play at **3/4 of their written value** (was: full duration for `|Note|`, a fixed thirty-secondth gap for `|Chord|` — both replaced by the 3/4 rule); notes carrying a slur play at **full value** (the chain-ending note is unslurred, hence shortened); the last note of a slur group therefore plays 3/4.
- Ties merge: a tied pitch emits one note-on and one note-off at the merged chain end (no re-trigger). Per pitch, keyed by MIDI note, so chord partial ties work. Tie chains broken by an element that doesn't contain the pitch (rest, different pitch) end at the source's own end (`finalizeOrphanTies`, called after each sounding element with the element's start time). Chains still open at staff end are closed by `finalizeTies()`, called by `PlayerSequencerImpl` after each staff loop.

# Files changed
- `nwc/model/SoundingElement.java` (slur/tie flags)
- `nwc/parser/NwcModelBuilder.java` (set the flags)
- `gui/editor/element/SlurTieArc.java` (new)
- `gui/editor/element/PositionedMusicalElement.java` (anchor computation + arc drawing)
- `gui/editor/NoteEditorBuider.java` (arc linking, chain resets)
- `midi/player/ScorePlayerVisitor.java` (3/4 rule, slur full value, tie merging)
- `midi/player/PlayerSequencerImpl.java` (`finalizeTies` per staff)
- Tests: `gui/editor/element/TestSlurTieArc.java` (direction rules), `midi/player/TestScorePlayerVisitor.java` (3/4 duration, slur full value, tie merge, broken tie)

# Known limitations / future work
- Arcs skipped when the source element is outside the paint clip (inherited from the beam deferred-draw mechanism).
- No collision avoidance yet (articulations, dots, ledger lines); no cross-system tie stubs; slur curve is a single quadratic Bézier, not a cubic with thickness variation.
- Muted notes still don't advance the timestamp in the player (pre-existing behavior, unchanged).

# Verification
`mvn -pl Macchiato-gui test`: 134 tests, 0 failures (4 new player tests, 3 new direction-rule tests).

# Follow-up (same day): tapered arcs instead of stroked curves
First version drew the arc as a `BasicStroke` of `slurThickness` (fallback 0.5 staff space) — uniformly far too thick. Fixed by reading the real Bravura metrics (`bravura_metadata.json`: `slurMidpointThickness` 0.22, `slurEndpointThickness` 0.1 staff spaces) and drawing a filled tapered shape: two quadratic curves sharing their endpoints (outer apex = height + thickness/2, inner apex = height − thickness/2), pinched at the ends, thickest at the middle — the way engraved fonts and LilyPond render slurs. Verified: `mvn -pl Macchiato-gui test` => 134 tests, 0 failures.

# Follow-up 2 (same day): slurs invisible on real files — two fixes
User reported no slur on `halloween2023-d01.nwctxt`. Root causes:

1. **Real NWC writes slurs in the `Dur:` field, not `Opts:`** — `|Note|Dur:16th,Slur|Pos:3`. The parser routed that to `Articulation.SLUR`, which nothing consumed (articulations are currently dead model data). `parseDurationSpecials` now sets `SoundingElement.setSlur(true)` for `Articulation.SLUR` instead of adding it to the (unused) articulation set. `Opts:Slur=...` still works and only carries the forced direction.

2. **Chained slurs would stack arcs** — that file has long runs of consecutive slurred 16ths; per-pair arcs (n→n+1 for every flagged note) would pile up. The builder now merges consecutive slurred notes into a single arc, from the first slurred element of the chain to the first unslurred one (NWC-like continuous slur). Chain state (`slurChainStart/Sounding/StemUp`) is reset on rests, multi-rest bars, and staff starts. Per-pitch ties stay per-pair, which is correct engraving for chained ties.

Note: the tie marker in `Pos:` is *trailing* (`Pos:0^`), per the parser's `POSITION` regex — the initial test guess `Pos:^0` was wrong.

Regression tests: `nwc/parser/TestSlurTieParsing.java` (Dur:Slur, Opts:Slur, per-pitch `Pos:0^`). Fixture gotcha: files must end with `!NoteWorthyComposer-End` plus trailing newline or the parser rejects them. Verified: `mvn -pl Macchiato-gui test` => 137 tests, 0 failures.

# Follow-up 3 (same day): long slurs culled away — arcs now layout-driven
Chain arcs spanning bars (e.g. halloween2023-d01 staff 1, bars 5-7) were invisible when the slur's source note was outside the paint clip: `StaffEditor.drawContent` culls off-clip elements, and the deferred `ScoreDrawContext` anchor registration then never happened, so the target element skipped the arc (the known limitation from the first version, now biting for real).

Fix: slur/tie arcs no longer use the deferred sdc mechanism at all. The target element computes the staff layout origin from its own draw position (`originX = x - getPosition()`) and derives the source's absolute X directly from the source element's layout position (`originX + source.getPosition()`), refreshing the source's item layout itself. The arc renders regardless of whether the source was drawn in the pass; the `Graphics` clip still limits what is painted. The outgoing-arc attachment on the source element is kept for linkage/debug only.

Remaining known limitation: the arc is drawn while drawing the *target* element — if the target is off-clip but the arc's middle section is visible (source visible, target past the right edge), the visible stub is not painted.

Verified: `mvn -pl Macchiato-gui test` => 137 tests, 0 failures.

# Follow-up 4 (same day): slurs still invisible — wrong pairing branch
After the layout-driven fix, slurs were *still* invisible in the GUI. Isolated with a headless element-level drawing test (`gui/editor/element/TestSlurTieDraw.java`: two `PositionedMusicalElement`s linked by a `SlurTieArc`, draw the target into a `BufferedImage`, count pixels). Debug output showed `sourceAnchors=1 targetAnchors=1` yet no arc drawn: the anchor-pairing fallback paired source and target anchors by *equal staff pitch* — correct for ties, nonsense for slurs (the slur's extreme noteheads almost always differ in pitch), so `drawArc` was never called. Real slur chains never matched, hence nothing anywhere.

Fix in `PositionedMusicalElement.drawSlurTies`: SLUR arcs draw one arc between the extreme anchors unconditionally; the all-positions outer-notehead shortcut and the per-pitch pairing remain TIE-only.

Also removed: a first attempt at a ScoreEditor-level rendering test (headless layout crashes on `staffHeader` NPE — `ScoreEditor.addNotify` needs Swing peers; the temporary `ScoreEditor.getStaffEditor()` accessor added for it went away with it). The element-level test covers draw + linkage and is the right altitude.

Verified: `mvn -pl Macchiato-gui test` => 138 tests, 0 failures.

# Follow-up 5 (same day): slurs collided with accidentals of intervening notes
User report (bars 6-7, staff 1): the slur grazed the accidentals of the notes it spans. The arc geometry only considered its two endpoint noteheads, so intervening higher noteheads with sharps were crossed.

Fix — chain-aware geometry:
- `SlurTieArc` now carries the full list of spanned elements (`chainElements`; the builder collects them during slur-chain tracking; ties get `[source, target]`).
- At draw time, `computeChainConstraints` produces one clearance constraint per chain notehead: `(x, limitY)` with an allowance of 2.25 staff spaces from the notehead center (notehead + accidental + margin).
- `drawArc` solves the quadratic control point of the *inner* arc boundary exactly: for each constraint, `y(t) = (1-t)^2 y1 + 2t(1-t) ctrl + t^2 y2 <= limit` gives an upper bound on `ctrl`; the tightest bound wins over the geometric default. Constraints within 10% of either endpoint are ignored — the arc is pinched to its noteheads there (which carry the 0.75-space endpoint clearance) and the formula degenerates (`2t(1-t) -> 0`; the first single-limit attempt flung the arc off-screen with a near-endpoint constraint).

Note: chain constraints use the element x, not the notehead center — half a notehead of slack, well within the 0.25-space margin.

Regression test: `TestSlurTieDraw.slurClearsMiddleNoteheadAccidentals` — a chain of three elements whose middle notehead carries a sharp; asserts zero arc pixels in the notehead+accidental zone. (First version of the test scanned the wrong x window: the arc x-space origin is `x - getPosition()`, so a chain element at layout position 500 draws at origin+500 — caught via debug logging of the actual constraint x.)

Verified: `mvn -pl Macchiato-gui test` => 139 tests, 0 failures.

# Follow-up 6 (same day): subtler clearance + partially visible arcs
Two user reports after the constraint solver landed:

1. **Arcs too pronounced without accidentals** (staff 3, bar 5, C-A slur). The uniform 2.25-space allowance was sized for sharps; plain noteheads forced the same lift. `computeChainConstraints` now uses a per-notehead allowance: 0.75 staff space (half notehead + margin) without accidental, 1.75 with — so accidental-free chains keep the gentle default curve, matching the equivalent slur between bars 5-6.

2. **Arc vanished when not fully visible.** The arc is drawn by its *target* element, and culling skipped the target as soon as it was outside the clip — killing the whole arc even when most of it was visible. `PlayHighlight.cullingGroupSpan` now includes the source position of every incoming `SlurTieArc`, so the target is drawn whenever any part of the arc intersects the clip; the `Graphics` clip does the actual trimming.

Verified: `mvn -pl Macchiato-gui test` => 139 tests, 0 failures.

# Follow-up 7 (same day): slur kept the play-highlight color after playback passed it
The arc is painted in the *target* element's color, but the play-highlight dirty rect (`PlayHighlight.elementOrGroupSpan`) only covered the element and its beam/tuplet groups — the arc tail reaching back to its source (possibly bars away) was never repainted when the target flipped out of the playing state, leaving it stuck in the highlight color.

Fix: `elementOrGroupSpan` now also extends to the source position of every incoming `SlurTieArc` (mirroring the culling-span fix), so a playing-state flip repaints the full arc extent.

Verified: `mvn -pl Macchiato-gui test` => 139 tests, 0 failures.
