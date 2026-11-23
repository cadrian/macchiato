---
type: Plan
title: "Auto-scroll on play + keep viewport on F11 / layering"
description: "Status: READY for implementation — decisions locked 2026-08-31."
---


**Status: READY for implementation** — decisions locked 2026-08-31.

# 1. Context

Previous story (2026-08-31 dirty-rect + clip) froze auto-scroll as a TODO on `ScoreEditor.flushPlaying` (after highlight apply, before dirty `repaint`). Playback coalesces MIDI times on the EDT and dirty-repaints flipped notes. It does **not** move the `JScrollPane` viewport, so long scores play off-screen.

F11 (`MainFrame` root pane `toggleViewerMode` → `viewerMode` toggle → `ScoreEditor.refreshFromToolBar` → `computePreferredSize`) turns on Viewer Mode. That sets `StaffEditor.isLayeredWithNext()` from `WithNextStaff:Layer`, so `ScoreLayout.setSizes` stacks those staves on one Y band and shrinks preferred height. `layout.setSizes` also calls `scoreEditor.setBounds(0, 0, w, h)` then nested `revalidate()`. Viewport jumps to the top/left — current bar / focused staff is lost.

Same relayout path: toolbar “Allow Layering in Edit Mode”.

`notes.org` “Smoother scrolling on play” is the UX goal. Sticky clef/key/time on the left is a **separate** idea — out of scope.

**Do not implement until this plan is confirmed.** Project rule: design first, explicit confirmation, then implement. Implementation agent: after tests pass, append a dated `design.md` section (project AGENTS.md) — this plan does not edit `design.md`.

# 2. Design decisions

## Locked from 2026-08-31 freeze — do not reopen

- One EDT `flushPlaying` is the only player→UI marshalling point.
- Order: drain times → apply highlight → **then auto-scroll** → then `repaint(dirtyUnion)`.
- Do **not** expand dirty union to the new viewport (`JScrollPane` paints newly exposed bands).
- Play-cursor rect ≠ dirty union. Reuse `PlayHighlight` span→`Rectangle` helpers; add jump geometry beside them.
- `playingElements` stays valid after flush.
- Drain every timestamp in order (not latest-only). Jump **once** at the end of the flush, not per MIDI event.
- Scroll on EDT only. No extra 16 ms timer. No viewport bitmap.

## Play auto-scroll (locked)

**Policy:** emacs-style **fixed jump**, not NWC whole-page, not micro-nudge, not animated follow.

**Motion:** `viewX' = viewX + (visible.width * 2) / 3` (integer). Score moves **left** by two thirds of the viewport. Overlap = remaining 1/3. Keep `viewY`. Clamp `viewX'` to `[0, max(0, prefW - visW)]`. If `prefW <= visW`, never jump X (`Scrollable` already tracks viewport width).

**Not** `viewX' = noteX - width/3` (that would pin the note). **Not** `scrollRectToVisible` on the tiny note rect (that is keep-in-view). Build a viewport-sized rect at the new origin (or `JViewport.setViewPosition`).

**Trigger:** among timed elements that **start this flush** (highlight flipped off→on in `applyPlayingAt` across the drained timestamps), take the one with **max `getDuration()`**. Tie → smaller X (leftmost). Jump **only if** that element’s `getPosition()` (component X = `staff.getX() + position`) is in the **right third or further**: `noteX >= visible.x + (visible.width * 2) / 3`. After a jump, play sits in the left 2/3, so the next jump waits until an attack reaches the last third again.

Rationale (user): “when the longest note starts playing (e.g. a whole note against several quarters that are not seen), move the score left two thirds of the page.” Last-third gate (user confirmed): a whole that starts in the left 2/3 must **not** jump (Play at t=0 on a whole-note score stays put).

Skip: timeless (`isTimeless()` — already skipped in `applyPlayingAt`), viewer-hidden (`viewerMode && !elt.isVisible()`, same as paint). Include notes, chords, rests that `playAt` highlights — duration is the discriminator; do not special-case rests.

Tempo/CC-only flush (no starts) → no scroll.

Safety: a start already **off the right** (`noteX >= visible.x + visible.width`) is in the jump zone (`>= viewX + 2/3 w`). One jump per flush; if still short (huge time gap in one flush), the next flush repeats. No catch-up loop.

Vertical: **do not** change `viewY` on play. Focused staff is already the user’s vertical place.

Stop: `stopPlaying` does **not** scroll.

## F11 / layering viewport (locked)

**Cause:** any `computePreferredSize` rebuilds staff Y. Horizontal note X does not change; vertical staff Y does. `ScoreLayout.setSizes` ends with `scoreEditor.setBounds(startx, starty, preferredWidth, preferredHeight)` at `(0,0)` — that plus `revalidate` is why the viewport jumps.

**Fix:** relayout **preserves musical viewport** (not F11-only). Covers Viewer Mode **and** layering-in-edit.

1. **Before** `layout.solve` / `setSizes`, snapshot:
   - `viewX = getVisibleRect().x`
   - focused staff index (`focusedStaff`)
   - `yInStaff = visible.y - staff.getY()` (pixel offset inside that staff; 0 if none)
2. **Stop** calling `scoreEditor.setBounds(...)` in `ScoreLayout.setSizes`. Preferred size + `revalidate` is enough; `JViewport` owns the view location.
3. **After** `revalidate` (existing nested `invokeLater` that already `revalidate(); repaint();`), restore:
   - `viewX` unchanged, clamped to `[0, max(0, prefW - visW)]`
   - `viewY = focusedStaff.getY() + yInStaff`, clamped to `[0, max(0, prefH - visH)]`
   - `viewport.setViewPosition(new Point(viewX, viewY))` — clearer than `scrollRectToVisible` after a size change. Parent of `ScoreEditor` is the `JViewport` (`MainFrame.createEditor`: `new JScrollPane(result)`).

If not yet showing (`getParent()` null / `getVisibleRect` empty), skip restore.

During play, F11 restore then a later `flushPlaying` may auto-scroll. Intended.

File-load `computePreferredSize` with view at origin: restore is a no-op.

# 3. Architecture

## Play auto-scroll

```
PlayerLoop ──onEvent(t)──► enqueue + one invokeLater
EDT flushPlaying
  List started = empty
  drain t…:
    for each staff: dirty = union(staff.applyPlayingAt(t, started))
  if shouldJump(longest(started), getVisibleRect()):
    viewX' = visible.x + (visible.width * 2) / 3   // clamp
    scroll to (viewX', visible.y)
  if dirty union non-empty → repaint(union)
```

`PlayHighlight` stays free of paint/font/MIDI: pure geometry.

`StaffEditor.applyPlayingAt(long time)` today returns dirty or null. Extend to also report starts (same loop: `was == false && now == true`). Do **not** add a second walk of `elements`.

Do **not** call leftover `StaffEditor.playingAt(long)` (pre-dirty-rect, mutates without dirty/starts). Leave it unless it is already unused — then delete only if the compiler shows zero callers; do not spend a story on cleanup.

## Relayout viewport restore

```
computePreferredSize (EDT later)
  snapshot ViewportAnchor from getVisibleRect() + focused staff
  layout.solve; layout.setSizes        // no setBounds on ScoreEditor
  invokeLater:
    revalidate()
    restoreView(anchor)
    repaint()
```

## New helpers (`PlayHighlight`)

Package-visible statics. No Swing beyond `java.awt.Rectangle` / `Point` (already used).

```
boolean inJumpZone(double noteX, Rectangle visible)
  visible == null || width <= 0 → false
  noteX >= visible.x + (visible.width * 2) / 3.0

int advancedViewX(Rectangle visible)
  visible.x + (visible.width * 2) / 3

Point clampView(int viewX, int viewY, int prefW, int prefH, int visW, int visH)
  x in [0, max(0, prefW-visW)], y in [0, max(0, prefH-visH)]

int restoreViewY(int yInStaff, int newStaffY)
  newStaffY + yInStaff

int compareStarts(long durA, double xA, long durB, double xB)
  longer duration wins; equal duration → smaller x
```

Optional tiny holder (same file or package in ScoreEditor):

```
final class PlayStart {
  final double x;    // component space
  final long duration;
}
```

YAGNI: do **not** introduce a `PlayCursor` type. A `PlayStart` (x + duration) is the minimum the jump needs.

# 4. Affected files

**Change**

| Path | What |
|---|---|
| `src/main/java/net/cadrian/macchiatogui/gui/editor/PlayHighlight.java` | `inJumpZone`, `advancedViewX`, `clampView`, `restoreViewY`, `compareStarts` |
| `src/main/java/net/cadrian/macchiatogui/gui/editor/ScoreEditor.java` | `flushPlaying`: collect starts, jump once, then dirty `repaint`. Remove the auto-scroll TODO comment. `computePreferredSize`: snapshot → solve/setSizes → `revalidate` → restore view → `repaint`. |
| `src/main/java/net/cadrian/macchiatogui/gui/editor/StaffEditor.java` | `applyPlayingAt(long time, List<PlayStart> started)` (or overload): on off→on, append `new PlayStart(x+position, getDuration())` after visibility check. Keep returning dirty union. |
| `src/main/java/net/cadrian/macchiatogui/gui/editor/layout/ScoreLayout.java` | `setSizes`: delete `scoreEditor.setBounds(startx, starty, preferredWidth, preferredHeight)`. Still `setPreferredSize`. |

**New tests** (extend existing class — do not add a third play test class)

| Path | What |
|---|---|
| `src/test/java/net/cadrian/macchiatogui/gui/editor/TestPlayHighlight.java` | jump-zone, 2/3 advance, longest-wins, clamp, Y restore arithmetic |

**Unchanged**

- Clip culling, dirty-rect math, `PlayPauseButton`, `PlayerLoop` / `PlayerImpl`, solvers, `MainFrame` F11 binding (already `refreshFromToolBar`).
- `MusicalEvent.getDuration()` / `getPosition()` already exist — no model change.
- Zoom (field is `final` `DEFAULT_ZOOM`) — not this story.

# 5. Rules & constraints

- Java 21, existing style, imports not FQCN, KISS/YAGNI.
- Highlight apply and dirty `repaint` stay in **one** `flushPlaying`.
- No `BufferedImage`. No 16 ms timer. No `g.setClip` expansion.
- Do not expand dirty union to the new viewport.
- `playAt` / `playingElements` / start collection **EDT only**.
- Do not fix `PlayerImpl`. Do not add sticky clef / playhead line.
- After F11, horizontal note X unchanged; only staff Y stacking changes.
- `ScoreEditor` stays `Scrollable`; `getScrollableTracksViewportWidth` unchanged.
- Jump uses `getVisibleRect()` (component space) — same space as `staff.x + elt.getPosition()`.
- Logging: no per-note debug on the play path.
- Docs: implementation agent appends dated `design.md` **after** tests pass and notifies the user (standing instruction).

# 6. BDD acceptance

## Play — no jump in left two-thirds

**GIVEN** visible `[0,0,300,200]`, longest starter x=100  
**WHEN** `inJumpZone(100, visible)`  
**THEN** false  

Test: `TestPlayHighlight.noJumpWhenStartInLeftTwoThirds`

## Play — jump 2/3 when start is in the last third

**GIVEN** visible `[0,0,300,200]`, longest starter x=210  
**WHEN** jump  
**THEN** `inJumpZone` true; `advancedViewX` = 200  

Test: `TestPlayHighlight.jumpTwoThirdsWhenStartInRightThird`

## Play — several notes start together, longest wins

**GIVEN** 16th x=250 dur=1 and whole x=240 dur=16  
**WHEN** `compareStarts`  
**THEN** whole (x=240) wins  

Test: `TestPlayHighlight.longestStartingNoteIsAnchor`

## Play — equal duration → leftmost

**GIVEN** two wholes x=210 and x=250, same dur  
**THEN** x=210 wins  

Test: `TestPlayHighlight.equalDurationPicksLeftmost`

## Play — nothing starts

**THEN** no scroll (implementer: `started` empty → skip)  

Test: `TestPlayHighlight.noScrollWhenNothingStarts` — `inJumpZone` not called; empty list → no jump. Assert helper: treat `Double.NaN` / empty as not in zone, or a `shouldJump(List)` that returns false on empty.

Add:

```
static PlayStart longest(List<PlayStart> started)  // null if empty
static boolean shouldJump(PlayStart s, Rectangle visible)
  s != null && inJumpZone(s.x, visible)
```

Test: `TestPlayHighlight.shouldJumpFalseWhenNothingStarts`

## Play — already past the right edge

**GIVEN** visible `[0,0,300,200]`, starter x=400  
**THEN** `inJumpZone` true  

Test: `TestPlayHighlight.jumpWhenAlreadyPastRightEdge`

## Play — start of score already on screen

**GIVEN** starter x=10, visible `[0,0,300,200]`  
**THEN** no jump  

Test: `TestPlayHighlight.noScrollAtStartIfAlreadyVisible`

## Play — clamp at end of score

**GIVEN** visible.x=800, width=300, prefW=1000  
**WHEN** `clampView(advancedViewX = 1000, …)`  
**THEN** viewX = 700 (`1000-300`)  

Test: `TestPlayHighlight.jumpClampsAtScoreEnd`

## F11 — keep X and focused staff

**GIVEN** viewX=800, focused staff y=400, visible.y=420 → yInStaff=20; after layering staff.y=80  
**THEN** restoreViewY = 100; viewX stays 800  

Test: `TestPlayHighlight.restoreViewAfterLayeringYChange`

## Failure — stop

**GIVEN** playing + auto-scroll  
**WHEN** `stopPlaying`  
**THEN** no extra scroll; highlights clear as today  

(no new stop test — do not call jump from `stopPlaying`)

## Integration (manual)

**GIVEN** `sol-score.nwctxt` play  
**THEN** viewport jumps 2/3 when a long note (or any attack) starts in the last third; Play at t=0 does not jump; Stop does not jump; F11 mid-score keeps the same bar X and focused staff on screen; toggling F11 again restores the unlayered staff Y.

# 7. Test strategy

- Geometry only in `PlayHighlight` (no Graphics2D, MIDI, EDT, font).
- Do **not** construct `PositionedMusicalElement` / `StaffEditor`.
- Extend `TestPlayHighlight` — keep clip tests in `TestStaffClipCulling`.
- Existing layout tests (`TestBeamStraighter`, `TestChordLayout`, …) stay green; this story does not change layout math except removing `setBounds`.
- No timeouts. Pure functions.
- Manual after unit green: F11 at mid `sol-score.nwctxt`; play across a page boundary.

# 8. Open questions

none

## Decision log (do not re-ask)

| Item | Choice |
|---|---|
| Policy | A with 2/3 jump (not B, not C) |
| Motion | `viewX += 2/3 * visible.width`, keep viewY |
| Trigger | longest **start this flush**; last-third or off-right only |
| Tie | smaller X |
| F11 | every `computePreferredSize`; drop `setBounds`; restore X + focused-staff-relative Y |
| Cursor Y on play | unchanged |
| Hidden in viewer | skip `!isVisible()` starters |

# Implementation notes (for the dev agent)

1. Add `PlayStart` + helpers + tests **first** (red/green on geometry).
2. Change `applyPlayingAt` to collect starts; wire `flushPlaying` jump; `stopPlaying` untouched.
3. Drop `setBounds`; snapshot/restore in `computePreferredSize`.
4. Run `TestPlayHighlight` + full test suite.
5. Append dated `design.md` section; send `design.md` to the user.

`flushPlaying` insertion point (today):

```
ScoreEditor.java ~354-374
  after the drain/apply loop (line 363)
  replace the TODO comment (line 364)
  before dirty repaint (lines 365-367)
```

`computePreferredSize` insertion: `ScoreEditor.java` ~275-298, inside the `invokeLater` **before** `layout.solve`, and in the nested `revalidate` runnable.

`ScoreLayout.setSizes`: last line `scoreEditor.setBounds(...)` (~209) — delete that call only.
