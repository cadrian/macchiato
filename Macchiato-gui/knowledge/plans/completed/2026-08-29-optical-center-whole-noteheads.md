---
type: Plan
title: "Optical-center whole noteheads (not bar-centering)"
description: "Goal: Whole noteheads (noteheadWhole) are wider than black/half heads in Bravura. "
---


# 1. Context

**Goal:** Whole noteheads (`noteheadWhole`) are wider than black/half heads in Bravura. `ChordLayout` left-aligns every head using a **single** `noteheadWidth` (first `NoteHeadItem`). A whole next to a quarter — in the **same chord** or on a **layered staff at the same TimeSlice** — looks right-shifted. Shift **only WHOLE** heads so ovals share an optical center with the black-head column.

**Why now:** Saved plan “Center Whole Notes on Chord” mixed two unrelated rules (fatal). User confirmed **A: optical notehead centering; no bar-center; no ScoreLayout/TimeSlice.**

**Background:**
- Gould (already cited in `ChordLayout.java:28-30`): stemless heads follow **stemmed voicing**; seconds offset **as if stemmed**. Do **not** average note X positions. Do **not** “center the chord.”
- SMuFL 3.8 (`aligning-noteheads-horizontally.md`): `noteheadOrigin` is for **breve/double-whole** LHS bearings only. Ordinary whole/half/black share **left-edge** registration. Whole is **wider**, so left-align looks right-shifted. Optical centering of the oval is a **glyph-width** fix, not a new origin, not bar-centering.
- Traditional **bar-centering** (Gould/Ross/LilyPond): lone whole slightly left of bar center **only** if no other duration exists in any part; modern scores generally skip. **Out of scope.**
- NWC `ExtraNoteSpacing` is already wired (`PositionedMusicalElement.refreshLayout:700-712`, solver ctor). `peon-plan/plan-request.md` is leftover extraNoteSpace work. **Ignore.**

**Not this task:** bar-centering, `ScoreLayout`, `TimeSlice`, `extraNoteSpace`, beams, breve/`noteheadOrigin`, the `MusicalEventsConstraintsSolver` TODO “align note stems.”

---

# 2. Design decisions

| Decision | Choice | Why |
|---|---|---|
| Product rule | Optical-center WHOLE ovals on the **black-head column** | User confirmed A. Fixes the visual “whole sits right of quarter.” |
| Bar-centering | **Do not implement** | Different layer (bar / `TimeSlice`). LilyPond/modern: generally unused. |
| Column unit | Always Bravura **`noteheadHalfFilled`** width at this zoom (`referenceWidth`) | All-whole layer vs quarter layer only matches if the whole chord still uses the black column, even when no black head is present. Gould seconds = “as if stemmed” → black width, not whole width. |
| Who moves | **Only** `NoteDuration.WHOLE` heads | Half ≈ black in Bravura. Stems, accidentals, black/half heads stay. |
| Formula | After voicing + `sideAccSpace`: `position += (referenceWidth - item.getNoteheadWidth(zoom)) / 2` | Negative when whole is wider. Oval center = column left + `referenceWidth/2` = black center. |
| Voicing | Unchanged algorithm; keep using **one** `noteheadWidth` argument = `referenceWidth` | Seconds still alternate 0 / `referenceWidth`. All-whole seconds: slightly tighter than whole-width offset; correct per Gould. |
| Accidentals | Compute from **unshifted** column position; do **not** add the optical delta to `accidentalOffset` | Accidental columns stay left of the **rhythmic column**, not glued to the wider oval. |
| Stem X | Compute only from `item.hasStem()` heads; all-whole: keep current column-edge formula | Wholes have no stem (`NoteHeadItem:148-149`). Must not pull `stemX` to the shifted oval edge. |
| Layered staves | **No** `GroupPosition` / `ScoreLayout` / `TimeSlice` change | Event left edge = column origin when `extraNoteSpace`/`sideAccSpace` match. Same event X + this shift ⇒ optical centers match. Pre-existing accidental-asymmetry across layers is the stem-align TODO — separate. |
| Negative X | **Allowed** | Padding the event to avoid negative X would re-left-align wholes vs quarters (recreates the bug). Left overhang ≈ half(width delta); smaller than typical MinDistance gap. Document; do not pad. |
| Averaging centers | **Forbidden** | Contradicts Gould voicing. |
| extraNoteSpace | Untouched | Already plumbed. |

**Rejected:** “chord center = average of all note positions”; “only-whole-notes detector” for bar-center; `noteheadOrigin` on ordinary whole; changing `TimeSlice`/`ScoreLayout`.

---

# 3. Architecture

**Data flow (unchanged except the optical step):**

```
PositionedMusicalElement.refreshLayout
  → PositionedMusicalElementConstraintsSolver
       split up/down (WHOLE StemPosition null → auto/up, keep)
       columnWidth = referenceWidth (black glyph), NOT first-head width
       new ChordLayout(side, columnWidth, zoom, up/down)
         voicing(seconds) using columnWidth
         accidental columns
         position = voicing + sideAccSpace
         accidentalOffset from that position
         WHOLE only: position += (columnWidth - getNoteheadWidth(zoom)) / 2
         stemX from stemmed heads
  → draw at x + solverExtraNoteSpace  (unchanged)
MusicalEventsConstraintsSolver GroupPosition: still left-edge of events
```

**Boundaries:**
- `ChordLayout` — owns voicing, accidentals, **new** per-head optical shift.
- `PositionedMusicalElementConstraintsSolver` — owns `columnWidth` selection (reference black, not first glyph).
- `NoteHeadItem` — add reference-width helper; `hasStem()` / glyphs unchanged.
- `MusicalEventsConstraintsSolver` — **no change** this story.
- Layers: separate `StaffEditor`s, same Y, same TimeSlice. Optical match is a consequence of shared event X + shared `referenceWidth`, not a new solver.

---

# 4. Affected files

**Change**

| File | What |
|---|---|
| `/Macchiato-gui/src/main/java/net/cadrian/macchiato/gui/editor/element/ChordLayout.java` | After assigning `position = voicing[i] + sideAccSpace` and accidentals, optical-shift WHOLE heads. Stem X: skip `!hasStem()`. Javadoc: Gould voicing + optical oval vs black column; **not** bar-center. |
| `/Macchiato-gui/src/main/java/net/cadrian/macchiato/gui/editor/constraint/PositionedMusicalElementConstraintsSolver.java` | Replace `noteheadWidthOf` (first head) with **reference black width** from any `NoteHeadItem`. |
| `/Macchiato-gui/src/main/java/net/cadrian/macchiato/gui/editor/element/NoteHeadItem.java` | Add `getReferenceNoteheadWidth(zoom)` → `noteheadHalfFilled` via existing `musicFont` + `EditorUtils.getWidth`. |
| `/Macchiato-gui/src/test/java/net/cadrian/macchiato/gui/editor/element/TestChordLayout.java` | Keep all current QUARTER tests. Add WHOLE / mixed / accidental / stemX cases (names below). |
| `/Macchiato-gui/design.md` | **After user validates** the implementation, add a dated section and send the file. Do **not** edit during coding. |

**Unchanged (do not touch)**

- `ScoreLayout.java`, `TimeSlice.java`, `MusicalEventsConstraintsSolver.java`, `MusicalEventsConstraintGroupPosition.java`
- `PositionedMusicalElement.java` (`extraNoteSpace`, `refreshLayout`, draw offset)
- Beams, `plan-request.md`, parser / NWC model
- `TestNoteHeadItem.java` (optional tiny test for `getReferenceNoteheadWidth` ≠ whole width — allowed, not required)

---

# 5. Rules & constraints

- Design first already confirmed (user answered A). Implement this plan only; no extra features.
- Java 21, existing style, import not FQCN, KISS/YAGNI.
- `hasStem()` remains `duration != WHOLE`.
- WHOLE still dumped onto auto/up side when `StemPosition` is null (`solver:75-91`).
- `ChordLayout` stays one-shot / deterministic; `solve()` still returns false.
- Do not introduce a second solver loop or raise iteration caps.
- Do not change `GroupPosition` (still left edges). Do not align optical centers in the TimeSlice solver.
- `getWidth` on a shifted whole: `position + glyphWidth` = right edge relative to column 0. Correct for `getPreferredWidth` / MinDistance to the **next** event. Left overhang is not in preferred width — accepted.
- Security/NWC: none. Performance: O(heads) already; one extra duration check per head.
- Preserve existing QUARTER `TestChordLayout` numbers (`NOTEHEAD_W = 10` fake width). Optical path is skipped for non-WHOLE, so fake width must not affect them.
- AGENTS.md: after **validated** work, update `design.md` and send it immediately.

---

# 6. BDD acceptance

Measurable goal: for any WHOLE head,  
`left + wholeWidth/2 == columnLeft + referenceWidth/2`  
(equivalently `position == columnLeft + (referenceWidth - wholeWidth)/2`)  
with `columnLeft = voicingSlot + sideAccSpace`. Stemmed heads and accidentals unchanged vs today.

**Happy — mixed whole + quarter, same pitch, stem down, no accidental**  
GIVEN a chord with QUARTER at staff pos 2 and WHOLE at staff pos 6 (not a second)  
WHEN `ChordLayout(..., referenceWidth, zoom, false)`  
THEN quarter `getPositionX() == 0`  
AND whole `getPositionX() == (qW - wW) / 2`  
AND `| (whole.x + wW/2) - (quarter.x + qW/2) | < 0.001`  
Test: `testMixedWholeAndQuarter_opticalCentersAlign`

**Happy — single whole**  
GIVEN one WHOLE, no accidental  
WHEN laid out  
THEN `getPositionX() == (referenceWidth - wholeWidth) / 2` (typically **negative**)  
AND not 0 (would mean still left-aligned)  
Test: `testSingleWhole_offsetByHalfWidthDelta`

**Happy — Gould seconds, two wholes, stem up**  
GIVEN WHOLE at pos 2 and 3  
WHEN stem-up layout with `noteheadWidth = referenceWidth`  
THEN lower voicing slot 0, upper slot `referenceWidth`, **then** both get the same optical delta  
AND `upper.x - lower.x == referenceWidth`  
Test: `testWholeSecondStemUp_voicingThenSameOpticalShift`

**Happy — layered implication (unit, no ScoreLayout)**  
GIVEN two independent layouts at the same `noteheadWidth = referenceWidth`: (a) one QUARTER (b) one WHOLE  
WHEN event origins are equal (what `GroupPosition` already does)  
THEN optical centers match: `0 + qW/2 == whole.x + wW/2`  
Test: `testWholeVersusQuarter_sameEventOrigin_centersAlign`  
(Documents: no GroupPosition change required.)

**Edge — mixed second: quarter + whole a second apart, stem up**  
GIVEN QUARTER pos 2, WHOLE pos 3, stem up  
WHEN layout  
THEN quarter (lowest, opposite stem) at 0; whole slot at `referenceWidth` **then** optical delta  
AND quarter position still 0  
Test: `testMixedSecond_onlyWholeGetsOpticalShift`

**Edge — accidental does not follow the oval**  
GIVEN WHOLE with sharp + QUARTER no accidental, a fourth apart  
WHEN layout  
THEN both noteheads share `sideAccSpace` **before** optical; after, only whole moves by the delta  
AND accidental offset equals the unshifted column (same as if whole were a quarter at that pitch)  
Test: `testWholeAccidental_staysOnColumnNotOnShiftedOval`

**Edge — stemX ignores whole**  
GIVEN stem-up mixed second (quarter lower at 0, whole upper shifted)  
WHEN `getStemX()`  
THEN stemX equals current stemmed formula (`referenceWidth` after alternate subtract) — **not** `whole.x + wholeWidth`  
Test: `testStemX_ignoresStemlessWhole`

**Failure / dispatch**  
GIVEN only WHOLE heads (`StemPosition` null)  
WHEN solver constructs  
THEN they still reach `ChordLayout` (up-side fallback); no skip / NPE  
Test: `testSolver_wholeOnly_stillLaidOut` (solver ctor + assert positions finite)

**Regression**  
GIVEN existing `TestChordLayout` QUARTER-only cases  
WHEN run  
THEN unchanged assertions (`testSingleNoteNoAccidental`, `testSecondIntervalStemUp/Down`, `testThirdIntervalNoVoicing`, `testAccidentalAlignment`, `testAccidentalStacking`, `testStemXFromAllItemsStemUp`)

**Out of scope (no test, must not appear)**  
Bar-center (“just left of bar center”), `ScoreLayout`/`TimeSlice` edits, extraNoteSpace behavior change.

---

# 7. Test strategy

- **Keep** all tests in `TestChordLayout` (feature lives there). Add a duration-aware factory: `newItem(position, accidental, NoteDuration)`.
- Real `ApplicationContext` already loads Bravura in these tests. New cases **must** read `getNoteheadWidth(zoom)` / `getReferenceNoteheadWidth(zoom)` rather than `NOTEHEAD_W = 10`. Assert `wW > qW` once so a font swap cannot silently no-op the optical tests.
- Existing tests keep `NOTEHEAD_W = 10` and QUARTER — optical branch off.
- Optional: `TestNoteHeadItem.testReferenceWidth_blackDiffersFromWhole`.
- New: `TestPositionedMusicalElementConstraintsSolver` **only** if mixed WHOLE+QUARTER `noteheadWidthOf` cannot be proven via ChordLayout (solver is what used to pick first-head width). Prefer one solver test `testNoteheadWidth_usesReferenceNotFirstWhole` so a WHOLE-first mixed list still passes black width into `ChordLayout`.
- No e2e / GUI / file-load test this story (NWC visual check is manual after).
- Timeouts: none special; no retries/waits. Deterministic, no solver iteration.
- Do **not** move tests into a new class unless the solver test needs its own file.

**Manual (after tests green, for user validation):** layered NWC with a whole over a quarter at the same beat — ovals centered; a bar of only wholes — still at the **start** of the beat, **not** mid-bar.

---

# 8. Open questions

None. User locked A. Implementer must **not** re-open bar-centering or GroupPosition stem-align.

**Implementer checklist (ordered):**
1. `NoteHeadItem.getReferenceNoteheadWidth(zoom)`
2. Solver `noteheadWidthOf` → reference width
3. `ChordLayout` optical shift + stemX skip stemless
4. Tests in `TestChordLayout` (+ one solver test if needed)
5. Stop. Show user. **Then** dated `design.md` section + send file (AGENTS.md). Do not edit `design.md` before validation.

**AGENTS.md docs-first:** this story is a code fix of an undocumented gap (optical center absent from `design.md`). Spec appendix is the post-validation `design.md` note, not a pre-code spec rewrite.
