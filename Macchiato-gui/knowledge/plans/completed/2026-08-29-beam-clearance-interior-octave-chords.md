---
type: Plan
title: "Beam clearance for interior octave chords (sol-score bars 36 & 40)"
description: "Goal: Beamed groups must not draw the beam through an interior chord’s outer notehead. "
---


# 1. Context

**Goal:** Beamed groups must not draw the beam through an interior chord’s outer notehead. In `sol-score.nwctxt` Right Hand **bar 36** and **bar 40**, the beam sits too low: the upper octave head (`Pos:12`) is painted **behind** the beam.

**Why now:** User report on a real score. Same geometry appears in nearby bars (33–35, 37); the fix is group-level and covers them without extra scope.

**Source of truth for the bars** (`/Macchiato-gui/tmp/sol-score.nwctxt`, Right Hand):

Bar 36 (and bar 40 first half) — stem **up**, 8ths:

```
Note  Pos:5        Beam=First
Chord Pos:5,12     Beam
Note  Pos:5        Beam
Note  Pos:5        Beam=End
```

NWC staff: Pos 0 = middle line; Pos:5 and Pos:12 are an octave.

**Root cause (confirmed by code, not a guess):**

`PositionedMusicalElement.draw()` computes each stem independently:

- Up: tip = `maxY + stemLength` (`DEFAULT_STEM_LENGTH = 7` half-spaces, or NWC `StemLength`).
- Chord `5,12`: tip ~ 7 past **12**. Single `Pos:5`: tip ~ 7 past **5** (= staff pos **12**).

Then `straightenBeamPositions` (up, default stems, first/last both Pos:5) sets **slope = 0** from noteheads and:

```
adjustedY1 = first.posy1 + slope * dx
```

Every stem tip is overwritten to **the first note’s tip**. First tip **is** staff pos 12 — the interior octave’s upper head. `drawBeams` uses `posy1` as the beam. Noteheads are painted **before** stems/beams (`draw()`), so the head is behind the beam.

Z-order is not the fix: a beam through a head still looks wrong with the head on top. Raise the beam.

**Not this task:** optical-center wholes (previous plan, archived), bar-centering, `ScoreLayout`/`TimeSlice`, extraNoteSpace, secondary-beam extra clearance, beam-on-staff-line snapping, StemLength semantics.

---

# 2. Design decisions

| Decision | Choice | Why |
|---|---|---|
| Product rule | Beam line must **clear every note’s required stem tip** (outer envelope). Interior extremes **push the beam out**, they do not change slope. | Matches Gould/NWC: slope from first/last (existing rules); interior notes only lengthen stems. Bar 36 must stay **flat and higher**, not a mountain over the octave. |
| Slope | **Keep** current `straightenBeamPositions` slope (non-default first/last, middle non-default, opposite-sign flatten, **one-staff-space cap**). Run **envelope after** slope. | User did not report slope bugs. Comments at `PositionedMusicalElement.java:605-610` already encode NWC slope. |
| Required tip | Each note’s **original** `posy1` (up) / `posy0` (down) **before** straighten. | Already includes default vs explicit `StemLength`, flag extra length, chord `minY`/`maxY`. Do not re-derive from positions. |
| Intercept | Up: `intercept = min_i (required_i − slope·(x_i−x0))` (smaller pixel Y = higher). Down: `max_i`. Then `lineY_i = intercept + slope·(x_i−x0)`. | Parallel to chosen slope; only ever **lengthens** stems; never pulls the beam into heads. |
| Down `beamWidth` | Keep `adjustedY0 = lineY − beamWidth`. Up: `adjustedY1 = lineY` (beam hangs down from tip). | Existing thickness convention; do not invent a new one. |
| Notehead ends | Up: keep original `posy0` (lowest head). Down: keep original `posy1` (highest head). | Chord stem still runs through all heads. |
| Per-note `StemLength` | Remains a **minimum** at that X (required tip). If first already clears the interior, intercept unchanged vs today. | NWC `StemLength` on a beamed note already drives slope when first/last; envelope must not ignore it. |
| Secondary beams | **No change.** 8ths only in bars 36/40 (`maxBeams = 1`). Extra 16th clearance = later if reported. | YAGNI. |
| Z-order | **Do not** reorder paint. | Clearance, not painter’s algorithm. |
| Extraction | Package-private **static** `straightenBeamPositions(list, beamWidth, up, pixelsPerStaffSpace)` on `PositionedMusicalElement`; instance method delegates. `BeamPosition` package-private. | Tests in the same package (`gui.editor.element`) without Swing/font. No new production type unless the method grows. |
| `tmp/sol-score.nwctxt` | Manual visual only. **No** e2e load of the 5-staff file. | Too heavy; geometry is unit-testable. |

**Rejected:** averaging stem tips; slope from the interior octave; increasing `DEFAULT_STEM_LENGTH`; drawing noteheads after the beam; padding intercept by extra staff spaces beyond required tips.

---

# 3. Architecture

**Data flow (draw path, only the straighten step changes):**

```
PositionedMusicalElement.draw
  draw noteheads (itemsUp/Down)
  per side: minY/maxY → drawStem
    if beamGroup:
      collect BeamPosition {posx, posy0, posy1, n, isDefaultStem}
      when group complete:
        straightenBeamPositions  ← slope (unchanged) THEN envelope intercept (NEW)
        fill stem rectangles from adjusted tips to notehead ends
        drawBeams (primary + secondary; uses adjusted tips)
```

**Boundaries:**

- `PositionedMusicalElement` — owns beam geometry. **Only file that changes** in main.
- `NoteEditorBuider` / `analyzeBeamGroups` — stem **direction** only. Unchanged.
- `ChordLayout` / `PositionedMusicalElementConstraintsSolver` — X voicing. Unchanged.
- `MusicalEventsConstraintsSolver` / `ScoreLayout` / `TimeSlice` — **no change**.
- Parser `StemLength` — already wired (`NwcModelBuilder` → `SoundingElement` → ctor). Unchanged.

---

# 4. Affected files

**Change**

| File | What |
|---|---|
| `/Macchiato-gui/src/main/java/net/cadrian/macchiato/gui/editor/element/PositionedMusicalElement.java` | `BeamPosition` → package-private. Extract static `straightenBeamPositions(...)`. After slope cap, compute intercept from all required tips; assign adjusted Y from the line. Keep down `− beamWidth`. Javadoc: envelope clears interior extremes; slope unchanged. |
| `/Macchiato-gui/src/test/java/net/cadrian/macchiato/gui/editor/element/TestBeamStraighter.java` | **New.** Geometric tests (names in §6). Same package so it can see `BeamPosition` + static method. |
| `/Macchiato-gui/design.md` | **After user validates** the implementation: dated section. Do **not** edit during coding. Then send the file (AGENTS.md). |

**Unchanged**

- `NoteEditorBuider.java`, `ChordLayout.java`, `NoteHeadItem.java`, solvers, parser, `ScoreLayout`, `TimeSlice`
- `TestChordLayout.java` / optical-center tests
- `tmp/sol-score.nwctxt` (fixture for manual check only)

---

# 5. Rules & constraints

- Design first already in this plan. Implement **only** after explicit user confirmation.
- Java 21, existing style, import not FQCN, KISS/YAGNI.
- Do not change `DEFAULT_STEM_LENGTH`, flag extra `+ 2*(flagCount-1)`, or `drawStem` y0/y1 construction.
- Do not change slope-cap (`pixelsPerStaffSpace / dx`) or non-default-stem slope branches.
- Envelope must be **monotonic out**: up intercept only decreases pixel Y; down only increases. No oscillation, no solver loop.
- Empty list → return as today. `dx == 0` → skip slope cap as today; envelope still well-defined (all x equal).
- `hasStem()` / WHOLE notes: not in beam groups. Ignore.
- Security: none. Cost: O(n) extra pass on a beam group (tiny).
- Preserve paint order (ledgers, heads, then stems/beams).
- AGENTS.md: after **validated** work, update `design.md` and send immediately.

---

# 6. BDD acceptance

Measurable goal: after straighten, every adjusted stem tip lies on one line of the **existing** slope, and that line is on the outer side of **every** original tip.

For up: `adjustedY1(i) <= originalY1(i)` (equal at the binding note).  
For down: `adjustedY0(i) + beamWidth >= originalY0(i)` (restore the current `− beamWidth` convention).

Pixel Y: smaller = higher on the staff.

**Happy — bar 36/40 pattern (flat up, interior octave)**  
GIVEN four up-stem 8ths, default stems, same `posy0`, same first/last `posy1 = T`, interior `posy1 = T - 7·k` (higher tip; k > 0)  
WHEN `straightenBeamPositions(..., beamWidth, up=true, pps)`  
THEN slope is 0  
AND all `adjustedY1` equal **`min(original posy1)`** (the interior tip)  
AND `adjustedY1 < T` (beam raised vs first-note tip)  
AND each `adjustedY0` unchanged  
Test: `testInteriorOctaveStemUp_flatBeamRaisesToExtremeTip`

**Happy — mirror, stem down**  
GIVEN four down-stems, first/last tip `T`, interior tip `T + 7·k` (lower)  
WHEN straighten down  
THEN all outer edges (`adjustedY0 + beamWidth`) equal `max(original posy0)`  
AND beam lower than first-note tip  
Test: `testInteriorOctaveStemDown_flatBeamLowersToExtremeTip`

**Happy — first already clears (StemLength on first)**  
GIVEN up, first original tip already `<=` every other original tip (longer first stem)  
WHEN straighten  
THEN intercept equals first tip (same as **today**)  
Test: `testFirstStemLonger_interceptUnchanged`

**Happy — last note is the octave (bar 37 shape)**  
GIVEN up, first/last default or mixed, last `posy1` highest  
WHEN straighten  
THEN last tip binds; first stem lengthens to the line; no head-side of last tip  
Test: `testLastNoteIsExtreme_bindsIntercept`

**Edge — sloped first/last, interior still more extreme**  
GIVEN up, first/last different `posy0` so noteheadSlope ≠ 0, interior required tip above that line  
WHEN straighten (slope from current rules, then envelope)  
THEN slope sign/cap unchanged vs a group **without** the interior note  
AND interior `adjustedY1 == originalY1` (binding)  
AND first `adjustedY1 < originalY1` (raised)  
Test: `testSlopedGroup_interiorPushesParallelNotPivot`

**Edge — slope cap still applied before envelope**  
GIVEN extreme first/last interval whose raw slope exceeds `pps/dx`  
WHEN straighten  
THEN `|slope| == pps/dx` then envelope on the **capped** line  
Test: `testSlopeCap_appliedBeforeEnvelope`

**Edge — empty**  
GIVEN empty list  
THEN returned empty (no NPE)  
Test: `testEmpty_passthrough`

**Regression — uniform group (today’s “good” beams)**  
GIVEN all notes same original tips (no interior extreme), default stems  
WHEN straighten  
THEN adjusted tips equal originals (flat at first tip) — **identical to current output**  
Test: `testUniformHeights_unchangedFromFirstTip`

**Out of scope (no test)**  
Secondary beamlets, staff-line snapping, loading `sol-score.nwctxt`, ChordLayout.

**Manual (after tests green):** open `sol-score.nwctxt` (or `/home/clawd/sol-score.nwctxt`). Bars 36 and 40: beam **above** the Pos:12 heads, stems lengthened on the Pos:5 notes. Bars 33–35, 37: no new collisions.

---

# 7. Test strategy

- **New class** `TestBeamStraighter` — feature is straighten, not `ChordLayout`. Do not add these cases to `TestChordLayout`.
- Construct `BeamPosition` with **fake pixel coordinates** (not Bravura). Example: `pps = 10`, `beamWidth = 2`, x = 0,10,20,30. For the octave case set interior `posy1` 35px above first (3.5 staff spaces). No `ApplicationContext`.
- No timeouts/retries. Pure functions.
- Package-private access: same package `net.cadrian.macchiato.gui.editor.element`.
- Do **not** start Swing or load NWC in CI for this story.
- Existing tests: none cover straighten today; no adjustments except the new file.

**Testability of the production method:** instance `straightenBeamPositions` must call the static with `EditorUtils.getPixelsPerStaffSpace(musicFont, zoom)` so tests never need a font.

---

# 8. Open questions

None. Envelope-after-existing-slope is locked by the visual (flat beam too low, not wrong slope). Implementer must **not** retune slope cap, `DEFAULT_STEM_LENGTH`, or secondary beams.

**Implementer checklist (ordered):**

1. `BeamPosition` + static `straightenBeamPositions` package-private; instance delegates.
2. After slope cap: intercept envelope; write adjusted Y; keep down `− beamWidth`.
3. `TestBeamStraighter` with names in §6.
4. Stop. Show user. Manual bars 36 & 40.
5. **Then** dated `design.md` section + send file. Do not edit `design.md` before validation.

**AGENTS.md docs-first:** undocumented gap (beam intercept ignores interior extremes). Spec appendix is the post-validation `design.md` note, not a pre-code rewrite.

**Formula to implement (up):**

```
x0 = first.posx
# slope already computed and capped
intercept = +∞
for bp in group:
  intercept = min(intercept, bp.posy1 - slope * (bp.posx - x0))
for bp in group:
  y1 = intercept + slope * (bp.posx - x0)
  y0 = bp.posy0
```

Down: `max` on `bp.posy0`; `y0 = lineY - beamWidth`; `y1 = bp.posy1`.
