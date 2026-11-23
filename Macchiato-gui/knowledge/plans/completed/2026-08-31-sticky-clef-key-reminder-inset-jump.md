---
type: Plan
title: "Sticky clef/key reminder + 2/3 jump inset"
description: "Status: READY for implementation — decisions locked 2026-08-31."
---


**Status: READY for implementation** — decisions locked 2026-08-31.

Do **not** implement until this plan is confirmed. Project rule: design first, explicit confirmation, then implement.

Implementation agent: after tests pass, append a dated `design.md` section (project AGENTS.md). This plan does not edit `design.md`.

---

# 1. Context

## Goal

When the score is scrolled right, keep the **in-force clef and key signature** visible at the left of the viewport, **semi-transparent** (MuseScore-style courtesy, but better: playing notes must not sit under it). The play auto-scroll **2/3 rule** must use viewport width **minus that strip**.

From `notes.org`: “Horizontal scroll: keep clef/key sig/time sig visible on the left side (with a better display than MuseScore which partially hides running notes).”

## Confirmed scope (this story)

- **In:** clef + key reminder overlay; clip music out of the strip; 2/3 jump inset by strip width.
- **Out:** time signature (user 2026-08-31: clef + key only). Courtesy barline after the strip. Fade gradient. Print. Animated follow.

## Why now

Play jump (`PlayHighlight.inJumpZone` / `advancedViewX`) is `viewX + (visible.width * 2) / 3`. After a jump the trigger note lands at screen x ≈ 0. A left overlay would cover it — the MuseScore failure mode `notes.org` rejects.

## Current code (facts)

- Paint: `ScoreEditor.paintComponent` fills clip → all staff backgrounds → header → each `StaffEditor.drawContent` (staff lines, then elements, clip-culled). No `AlphaComposite`. Overlay does not exist.
- Clef/key live **in** the staff element list (`NoteEditorBuider.visitClef` / `visitKeySignature`), not in `StaffHeader` (bar ticks/numbers only).
- Mid-bar clef uses `new ClefElement(..., small=!bar)` → `gClefChange` etc.
- `KeySignatureElement` cancel-naturals depend on `previous`; reminder must **not** show those (`computeSignatureGlyphs(current, null, clefType)` already exists).
- Play jump: `ScoreEditor.flushPlaying` → `PlayHighlight.shouldJump` / `advancedViewX` / `clampView`. Tests in `TestPlayHighlight`.
- Layering: `ScoreEditor` already uses `layered = previous.isLayeredWithNext()` so only the first staff of a Y-band fills background.

---

# 2. Design decisions

| Decision | Choice | Why |
|---|---|---|
| Contents | Clef + key only | User locked. Time-sig = follow-up. |
| When to show | `visible.x > 0` | “When scrolled to the right.” At x=0 the written system-start glyphs are already on screen — no duplicate. |
| Which clef/key | Last `ClefElement` / `KeySignatureElement` on that staff with `staff.x + position <= viewX` | In-force at the left clip. Independent per staff (piano treble vs bass). |
| Overlay glyphs | **Full-size** clef (`gClef`/`fClef`/… not `*Change`). Key = current accidentals only (`previous=null`) | Courtesy looks like a system start, not a mid-bar change. Naturals are a change-mark, not “the key.” |
| Semi-transparent | `AlphaComposite.SRC_OVER` **0.55f** (`StaffEditor.REMINDER_ALPHA`, tunable). No extra fill, no gradient | Glyphs over **staff lines**. Simple. Tune later if needed. |
| Notes not under overlay | (1) **Clip** music (not staff lines) to `x >= viewX + reminderW`. (2) Jump math uses remaining width so attacks land at the strip’s right edge | Clip covers **manual** scroll. Inset 2/3 covers **play**. Notes.org: better than MuseScore. |
| One strip width | **Max** over staves of that staff’s reminder width | One jump number. Vertically aligned music. C-major staff just has empty gap after its clef. |
| Reminder width | `LEFT_MARGIN_FACTOR * zoom + fullClefW + (clef&&key ? zoom/10 : 0) + currentKeyW + zoom/10` | Same left inset as system start (`StaffEditor.LEFT_MARGIN_FACTOR = 0.3`). Trailing gap so notes don’t kiss the last accidental. |
| Always inset 2/3 | **Yes**, even at `viewX=0` (overlay hidden). Use current max width at `visible.x` | First jump must land **past** where the overlay **will** appear. Otherwise the trigger note hits screen x=0 under the new overlay. |
| Jump formulas | `playable = max(0, visible.width - reminderW)` (int). `inJumpZone`: `noteX >= visible.x + reminderW + playable * 2.0 / 3.0`. `advancedViewX`: `visible.x + (playable * 2) / 3` | Trigger note in the right third of the **playable** band lands at `reminderW` after the jump. Same int-vs-double style as today. |
| Layered staves | Clip every staff in the band. Draw overlay **once** on the first staff of the Y-band (`!layered`), after that staff’s content | Two layered voices at the same Y would double-composite alpha if both drew. Same pattern as background fill. |
| Overlay paint order | Staff lines (full) → clipped elements → overlay (alpha) on top of lines, in the strip | Overlay never covers notes (they’re clipped out). Staff lines show through the 0.55 glyphs. |
| No new layout | Overlay is **paint-only**. No `ScoreLayout` / solver / element-list changes | Courtesy is not a model event. Positions stay. |
| No scroll listener | Overlay reads `getVisibleRect()` during `paintComponent` / `flushPlaying` | `JScrollPane` already repaints on scroll. Jump uses `setViewPosition` which exposes a new left band. |
| Dirty-rect | Unchanged. Overlay is at `viewX`; play dirty rects are note spans in the playable area. After a jump, viewport paint redraws the strip | Don’t union the strip into every play dirty rect. |

## Descope (explicit)

- Time signature reminder.
- Courtesy barline after the strip.
- Background wash / gradient (add only if 0.55 glyphs-on-lines is unreadable).
- Caching overlay `ClefElement` instances across frames (construct/draw helpers are enough).
- `ARCHITECTURE.md` rewrite — `design.md` after implement is enough.

## Alternatives rejected

- Overlay **on top of notes** + only 2/3 inset: manual scroll still tucks notes under the strip.
- Notes **on top of** overlay: playing noteheads would punch holes in the courtesy (noisy).
- Subtract width **only when overlay is showing**: first jump uses full viewport → note lands at x=0 under the overlay that then appears.
- Reuse in-score `KeySignatureElement.draw()`: would paint cancel naturals.
- Reuse in-score small change-clef: courtesy would look like a mid-bar change.

---

# 3. Architecture

## Data flow — paint

```
ScoreEditor.paintComponent
  visible = getVisibleRect()
  reminderW = visible.x > 0 ? maxStaffReminderWidth(visible.x) : 0
      (width itself always computed for 2/3; overlay draw only if visible.x > 0)
  … backgrounds …
  boolean layered = false
  for staff (Y-cull):
    staff.drawContent(g, sdc, visible.x, reminderW, drawOverlay = visible.x > 0 && !layered)
    layered = staff.isLayeredWithNext()
```

`StaffEditor.drawContent` (extended):

```
drawStaff (lines, existing clip tiling)          // full width of clip
gMusic = g2.create()
if (reminderW > 0 && viewX > 0):
  gMusic.clipRect(viewX + reminderW, clip.y, …)  // component space; intersect existing clip
walk elements, cull, draw (unchanged logic, on gMusic)
gMusic.dispose()
if (drawOverlay):
  g2.setComposite(SRC_OVER, 0.55f)
  draw full-size current clef at (viewX + LEFT_MARGIN_FACTOR*zoom, ey)
  draw current-key accidentals after clef + zoom/10
  restore composite
```

`ey` stays the existing staff-line anchor.

## Data flow — play jump

```
flushPlaying
  drain times, applyPlayingAt → started
  visible = getVisibleRect()
  reminderW = maxStaffReminderWidth(visible.x)   // even at viewX=0
  if shouldJump(longest, visible, reminderW):
    setViewPosition(clamp(advancedViewX(visible, reminderW), …))
  repaint(dirty)
```

## Current-clef/key lookup (per staff)

Walk `elements` in order (already left-to-right). Keep last `ClefElement` / `KeySignatureElement` with `getPosition() <= viewX - staff.getX()` (staff-local). Missing clef or empty key → that part contributes 0 width.

Package-private on `StaffEditor`:

- `double reminderWidthAt(double viewX, double zoom)` — full strip width (always; used for max and 2/3).
- Lookup helpers used by width + draw.

Geometry stays in `PlayHighlight` (still no Graphics2D):

- `inJumpZone(noteX, visible, reminderW)`
- `advancedViewX(visible, reminderW)`
- `shouldJump(start, visible, reminderW)`
- `max(0, visible.width - reminderW)` as playable width (int)

Old 2-arg overloads **go away** — every caller passes `reminderW` (0 in tests that mean “no strip”).

## Clef/key draw helpers

- `ClefElement.drawReminder(g2, x, y, zoom)` — full-size glyphs from `getClef()` (same type/octave as `small=false` constructor), same `pos`/ottava rules as `draw`.
- `ClefElement.getFullSizeWidth(zoom)` — `EditorUtils.getWidth` of those glyphs.
- `KeySignatureElement.drawReminder(g2, x, y, zoom)` — `computeSignatureGlyphs(keySignature, null, clefType)` then existing per-glyph loop.
- `KeySignatureElement.getReminderWidth(zoom)` — same glyphs as `getPreferredWidth` would with empty previous.

Do **not** mutate `signatureGlyphs` / `small` on the in-score instances.

## Unchanged

Layout (`ScoreLayout`, solvers, `TimeSlice`), `NoteEditorBuider` element list, `StaffHeader`, player threading, dirty-rect policy, `PlayHighlight` clip-cull helpers.

---

# 4. Affected files

**Change**

| Path | What |
|---|---|
| `src/main/java/net/cadrian/macchiatogui/gui/editor/PlayHighlight.java` | `inJumpZone` / `advancedViewX` / `shouldJump` take `double reminderW` (or int). Playable width helper. |
| `src/main/java/net/cadrian/macchiatogui/gui/editor/ScoreEditor.java` | `maxReminderWidth(viewX)`; pass `(viewX, reminderW, drawOverlay)` into `drawContent`; `flushPlaying` uses inset jump. |
| `src/main/java/net/cadrian/macchiatogui/gui/editor/StaffEditor.java` | `REMINDER_ALPHA`; `reminderWidthAt`; current clef/key scan; clip music; overlay draw. `drawContent` signature grows. |
| `src/main/java/net/cadrian/macchiatogui/gui/editor/element/ClefElement.java` | `drawReminder` + `getFullSizeWidth`. |
| `src/main/java/net/cadrian/macchiatogui/gui/editor/element/KeySignatureElement.java` | `drawReminder` + `getReminderWidth` via `previous=null` glyphs. |
| `src/test/java/net/cadrian/macchiatogui/gui/editor/TestPlayHighlight.java` | Existing jump tests pass `reminderW=0` (same numbers). New inset cases. |

**New**

| Path | What |
|---|---|
| `src/test/java/net/cadrian/macchiatogui/gui/editor/TestStaffReminder.java` | Width composition, show/hide, current-at-viewX pick, jump landing at `reminderW`. Pure geometry + fake widths; no Graphics2D required if width math lives in `PlayHighlight`. |

**Stay**

`ScoreLayout`, solvers, `NoteEditorBuider`, `StaffHeader`, `ThemeColor`, player classes, `TestStaffClipCulling` (cull helpers unchanged).

If a `drawContent` test exists (none today), update the signature.

## Optional width helper (keep PlayHighlight Swing-free)

```java
// PlayHighlight
static double reminderStripWidth(double inset, double clefW, double keyW, double gap) {
  double w = inset + clefW + keyW + gap; // trailing gap always
  if (clefW > 0 && keyW > 0) w += gap;
  return w;
}
static int playableWidth(int visibleW, int reminderW) {
  return Math.max(0, visibleW - reminderW);
}
```

`StaffEditor.reminderWidthAt` measures glyphs then calls this.

---

# 5. Rules & constraints

- Java 21, match existing style, `import` over FQCN, KISS/YAGNI.
- No layout / solver / model changes. Overlay is not a `MusicalEvent`.
- `PlayHighlight` stays unit-testable: no `Graphics2D`, no font. Glyph **measurement** stays on `ClefElement`/`KeySignatureElement`; geometry on `PlayHighlight`.
- Clip is **intersected** with the existing clip (dirty-rect paints must not expand).
- Restore `Graphics2D` composite after overlay (`g2.setComposite` on a `create()` copy is enough — `StaffEditor` already `g.create()` / `dispose()`).
- `reminderW` for jump is `int` via `(int)(w + .5)`, same rounding as draw.
- If `playableWidth == 0` (pathological huge key in a tiny window): never jump X (`inJumpZone` false when playable ≤ 0).
- Hidden elements (`!isVisible()` / viewer mode): still define “current” clef/key if they sit in the list (clef/key visibility is almost always DEFAULT). Skip overlay parts whose source element `!isVisible()` **and** `viewerMode` — same rule as `drawContent`.
- Security/perf: one extra linear scan per staff per paint. Acceptable vs the existing element walk; do **not** scan twice if easy to combine (draw pass can remember current while walking, but width must be known **before** clip — so a short scan for current+width first, then draw, is OK). Two walks of timeless prefix is cheap.
- API to preserve: `PlayHighlight.elementNeeded` / `canBreak` / `dirtyRect` / bar restore helpers unchanged.
- Naming: `reminder`, not `sticky` / `courtesy` / `overlay` in types; method names `drawReminder`, `reminderWidthAt`.

---

# 6. BDD acceptance

Measurable goal: scrolled score shows a 0.55-alpha full-size in-force clef+key in a left strip; music is not painted in that strip; play jump uses `width - reminderW`.

## Happy path

**GIVEN** viewport `visible.x > 0`, staff has treble + 2 sharps in force  
**WHEN** `paintComponent`  
**THEN** overlay drawn at `visible.x + LEFT_MARGIN_FACTOR*zoom` with full-size G clef and F♯/C♯; elements with `spanX1 < viewX + reminderW` are not drawn  
Test: `TestStaffReminder.showsReminderWhenScrolled` (logic: `shouldDrawReminder(viewX)` + strip width); paint is manual.

**GIVEN** `visible = (0,0,300,200)`, `reminderW = 60`  
**WHEN** longest start at `x = 0 + 60 + (240*2)/3 = 220`  
**THEN** `inJumpZone` true, `advancedViewX = 0 + 160 = 160`  
Test: `TestPlayHighlight.jumpUsesPlayableTwoThirds`

**GIVEN** jump as above  
**WHEN** view becomes x=160  
**THEN** trigger note screen x = 220-160 = 60 = `reminderW` (not under strip)  
Test: `TestPlayHighlight.jumpLandsAtReminderEdge`

## Overlay hidden at origin

**GIVEN** `visible.x == 0`  
**WHEN** paint  
**THEN** no overlay; music unclipped; 2/3 still uses `reminderW` of the in-force start clef+key  
Tests: `TestStaffReminder.noReminderAtOrigin`; `TestPlayHighlight.insetAppliesEvenAtOrigin`

## Current pair updates after a change

**GIVEN** bass clef at x=500, viewX=600  
**WHEN** width/current lookup  
**THEN** reminder uses bass, not the opening treble  
Test: `TestStaffReminder.currentClefIsLastAtOrBeforeViewX`

## Key without cancel naturals

**GIVEN** previous G maj (1 sharp) → C maj (naturals in-score)  
**WHEN** reminder for C maj  
**THEN** reminder width 0 for key (no accidentals, no natural)  
Test: `TestStaffReminder.cMajorReminderKeyWidthIsZero` (or reuse `computeSignatureGlyphs` via `getReminderWidth`)

## No jump under strip / tiny viewport

**GIVEN** start in left two-thirds of **playable**  
**THEN** `shouldJump` false  
Test: `TestPlayHighlight.noJumpWhenStartInLeftPlayableTwoThirds`

**GIVEN** `reminderW >= visible.width`  
**THEN** `inJumpZone` false  
Test: `TestPlayHighlight.noJumpWhenPlayableWidthZero`

## Layer / clip regression

**GIVEN** existing cull tests  
**THEN** still pass (helpers unchanged)  
Tests: existing `TestStaffClipCulling`, `TestPlayHighlight` non-jump cases with `reminderW=0`

## Failure / edge

**GIVEN** staff with no clef yet  
**THEN** strip = inset + key (or inset only); no NPE  
Test: `TestStaffReminder.missingClefZeroClefWidth`

**GIVEN** `visible == null` or width ≤ 0  
**THEN** same as today: no jump  
Test: existing null guards + `reminderW` arg ignored

---

# 7. Test strategy

- **Unit (no font, no Swing paint):** `PlayHighlight` jump inset — this is the measurable play contract. Keep `TestPlayHighlight` as the home for jump/viewport geometry (do **not** split to a new class).
- **Unit (geometry + width formula):** `TestStaffReminder` for `reminderStripWidth`, `shouldDrawReminder(viewX)`, last-at-or-before index. Fake clef/key widths as doubles — do not boot Bravura in this class if the formula is in `PlayHighlight`.
- **Unit (glyphs, existing font tests):** if `getReminderWidth` is easiest to assert via `KeySignatureElement.computeSignatureGlyphs`, add one method on `TestKeySignatureElement` (`cMajorAfterGMaj_reminderHasNoNaturals`) rather than a new paint test.
- **Do not** add EDT/`paintComponent` e2e. Manual: open `sol-score.nwctxt`, scroll right, then Play — notes stay to the right of the strip; overlay tracks clef changes (e.g. bar 41 key change only after that X has scrolled past).
- Adjust existing `TestPlayHighlight` jump tests to pass `reminderW=0` so numbers stay 200/210 on a 300-wide viewport.
- No test timeouts / retries needed (pure functions).
- Run `TestPlayHighlight` + `TestStaffReminder` + `TestKeySignatureElement` + full `Macchiato-gui` test suite.

---

# 8. Open questions

none

---

# Implementation order (for the dev agent)

1. `PlayHighlight` signature change + `reminderStripWidth` / `playableWidth`; fix `TestPlayHighlight`; add inset tests.
2. `ClefElement` / `KeySignatureElement` reminder draw + width.
3. `StaffEditor.reminderWidthAt` + clip + overlay; `drawContent` extra args.
4. `ScoreEditor` max width, paint pass, `flushPlaying`.
5. `TestStaffReminder` + optional key-signature reminder assert.
6. Run tests. Append dated `design.md` section. Notify user that `design.md` changed.
