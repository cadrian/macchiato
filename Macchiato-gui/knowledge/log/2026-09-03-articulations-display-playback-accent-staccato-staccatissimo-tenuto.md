---
type: Log
title: "2026-09-03 — Articulations: display + playback (accent, staccato, staccatissimo, tenuto)"
description: "Articulations were parsed into SoundingElement's articulation set (Dur:8th,Staccato form via parseDurationSpecials, and Opts: forms) but were dead model data: nothing drew them, nothing played them. "
---


# Problem
Articulations were parsed into `SoundingElement`'s articulation set (`Dur:8th,Staccato` form via `parseDurationSpecials`, and `Opts:` forms) but were dead model data: nothing drew them, nothing played them. (`Articulation.SLUR` had already been diverted to the slur flag on 2026-09-02.)

# Model
- `SoundingElement.getArticulations()` added (unmodifiable set).

# Rendering
- New `gui/editor/element/ArticulationItem.java`: pure logic, no drawing — drawable set (GRACE and SLUR excluded; grace-note rendering is deferred), Gould stacking order from the notehead outward (staccato, staccatissimo, tenuto, accent), SMuFL glyph names (`articStaccatoAbove/Below`, `articTenutoAbove/Below`, `articStaccatissimoAbove/Below`, `articAccentAbove/Below` — all confirmed present in the Bravura metadata), and the side rule `isAbove(stemUp, stemDown, furthestPosition)`: opposite the stem; two-stem chords get above; stemless whole notes use the pitch rule (note below middle line → above, else below — same rule as `SlurTieArc.computeAbove`).
- `PositionedMusicalElement`: new `setArticulations(...)` (stores the pre-filtered drawable list) and `drawArticulations`, called from `draw` after the stems. With a stem, glyphs are centered on the stem tip, one staff space beyond it; stemless glyphs are centered on the notehead. Multiple articulations stack outward half a staff space apart. Chords draw one glyph set (NWC semantics: articulation is per chord).
- `NoteEditorBuider.visitNote`/`visitChord` wire `getArticulations()` into the positioned element.

# MIDI playback (`ScorePlayerVisitor`)
- New `soundingLength(element, duration)` replacing the inline 3/4 computations (notes, chords, chord Dur2): slur or tenuto → full value; staccatissimo → 1/4; staccato → 1/2; default 3/4. Slur wins over tenuto; staccatissimo wins over staccato. Minimum sounding length 1 tick.
- Accent: note-on velocity × 5/4, capped at 127 (`getVelocity(accented)`; accent flag threaded through `playNote`/`addNoteOn`/`addNoteOnOff`). Tie-chain continuations keep the chain-start velocity.
- GRACE: deferred (time-stealing playback is a separate future feature).

# Files changed
- `nwc/model/SoundingElement.java` (getter)
- `gui/editor/element/ArticulationItem.java` (new, testable logic)
- `gui/editor/element/PositionedMusicalElement.java` (field, setter, drawArticulations, flagCount helper)
- `gui/editor/NoteEditorBuider.java` (wiring, note + chord)
- `midi/player/ScorePlayerVisitor.java` (soundingLength, accent velocity)
- Tests: `nwc/parser/TestArticulationParsing.java` (Dur: form, notes + chords), `gui/editor/element/TestArticulationItem.java` (stacking order, glyph names, side rules, GRACE/SLUR filtering), `midi/player/TestScorePlayerVisitor.java` (staccato 1/2, staccatissimo 1/4, tenuto full, slur-beats-staccato, accent 64→80 and cap at 127)

# Known limitations / future work
- No collision avoidance yet (slurs on the same side, dots, ledger lines) — pre-existing limitation, now more likely to bite.
- Grace notes: neither rendered nor played specially; deferred.
- Staccato/staccatissimo/tenuto/accent factors are fixed constants; user-configurable fine-tuning (per notes.org "MIDI export fine-tuning") is planned for later. Values are our own choice, not reverse-engineered NWC defaults (NWC has no such fine-tuning either, per user).

# Verification
`mvn -pl Macchiato-gui test`: 154 tests, 0 failures (13 new).

# Follow-up (same day): parse failure on real file — Marcato added
User reported `halloween2023-d01.nwctxt` failed to open: `|Note|Dur:16th,Slur,Marcato|Pos:4` → `Invalid value` at NwcModelBuilder.parseDurationSpecials. Root cause: `Marcato` was missing from the `Articulation` enum, so any NWC file using it died at parse time.

Fix (after auditing all `Dur:` specials used by that file — no other gaps):
- `Articulation`: new `MARCATO("Marcato")`.
- Rendering: `articMarcatoAbove/Below` glyphs (confirmed in Bravura), last (outermost) in the Gould stacking order.
- Playback: accent boolean replaced by a velocity factor (`velocityFactor`: accent 125%, marcato 150% — marcato wins if both are present), still capped at 127. Marcato does not change the sounding length (keeps the default 3/4 rule).

Tests updated/added: marcato parsing, glyph names, stacking order, velocity 64 → 96; verified with a headless parse of the real file (`OK staffs=5`). `mvn -pl Macchiato-gui test`: 156 tests, 0 failures.

# Follow-up 2 (same day): articulation placement moved to the note head
User feedback: articulations rendered at the stem tip look wrong; they should sit near the note HEAD. `drawArticulations` no longer uses the stem tip anchor: the glyphs are placed about one and a half staff spaces beyond the extreme notehead toward the articulation side (the highest notehead when above, the lowest when below), centered on that notehead — same anchor for stemmed and stemless notes, chords included. `flagCount`/`noteheadCenterX` helpers removed, replaced by `extremeNoteheadCenterX`. Tests unchanged (placement is pixel logic, not unit-tested): `mvn -pl Macchiato-gui test` => 156 tests, 0 failures.

# Follow-up 3 (same day): articulation side was inverted — colliding with the stem
User feedback: with the note-head anchor, articulations landed on the stem's own side (stem up → glyph above the note head, in the stem's path). Root cause: `ArticulationItem.isAbove` returned true for stem-up — inverted. Fixed to the standard rule: stem up → articulation below the note head, stem down → above; two-stem chords → above; stemless unchanged (pitch rule). Side test updated. `mvn -pl Macchiato-gui test` => 156 tests, 0 failures.

---
