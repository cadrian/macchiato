---
type: Plan
title: "Sticky clef/key reminder — overlay on top, visibility-gated (fix)"
description: "Status: READY for implementation — decisions locked 2026-08-31 (user review of first implementation)."
---


**Status: READY for implementation** — decisions locked 2026-08-31 (user review of first implementation).

Do **not** implement until this plan is confirmed. Project rule: design first, explicit confirmation, then implement.

Implementation agent: after tests pass, append a dated `design.md` section (project AGENTS.md). This plan does not edit `design.md`.

This **replaces** the overlay/clip/show-condition parts of the previous reminder plan (`peon-plan/overview-done-2026-08-31-20-15.md` was F11; the reminder plan was implemented in-tree and is wrong). Play 2/3 inset math in `PlayHighlight` **stays**. Clef/key reminder draw helpers **stay**. What changes is **when** the overlay is shown, **where** it is painted, and **stop skipping music**.

---

# 1. Context

## Goal (user 2026-08-31, after seeing the first implementation)

1. Clef/key reminder drawn **ABOVE** all other score elements, **semi-transparent**.
2. Drawn **whenever the original in-force clef or key is no longer visible** (scrolled past the left clip) — not merely when `viewX > 0`.
3. Fix artefacts, non-redrawn regions, and missing elements.

Scope still: **clef + key only**. No time signature, no fade, no print, no courtesy barline.

## Why the first implementation fails (code facts)

`StaffEditor.drawContent` today:

- Skips elements with `spanX1 <= visible.x + reminderW` when `visible.x > 0`. That is a **cull**, not a Graphics clip. It drops barlines, beam members, ledger-wide spans, and anything whose own box ended in the strip even if a group still intersects the viewport. **This is the missing-elements bug.** The previous plan required `gMusic.clipRect(...)`; the tree never did that, and clip-vs-cull is now moot because we **must not hide music** if the overlay sits on top.
- Calls `drawReminder` **inside each staff pass**, after that staff’s elements, **before later staves**. Later `StaffEditor.drawContent` paints staff lines and notes **over** the previous staff’s overlay. Overlay is therefore **under** neighbouring content, not above everything. Layered / sequential staves make this obvious.
- Gates overlay on `visible.x > 0`. A mid-system clef/key that is still on screen is duplicated as soon as the viewport leaves x=0. A start-of-score clef that is still partially in view is also duplicated. User: show only when the **original** glyph has left the viewport.
- Does not set a staff colour before `drawReminder` (leftover colour from the last element).
- `flushPlaying` still `repaint(union)` of note dirty rects only. Default `JViewport` scroll mode is **BLIT**. Overlay lives at **screen-left**, not content-left: blit copies those pixels rightward on scroll. Combined with dirty-rect paints that miss the strip, this is the **artefact / non-redrawn** bug.

Jump inset (`PlayHighlight.inJumpZone` / `advancedViewX` / `playableWidth`) and glyph helpers (`ClefElement.drawReminder` / `KeySignatureElement.drawReminder`) are fine. Keep them.

`MainFrame.createEditor` wraps the editor in `new JScrollPane(result)` with default blit mode. No `setScrollMode`.

## Why the clip-music design is overturned

Previous plan clipped music out of the strip so notes would not sit under the courtesy (notes.org: better than MuseScore hiding running notes). User now explicitly wants the courtesy **above** the music. Latest user instruction wins. Play 2/3 inset still lands attacks at the strip’s right edge so **play** does not hide noteheads; **manual** scroll can tuck notes under the 0.55 glyphs. Accept that. Do not reintroduce clip or skip.

---

# 2. Design decisions

| Decision | Choice | Why |
|---|---|---|
| Overlay vs clip | **No clip, no skip.** Draw all elements as before reminder existed. Overlay composites on top. | User: ABOVE other elements. Skip/cull caused missing elements. |
| Paint owner | `ScoreEditor.paintComponent`, **after** every `StaffEditor.drawContent`. | Last paint wins. Per-staff overlay is covered by the next staff. |
| Semi-transparent | `AlphaComposite.SRC_OVER` 0.55f (`StaffEditor.REMINDER_ALPHA`). `g.create()` / `dispose()` so composite does not leak. No fill, no gradient. | Unchanged; glyphs over whatever is already there (lines + notes). |
| When to show (per staff, per glyph) | In-force clef/key is the last `ClefElement` / `KeySignatureElement` with `staff.x + position <= viewX`. Show **that clef** iff its **in-score** right edge `staff.x + position + getPreferredWidth(zoom) <= viewX`. Same independently for key. Overlay if **either** is shown. | User: “when the original key **or** clef is not visible anymore.” Partial visibility (glyph still straddling the left clip) = still visible = no reminder for that glyph. `viewX > 0` is neither necessary nor sufficient (clef at x=0 still on screen after a tiny scroll; a change-clef at x=500 is gone while viewX=0 never happens for that case). |
| Glyphs | Full-size current clef (`drawReminder`); key = current accidentals only (`previous=null`). | Unchanged. Naturals are a change mark. |
| Layout of overlay | If both shown: inset + clef + gap + key. If only clef: inset + clef. If only key: inset + key (no phantom clef gap). | Don’t leave a hole for a clef that is still on screen. |
| One jump width | Still **max** over staves of **full** potential strip (`inset + clefW + keyW + gaps`) at `visible.x`, even when overlay hidden. | First play jump must land past where the overlay **will** appear. Unchanged 2/3 contract. |
| Layered staves | Draw overlay **once** per Y-band: first staff of the band (`!layered`). | Two layered voices at the same Y would double-composite 0.55. Same pattern as background fill. |
| Scroll artefacts | In `MainFrame.createEditor`, `noteEditorScroll.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE)`. | Overlay is viewport-fixed. Blit copies it into the score. SIMPLE always paints the exposed region from the component. Slightly more paint on scroll; acceptable for a score. |
| Play dirty-rect | Unchanged note unions. Overlay is redrawn whenever the dirty clip **intersects** the strip (step 4 of paint). Do **not** union the full strip into every play dirty rect. | After SIMPLE_SCROLL_MODE, scroll is a full exposed-region paint. Play highlight of a note under the strip intersects the strip and gets overlay on top automatically. |
| Colour | Before overlay glyphs: `ThemeColor.ACTIVE_STAFF` if focused and not viewer, else `INACTIVE_STAFF`, unless the staff has a non-Default NWC colour (same rule as `drawContent`). | Today leftover colour from last element. |
| No new layout | Overlay remains paint-only. | Unchanged. |
| Lookup | One helper on `StaffEditor`: current in-force pair at viewX. Used by width, show-condition, and draw. Stop walking the list twice in `drawContent`. | Current code scans in `reminderWidthAt` and again in `drawReminder`. |

## Descope (explicit)

- Time signature reminder.
- Courtesy barline / background wash.
- `ARCHITECTURE.md`.
- Caching overlay element instances.
- Changing jump formulas.
- Graphics clip of music (overturned).

## Alternatives rejected

- Keep skip/cull of strip music: missing elements; contradicts “above other elements.”
- Per-staff overlay after that staff’s content: later staves cover it.
- `viewX > 0` as show gate: duplicates still-visible system-start glyphs.
- `BLIT_SCROLL_MODE` + union strip into every dirty rect: still copies overlay on scroll; SIMPLE is the actual fix.
- Overlay `setClip(null)` / paint outside Swing clip: paints outside dirty region, new artefacts.

---

# 3. Architecture

## Data flow — paint

```
ScoreEditor.paintComponent
  visible = getVisibleRect()
  reminderW = maxReminderWidth(visible.x)     // always; jump + overlay layout
  … fill clip, backgrounds, header …
  layered = false
  for staff (Y-cull):
    staff.drawContent(g, sdc)                 // NO reminder args, NO skip
    layered = staff.isLayeredWithNext()
  // overlay LAST
  if (visible != null):
    layered = false
    for staff (Y-cull, same as content):
      if (!layered):
        staff.drawReminderOverlay(g, visible.x, zoom)
      layered = staff.isLayeredWithNext()
```

`StaffEditor.drawContent`: restore to **pre-reminder** walk (staff lines full width of clip, then every `elementNeeded` element). Delete the `clipLeft` skip and the in-method `drawReminder` call.

`StaffEditor.drawReminderOverlay(g, viewX, zoom)`:

```
pair = currentClefKeyAt(viewX)
showClef = pair.clef != null && PlayHighlight.glyphOffscreenLeft(staff.x + clef.position, clef.getPreferredWidth(zoom), viewX)
showKey  = pair.key  != null && PlayHighlight.glyphOffscreenLeft(staff.x + key.position,  key.getPreferredWidth(zoom),  viewX)
if (!showClef && !showKey) return
g2 = g.create()
g2.setComposite(SRC_OVER, REMINDER_ALPHA)
g2.setColor(staff content colour)
dx = viewX + LEFT_MARGIN_FACTOR * zoom
if (showClef) { clef.drawReminder(...); dx += fullClefW + gap }
if (showKey)  { key.drawReminder(...) }
g2.dispose()
```

Do **not** `setClip` away from the incoming clip. Overlay only paints where Swing asked.

## Data flow — play jump (unchanged contract)

```
flushPlaying
  reminderW = maxReminderWidth(visible.x)   // even at viewX=0
  if shouldJump(longest, visible, reminderW):
    setViewPosition(advancedViewX(visible, reminderW))
  repaint(dirty)                            // still note unions only
```

`maxReminderWidth` still uses **full** strip (`reminderWidthAt`), not the maybe-smaller currently-shown overlay.

## Visibility helper (PlayHighlight, unit-testable)

```
static boolean glyphOffscreenLeft(double glyphX, double glyphW, double viewX) {
  return glyphX + glyphW <= viewX;
}
```

Right edge on the clip (`== viewX`) counts as gone. Straddling (`glyphX < viewX < glyphX+glyphW`) stays visible → no reminder for that glyph.

## Current pair

Package-private on `StaffEditor`:

```
record CurrentClefKey(ClefElement clef, KeySignatureElement key) {}
CurrentClefKey currentClefKeyAt(double viewX)
double reminderWidthAt(double viewX, double zoom)  // existing; uses pair + getFullSizeWidth / getReminderWidth
void drawReminderOverlay(Graphics g, double viewX, double zoom)
```

Walk `elements` / `getElementsToDraw()` as today. Last matching `ClefElement` / `KeySignatureElement` with `getPosition() <= viewX - x`.

## Unchanged

Layout/solvers/`NoteEditorBuider`/`StaffHeader`/player/`PlayHighlight` culling helpers and jump math. `ClefElement.drawReminder` / `getFullSizeWidth`, `KeySignatureElement.drawReminder` / `getReminderWidth`.

---

# 4. Affected files

**Change**

| Path | What |
|---|---|
| `src/main/java/net/cadrian/macchiatogui/gui/editor/StaffEditor.java` | Delete strip skip and in-`drawContent` overlay. Add `currentClefKeyAt`, `drawReminderOverlay`. `reminderWidthAt` uses the pair. `drawContent` signature stays `(g, sdc)`. |
| `src/main/java/net/cadrian/macchiatogui/gui/editor/ScoreEditor.java` | After the staff content loop, second Y-culled pass calling `drawReminderOverlay` on the first staff of each Y-band. |
| `src/main/java/net/cadrian/macchiatogui/gui/main/MainFrame.java` | After `new JScrollPane(result)`, `getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE)`. Import `JViewport`. |
| `src/main/java/net/cadrian/macchiatogui/gui/editor/PlayHighlight.java` | Add `glyphOffscreenLeft`. Jump APIs unchanged. |
| `src/test/java/net/cadrian/macchiatogui/gui/editor/TestPlayHighlight.java` | Tests for `glyphOffscreenLeft` (equal edge, straddling, fully left, fully right). Existing jump tests stay. |
| `src/test/java/net/cadrian/macchiatogui/gui/editor/TestStaffReminder.java` | Replace “show when viewX>0” intent with offscreen-left cases. Keep strip-width / playable tests. |

**Stay**

`ClefElement.java`, `KeySignatureElement.java` (unless colour must be set inside draw — prefer the caller). `ScoreLayout`, solvers, `StaffHeader`, `TestStaffClipCulling`.

No new production files. `CurrentClefKey` can be a nested record/class inside `StaffEditor` (package-private).

---

# 5. Rules & constraints

- Java 21, existing style, `import` over FQCN, KISS/YAGNI.
- No layout / solver / model changes.
- `PlayHighlight` stays Graphics2D-free. Visibility is numbers only.
- Restore composite via `create()`/`dispose()`, not `setComposite(SrcOver.derive(1f))` on the shared context.
- Incoming Swing clip is **intersected**, never expanded, never nulled.
- `reminderW` for jump: `(int) Math.ceil(w)` as `ScoreEditor.maxReminderWidth` already does.
- `playableWidth == 0` → no jump (already).
- Hidden elements: same as draw — if `!elt.isVisible()` and viewer mode, they still count as in-force if they sit in the list (clef/key are almost always DEFAULT). Do not invent a second visibility rule.
- Naming: keep `reminder` / `drawReminder` / `reminderWidthAt`. New: `drawReminderOverlay`, `glyphOffscreenLeft`, `currentClefKeyAt`.
- Do not scan the element list more than once per overlay/width call (pair helper).

---

# 6. BDD acceptance

Measurable goal: when the in-force clef and/or key has fully left the left clip, a 0.55 overlay of those glyphs is painted **after** all staff content; music in the strip is still painted; play jump still uses `width - reminderW`; scrolling does not blit overlay pixels into the score.

## Overlay above content

**GIVEN** two staves stacked, `viewX` past both system-start clefs  
**WHEN** `paintComponent`  
**THEN** overlay runs after every `drawContent`; second staff’s lines do not cover the first staff’s reminder  
Test: not an EDT paint. Logic: overlay is a separate ScoreEditor pass — `TestStaffReminder` does not paint; manual check. Code review: no `drawReminder` inside `drawContent`.

## Original still visible → no overlay

**GIVEN** clef at x=10 width=40, `viewX=20` (straddles)  
**WHEN** show-condition  
**THEN** `glyphOffscreenLeft(10, 40, 20)` is false → no clef reminder  
Test: `TestPlayHighlight.straddlingGlyphIsStillVisible`

**GIVEN** same clef, `viewX=50`  
**THEN** offscreen → reminder  
Test: `TestPlayHighlight.glyphFullyLeftOfViewIsOffscreen` (`10+40 <= 50`)

## Key or clef independently

**GIVEN** clef still visible, key fully left  
**THEN** overlay shows key only (drawn at `viewX+inset`, not after a phantom clef)  
Test: `TestStaffReminder.onlyOffscreenGlyphIsDrawnLayout` — assert layout helper: if `showClef=false, showKey=true`, start X = inset (expose a tiny `reminderOverlayStart` or test via `PlayHighlight` + documented layout in `StaffEditor` extracted as)

Keep layout in `StaffEditor`; add:

```
static double reminderDrawX(double viewX, double inset) { return viewX + inset; }
```

That’s too trivial. Assert the boolean pair instead:

`PlayHighlight.glyphOffscreenLeft` × two glyphs = four combinations in `TestPlayHighlight` or `TestStaffReminder`. Implementer: `shouldShowReminder(clefOff, keyOff) => clefOff || keyOff`.

```
static boolean shouldShowReminder(boolean clefOff, boolean keyOff) {
  return clefOff || keyOff;
}
```

Yes — put that one-liner next to `glyphOffscreenLeft` so the “or” is tested.

## Music not skipped

**GIVEN** element with `spanX1` inside the strip, `elementNeeded` true for the clip  
**WHEN** `drawContent`  
**THEN** it is drawn (no `spanX1 <= clipLeft` continue)  
Test: existing `TestStaffClipCulling` / `TestPlayHighlight.elementNeeded*` still pass; add no new skip helper. Regression is “do not add a strip cull.”

## Jump unchanged

Keep `TestPlayHighlight.jumpUsesPlayableTwoThirds`, `jumpLandsAtReminderEdge`, `insetAppliesEvenAtOrigin`, `noJumpWhenPlayableWidthZero`.

## Scroll mode

**GIVEN** editor tab created  
**THEN** viewport scroll mode is `SIMPLE_SCROLL_MODE`  
No unit test for MainFrame wiring (would need Swing). Manual: scroll right then left, overlay does not smear. Implementer must set the mode; plan step is explicit.

## Failure / edge

**GIVEN** no clef yet  
**THEN** no NPE; key-only or nothing  
Test: `TestStaffReminder.missingClefZeroClefWidth` (already)

**GIVEN** `viewX == 0` and system-start clef at x>0 still to the right of 0  
**THEN** glyph not offscreen left → no overlay  
Test: `TestPlayHighlight.glyphToTheRightOfViewIsVisible` (`glyphX > viewX`)

**GIVEN** right edge exactly `viewX`  
**THEN** offscreen (gone)  
Test: `TestPlayHighlight.glyphRightEdgeAtViewXIsOffscreen`

---

# 7. Test strategy

- **Unit:** `glyphOffscreenLeft` + `shouldShowReminder` in `TestPlayHighlight` (home for viewport geometry). Keep all existing jump tests.
- **Unit:** `TestStaffReminder` strip-width / playable — keep. Remove any comments/tests that encode `viewX>0` as the show gate (there are none today that call a show function; don’t add one that uses `viewX>0`).
- **Do not** add EDT/`paintComponent` e2e.
- **Manual:** open `sol-score.nwctxt`. (1) At origin, no overlay. (2) Scroll until the start clef has fully left → overlay appears. (3) Scroll so a mid-score clef change’s original is still in view → that staff has no duplicate. (4) After it leaves, overlay switches to the new clef. (5) Notes/beams/barlines in the left strip still draw. (6) Overlay sits on top of them, translucent. (7) Scroll back and forth: no smeared glyphs. (8) Play: jump still lands at strip edge.
- Run `TestPlayHighlight` + `TestStaffReminder` + full `Macchiato-gui` suite.
- No timeouts/retries.

---

# 8. Open questions

none

---

# Implementation order (for the dev agent)

1. `PlayHighlight.glyphOffscreenLeft` + `shouldShowReminder`; tests.
2. `StaffEditor`: extract `currentClefKeyAt`; strip skip **out** of `drawContent`; overlay **out** of `drawContent`; add `drawReminderOverlay` using offscreen-left + independent glyphs + colour + create()/dispose().
3. `ScoreEditor`: post-content overlay pass, layered-once.
4. `MainFrame.createEditor`: `SIMPLE_SCROLL_MODE`.
5. Adjust `TestStaffReminder` comments/cases; run tests; append dated `design.md`; notify user that `design.md` changed.

---

# What not to do

- Do not clip or skip music in the strip.
- Do not draw the overlay inside `StaffEditor.drawContent`.
- Do not gate on `visible.x > 0`.
- Do not leave blit scroll mode.
- Do not change jump math or reminder glyph helpers.