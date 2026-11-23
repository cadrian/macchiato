---
type: Plan
title: "Key-signature change: too many cancel naturals (sol-score bar 41)"
description: "Goal: On a key change, draw only the naturals that cancel accidentals that no longer apply, then the new signature. "
---


# 1. Context

**Goal:** On a key change, draw **only** the naturals that cancel accidentals that no longer apply, then the new signature. Today Macchiato paints a forest of naturals.

**Why now:** User report on `tmp/sol-score.nwctxt`, Right Hand **bar 41** (file line 333). Same glyph logic hits every later key change on all staves.

**Source of truth**

Staff start (C minor, 3 flats):

```
|Key|Signature:Bb,Eb,Ab|Tonic:C
```

Bar 41 (Bb major, 2 flats), after `|Bar|Style:Double`:

```
|Key|Signature:Bb,Eb|Tonic:B
|Text|Text:"plus lent (3 pour 4)"|...
```

NWC/Gould: cancel **Ab** only, then **Bb** and **Eb**. Expected glyphs: 1 natural + 2 flats.

**Root cause (code, not a guess)** — `KeySignatureElement.recomputeSignature()` (`KeySignatureElement.java:109-123`):

```java
if (previous != null) {
    for (int i = 0; i < 7; i++) {
        if (!previous.keySignature.get(FLAT_KEYS[i]).equals(Accidental.FLAT)) {
            signatureGlyphs.add(natural at posFlat[i]);
        }
    }
    for (int i = 0; i < 7; i++) {
        if (!previous.keySignature.get(SHARP_KEYS[i]).equals(Accidental.SHARP)) {
            signatureGlyphs.add(natural at posSharp[i]);
        }
    }
}
```

The predicate is inverted **and** ignores the **new** key:

- C minor previous: Bb/Eb/Ab are flat. The flat loop emits naturals for the **four letters that were not flat** (D, G, C, F).
- The sharp loop emits naturals for **all seven** letters (none were sharp), at sharp staff positions.
- Then the new key still draws Bb and Eb.

Bar 41 therefore gets **11 naturals + 2 flats** instead of **1 + 2**. The first staff key is fine (`previous == null` from `NoteEditorBuider` per-staff reset).

`NoteEditorBuider.visitKeySignature` already links `setPrevious(lastKeySignature)`. Parser `NwcModelBuilder.parseKey` is correct: this file does **not** encode cancels in `Signature` (no bare `A`). Cancels are display-only from previous vs current.

**Not this task:** running header key on `StaffHeader` (its `visitKeySignatureElement` is a no-op), system-break courtesy key, double-flat/double-sharp keys (parser has none), slope/beam work, layout solvers.

---

# 2. Design decisions

| Decision | Choice | Why |
|---|---|---|
| Product rule | Cancel letter L iff previous accidental is FLAT (resp. SHARP) **and** current is **not** that same accidental. Then draw current flats, then current sharps (existing order). | NWC + Gould: only disappearing accidentals get naturals. C min → Bb maj = Ab natural, then Bb+Eb. Overlapping flats are **not** cancelled and rewritten. |
| Current key participates | Compare **previous and current**. | Today only looks at previous → naturals on letters that were never accidental. |
| Order | Keep circle-of-fifths: flats `b,e,a,d,g,c,f` then sharps `f,c,g,d,a,e,b`. Cancels in that order, then new accidentals. | Matches how signatures are written; no NWC complaint about order. |
| Opposite-type on same letter (Fb → F#) | Natural at **flat** position, then sharp at **sharp** position. | Falls out of the rule; rare; do not special-case. |
| First key / `previous == null` | No cancels. Unchanged. | Staff start. |
| Restated same key (C min → C min) | No cancels, redraw 3 flats. | Nothing disappeared. |
| Parser / `Signature:A` naturals | **Do not** treat model `NATURAL` as “explicit cancel glyphs”. Display cancels come only from previous-vs-current. | This file’s Bb major line has no `A` token; C major is all-default NATURAL. |
| Positions | Unchanged `FLAT_POS_*` / `SHARP_POS_*` tables; null clef → treble. | Not the bug. |
| Extraction | Package-private static `computeSignatureGlyphs(current, previousOrNull, ClefType or null)` → `List<SignatureGlyph>` (`Accidental` + `pos`). `recomputeSignature` maps to `PosGlyphs` via the font. | Tests without Swing/`ApplicationContext`. Same package as `TestBeamStraighter`. |
| Empty C major | `getPreferredWidth`: if `signatureGlyphs` is empty, return **0** (today `(size-1)*zoom/10` is negative). | One-line, same method, no extra feature. |
| `tmp/sol-score.nwctxt` | Manual visual only. No e2e load of the 5-staff file. | Geometry is unit-testable. |

**Rejected:** cancel-all-then-rewrite (3 naturals + 2 flats at bar 41 — still more than NWC); using only current `NATURAL` flags; drawing heads/cancels in `StaffHeader`; changing `DEFAULT` key model.

---

# 3. Architecture

**Data flow (unchanged except glyph list contents):**

```
NwcModelBuilder.parseKey → KeySignature (accidentals per letter)
NoteEditorBuider.visitKeySignature
  new KeySignatureElement(time, ctx, key)
  setPrevious(lastKeySignature)  → recomputeSignature
  setClef(lastClef)              → recomputeSignature
  lastKeySignature = new

recomputeSignature
  computeSignatureGlyphs(current, previous?, clefType?)   ← NEW pure step
  map to PosGlyphs (natural/flat/sharp SMuFL)
draw / getPreferredWidth walk signatureGlyphs
```

**Boundaries**

- `KeySignatureElement` — **only** production class that changes.
- `NoteEditorBuider`, `NwcModelBuilder`, solvers, `StaffHeader`, `KeySignature` model — **no change**.

---

# 4. Affected files

**Change**

| File | What |
|---|---|
| `/Macchiato-gui/src/main/java/net/cadrian/macchiato/gui/editor/element/KeySignatureElement.java` | Invert cancel predicate; compare previous **and** current. Extract `computeSignatureGlyphs` + package-private `SignatureGlyph`. Empty-list width → 0. |
| `/Macchiato-gui/src/test/java/net/cadrian/macchiato/gui/editor/element/TestKeySignatureElement.java` | **New.** Names in §6. Same package; no `ApplicationContext`. |
| `/Macchiato-gui/design.md` | **After user validates** implementation: dated section. Do **not** edit during coding. Then send the file (AGENTS.md). |

**Unchanged**

- `NoteEditorBuider.java`, `NwcModelBuilder.java`, `KeySignature.java`, `StaffHeader.java`, solvers, `ScoreLayout`, `TimeSlice`
- `tmp/sol-score.nwctxt` (manual only)

---

# 5. Rules & constraints

- Design first is this plan. Implement **only** after explicit user confirmation.
- Java 21, existing style, import not FQCN, KISS/YAGNI.
- Do not change staff-position tables, glyph SMuFL names, paint order, or `setPrevious`/`setClef` wiring.
- Cancels must be **monotonic subset** of previous accidentals: never emit a natural for a letter that was NATURAL in the previous key.
- New-key flats/sharps still drawn even if they were already in the previous key (no “skip redraw of kept accidentals”).
- Security: none. Cost: still O(1) (14 letters).
- AGENTS.md: after **validated** work, update `design.md` and send immediately.

**Formula (flats; sharps analogous):**

```
if previous != null:
  for i in 0..6:
    L = FLAT_KEYS[i]
    if previous.get(L) == FLAT && current.get(L) != FLAT:
      natural at posFlat[i]
for i in 0..6:
  if current.get(FLAT_KEYS[i]) == FLAT:
    flat at posFlat[i]
```

---

# 6. BDD acceptance

Measurable goal: `computeSignatureGlyphs` returns the Gould/NWC cancel set, then the new signature, with treble (or given clef) positions.

`FLAT_POS_TREBLE = {4,7,3,6,2,5,1}` for `b,e,a,d,g,c,f`  
`SHARP_POS_TREBLE = {8,5,9,6,3,7,4}` for `f,c,g,d,a,e,b`  
Ab cancel = flats index 2 → pos **3**.

**Happy — bar 41 (C min → Bb maj)**  
GIVEN previous Bb+Eb+Ab flats, current Bb+Eb flats, treble  
WHEN compute  
THEN glyphs = NATURAL@3, FLAT@4, FLAT@7  
AND no other naturals  
Test: `testCMinorToBFlatMajor_cancelsOnlyAFlat`

**Happy — reverse (Bb maj → C min)**  
GIVEN previous Bb+Eb, current Bb+Eb+Ab  
THEN no naturals, three flats @4,7,3  
Test: `testBFlatMajorToCMinor_noCancelsAddsAFlat`

**Happy — first key (staff start)**  
GIVEN previous null, current C minor  
THEN three flats, zero naturals  
Test: `testFirstKey_noCancels`

**Happy — to C major**  
GIVEN C minor → all natural  
THEN three naturals @4,7,3 (Bb, Eb, Ab order), no flats/sharps  
Test: `testCMinorToCMajor_cancelsThreeFlats`

**Happy — sharps to C major**  
GIVEN G major (F#) → C major  
THEN one natural @8 (F sharp pos)  
Test: `testGMajorToCMajor_cancelsFSharp`

**Happy — flats to sharps (G maj ← F maj)**  
GIVEN F major (Bb) → G major (F#)  
THEN natural @4 (Bb flat pos), then sharp @8  
Test: `testFMajorToGMajor_cancelFlatThenSharp`

**Edge — restated same key**  
GIVEN C minor → C minor  
THEN no naturals, three flats  
Test: `testSameKeyRestated_noCancels`

**Edge — bass clef cancel positions**  
GIVEN C min → Bb maj, `ClefType.BASS` (`FLAT_POS_BASS` Ab = index 2 → pos **1**)  
THEN NATURAL@1, FLAT@2, FLAT@5  
Test: `testBassClef_cancelUsesBassPositions`

**Edge — null clef type**  
GIVEN same as bar 41, clefType null  
THEN same as treble  
Test: `testNullClef_defaultsTreble`

**Edge — empty C major width**  
GIVEN element with empty glyphs (C major, no previous)  
WHEN `getPreferredWidth(zoom)`  
THEN 0, not negative  
Test: `testCMajorPreferredWidth_notNegative`  
(This one needs `ApplicationContext` **or** test the empty-list branch of width via a package-private helper. Prefer: if `computeSignatureGlyphs` is empty, production width returns 0 — assert empty list in `testCMajorFirstKey_noGlyphs` and keep the width guard without a font test.)

Simpler: **`testCMajorFirstKey_noGlyphs`** (empty list). Width guard is a one-liner with no extra test if the empty list is guaranteed.

**Manual (after tests green):** open `sol-score.nwctxt`. Right Hand bar 41: **one** Ab natural then two flats. Return to C minor later: three flats, no extra naturals. Same on other piano staves.

**Out of scope:** loading the nwctxt in CI, StaffHeader, courtesy key at system break.

---

# 7. Test strategy

- **New class** `TestKeySignatureElement` — do not pile onto `TestChordLayout` / `TestBeamStraighter`.
- Build `KeySignature` with setters (`setB(FLAT)` …). Pass `null` previous or another instance. No music font.
- Assert sequence of `SignatureGlyph.accidental` + `pos` (exact list).
- No timeouts. No Swing. No NWC parse.
- Existing tests: none cover keys; no adjustments.

**Testability:** instance `recomputeSignature` must call the static; tests call the static only.

Helper in test:

```java
static KeySignature flats(char... letters) { ... set FLAT on those letters ... }
```

---

# 8. Open questions

None. Cancel-disappeared-only is locked by NWC at bar 41 (Ab only) and by the inverted predicate. Implementer must **not** emit naturals for letters that were already natural, and must **not** rewrite the position tables.

**Implementer checklist (ordered):**

1. Package-private `SignatureGlyph` + static `computeSignatureGlyphs(KeySignature current, KeySignature previous, ClefType clefType)`.
2. Replace the cancel loops with previous==FLAT && current!=FLAT (and sharp analogue). Keep new-signature loops.
3. `recomputeSignature` uses that list; map NATURAL/FLAT/SHARP → existing glyphs.
4. `getPreferredWidth`: empty → 0.
5. `TestKeySignatureElement` with names in §6.
6. Stop. Show user. Manual bar 41.
7. **Then** dated `design.md` section + send file. Do not edit `design.md` before validation.

**AGENTS.md docs-first:** undocumented gap (cancel predicate inverted). Spec appendix is the post-validation `design.md` note, not a pre-code rewrite.
