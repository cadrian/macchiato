---
type: Plan
title: "F11 / layering: pin first visible barline"
description: "Status: READY for implementation — decisions locked 2026-08-31."
---


**Status: READY for implementation** — decisions locked 2026-08-31.

Do **not** implement until this plan is confirmed. Project rule: design first, explicit confirmation, then implement. Implementation agent: after tests pass, append a dated `design.md` section (project AGENTS.md) — this plan does not edit `design.md`.

This **modifies** the F11 / layering viewport part of `peon-plan/overview-done-2026-08-31-19-58.md`. Play auto-scroll is **unchanged**. Do not reopen play policy, 2/3 jump, longest-start trigger, or `flushPlaying` order.

# 1. Context

Previous story (auto-scroll + F11 restore) is **already in the tree**. F11 / “Allow Layering in Edit Mode” still changes which bar sits at the left of the viewport.

**Two independent causes, both real:**

1. **Bug in current restore.** `ScoreEditor.restoreViewport` does **not** keep `viewX`. It calls `PlayHighlight.advancedViewX(getVisibleRect())` — the **play** 2/3 jump. Every relayout therefore jumps the viewport right by `2/3 * visW`, then clamps. That alone changes the leftmost bar. Play jump must stay only in `flushPlaying`.

2. **Layout X is not invariant.** Previous plan claimed “horizontal note X does not change; only staff Y stacking changes.” That is **false enough to matter**. `computePreferredSize` rebuilds `ScoreLayout` from scratch (`setMinSlicePositions` then solvers). Viewer/layering also restacks Y (`isLayeredWithNext`). After `solve`, `StaffHeader.setTimeSlices` rebuilds `barPositions` from the focused staff’s `BarElement.getPosition()`. Those X values can differ from the pre-relayout list, so a pixel-`viewX` restore (even a correct one) still shows a different barline at the left clip.

User request: the **first visible bar on the left** must keep the **same exact screen X** after the relayout.

Play auto-scroll, dirty-rect, clip culling, solvers: out of scope.

`notes.org` sticky clef/key/time on the left: still a **separate** idea — out of scope.

# 2. Design decisions

## Locked from previous plan — do not reopen

- Relayout restore runs on **every** `computePreferredSize` (Viewer Mode **and** layering-in-edit), not F11-only.
- Snapshot **before** `layout.solve` / `setSizes`; restore in the existing nested `invokeLater` after `revalidate`, before `repaint`.
- No `scoreEditor.setBounds` in `ScoreLayout.setSizes` (already deleted — do not put it back).
- `viewport.setViewPosition` (parent is `JViewport`). Skip restore if not showing (`getParent()` null / `getVisibleRect` empty).
- Vertical: keep focused-staff-relative Y (`yInStaff` + new staff Y), clamped. Unchanged.
- Play path: `flushPlaying` still uses `advancedViewX` **only there**. `stopPlaying` still does not scroll.

## Overturned: “keep pixel viewX”

**Do not** restore `visible.x` as the post-layout view X (and **never** `advancedViewX` on this path).

**Do** restore so a chosen **barline** stays at the same screen X:

```
offset = oldBarX - oldViewX          // pixels from left clip to that barline (may be 0)
viewX' = round(newBarX - offset)     // = round(newBarX - oldBarX + oldViewX)
```

If layout does not move that bar, `viewX' == oldViewX`. If it does, the barline stays glued to the same place in the viewport.

## Which barline (user 2026-08-31: **A**)

**First on-screen barline**, left to right.

On-screen means the barline is in the **open-closed** clip `[viewX, viewX + viewW)`:

```
viewX <= barX < viewX + viewW   and   barX > 0
```

Pick the **smallest index** that matches. Header index 0 is unused (`StaffHeader.setTimeSlices` starts at bar 1; draw already skips `position <= 0`) — skip those slots.

**Right bound is required.** `barX >= viewX` alone would pick a bar far off the right of a long empty stretch and drag the viewport. “On-screen” includes the clip width.

## Fallback when no barline is on screen

Long measure: previous bar is left of the clip, next bar is right of the clip.

1. **Owning bar (B):** last index with `0 < barX <= viewX`. Same offset formula (offset is **negative**; pins that off-screen-left barline so the same measure stays under the left clip if widths change).
2. Else (no bars / `barPositions` null): keep **pixel** `oldViewX`.

If the chosen index is missing after relayout (should not happen on F11; bars are not added/removed): pixel `oldViewX`.

Then `clampView` to `[0, max(0, prefW - visW)]` × Y as today.

## Bar identity source

Use **`StaffHeader.barPositions`**, not a walk of `StaffEditor` elements.

- Same list the header ticks/numbers use — that **is** the “displayed bar.”
- Focused-staff only (`setTimeSlices` already filters `event.getStaff().isFocused()`). Focused staff is snapshotted and not changed by F11.
- Cross-staff bar X is aligned by existing `SamePosition` constraints; header X is the displayed one.
- Snapshot the list **before** `solve` (old X). After `solve`, `setTimeSlices` has new X at the **same indices**.

Do **not** hide `Visibility.NEVER` elements from layout in this story (paint already skips them in viewer mode). Layout-shrink of hidden notation is a different story and would move bars for a different reason.

## Helpers stay on `PlayHighlight`

Do not add a `ViewportRestore` type. Continue the previous plan’s home for restore arithmetic. Package-visible statics, no Swing beyond `Rectangle` / `Point` (already used).

# 3. Architecture

```
computePreferredSize (EDT later)
  snapshot ViewportAnchor:
    viewX, viewW, focusedStaff, yInStaff
    bars[] = staffHeader bar X (copy)
    barIndex = first on-screen, else owning, else -1
    (if barIndex >= 0) oldBarX = bars[barIndex]
  layout.solve; layout.setSizes          // rebuilds staffHeader.barPositions
  invokeLater:
    revalidate()
    restore:
      if barIndex valid in new barPositions:
        viewX' = round(newBarX - oldBarX + oldViewX)
      else:
        viewX' = oldViewX
      viewY' = focusedStaff.y + yInStaff
      clamp; viewport.setViewPosition
    repaint()
```

`flushPlaying` unchanged: `shouldJump` → `advancedViewX` → `clampView`. Do not share that call with restore.

## ViewportAnchor (ScoreEditor inner class — extend)

Today: `focusedStaffIndex`, `yInStaff`.

Add:

```
int viewX
int barIndex          // -1 = no bar
double oldBarX        // meaningful iff barIndex >= 0
```

Do not store the whole bars array on the anchor — only the chosen index + old X. After relayout, read **new** X from `staffHeader` by index.

## StaffHeader

`barPositions` is private with no getter. Add package-visible:

```
int getBarCount()
double getBarPosition(int index)   // 0 if index out of range / list null
```

or a defensive copy `List<Double> getBarPositions()`. Prefer count + get (no extra list alloc on every relayout). Null list → count 0.

Do not change `setTimeSlices` / draw.

## New helpers (`PlayHighlight`)

```
static final int NO_BAR = -1

/** skip barX <= 0; first index with viewX <= barX < viewX+viewW; else NO_BAR */
static int firstOnScreenBarIndex(List<Double> bars, int viewX, int viewW)

/** skip barX <= 0; last index with barX <= viewX; else NO_BAR */
static int owningBarIndex(List<Double> bars, int viewX)

static int pickBarIndex(List<Double> bars, int viewX, int viewW)
  first on-screen, else owning, else NO_BAR

static int restoreViewX(int oldViewX, double oldBarX, double newBarX)
  (int) Math.round(newBarX - oldBarX + oldViewX)

/** null/empty list → NO_BAR; null element skipped */
```

Accept `List<Double>` to match header, **or** `double[]` plus a tiny adapter in `ScoreEditor`. Prefer `List<Double>` with null-safe empty.

`restoreViewY` / `clampView` unchanged.

Optional: `PlayHighlight` helper to read header into a `List` — skip; `ScoreEditor` can pass header values via a short local list **or** change helpers to `(StaffHeader, …)` which pulls tests toward Swing. **Keep helpers on `List<Double>` / primitives.** `ScoreEditor` builds a short list only if needed; even better: helpers that take `(int count, DoubleUnaryOperator barAt)` is overkill. Simplest for tests: `List<Double>`. For production, `ScoreEditor` can copy `count` doubles into an `ArrayList` once per snapshot — cheap.

Better: helpers take `double[]` with unused 0 slots. `ScoreEditor` copies `getBarCount()` entries. Fine either way — implementer picks `List<Double>` **or** `double[]`, one of them, tests match.

# 4. Affected files

**Change**

| Path | What |
|---|---|
| `src/main/java/net/cadrian/macchiatogui/gui/editor/PlayHighlight.java` | `firstOnScreenBarIndex`, `owningBarIndex`, `pickBarIndex`, `restoreViewX`. Do **not** change play jump helpers. |
| `src/main/java/net/cadrian/macchiatogui/gui/editor/StaffHeader.java` | Package-visible `getBarCount()` + `getBarPosition(int)`. Null-safe. |
| `src/main/java/net/cadrian/macchiatogui/gui/editor/ScoreEditor.java` | Extend `ViewportAnchor`. `snapshotViewportAnchor`: capture `viewX`, pick bar from **current** header. `restoreViewport`: `restoreViewX` from **new** header X at that index; **delete** the `advancedViewX` call on this path. Y restore unchanged. |

**Tests** (extend existing class — do not add a new test class)

| Path | What |
|---|---|
| `src/test/java/net/cadrian/macchiatogui/gui/editor/TestPlayHighlight.java` | Bar pick + restore-X arithmetic. Keep existing play-jump and `restoreViewAfterLayeringYChange`. |

**Unchanged**

- `flushPlaying` / `applyPlayingAt` / `stopPlaying`
- `ScoreLayout` (no `setBounds` reintroduction)
- Solvers, `TimeSlice`, clip culling, `MainFrame` F11 binding
- `StaffEditor.isLayeredWithNext` / viewer paint skip

# 5. Rules & constraints

- Java 21, existing style, imports not FQCN, KISS/YAGNI.
- Restore X **must not** call `advancedViewX`. That helper is play-only.
- Do not expand dirty union. Do not scroll from `stopPlaying`.
- Do not change layout math to “make X stable.” Pin the viewport to the bar instead.
- Do not walk every staff for bars; header list is the source of truth.
- `ScoreEditor` stays `Scrollable`; `getScrollableTracksViewportWidth` unchanged.
- Header bar X is staff-local; `staff.setX(0)` in `setSizes` so it is component X today. Restore formula uses header X vs `getVisibleRect().x` (component space) — same as now. If staff X ever becomes non-zero, add `staff.getX()`; **do not** invent that now.
- Logging: none on the restore path.
- Docs: implementation agent appends dated `design.md` **after** tests pass and notifies the user (standing instruction).
- Do not implement sticky clef. Do not exclude hidden events from solvers.

# 6. BDD acceptance

Bar lists below skip unused index 0 in prose; tests should include a `0.0` at slot 0 if matching header, or use a list of only real bars — **be consistent with the helper** (helper skips `barX <= 0`, so both work).

## Pick — first on-screen bar

**GIVEN** bars `[0, 100, 400, 800]`, viewX=350, viewW=300  
**WHEN** `firstOnScreenBarIndex` / `pickBarIndex`  
**THEN** index of 400 (400 is in `[350, 650)`)

Test: `TestPlayHighlight.firstOnScreenBarIsLeftmostVisibleBarline`

## Pick — barline exactly at left clip

**GIVEN** bars `[0, 100, 400, 800]`, viewX=400, viewW=300  
**THEN** index of 400 (offset 0)

Test: `TestPlayHighlight.barlineExactlyAtLeftClipIsChosen`

## Pick — ignore bar off the right

**GIVEN** bars `[0, 100, 5000]`, viewX=200, viewW=300  
**THEN** `firstOnScreenBarIndex` = NO_BAR (100 < 200, 5000 >= 500); `pickBarIndex` = owning bar 100

Test: `TestPlayHighlight.offRightBarlineIsNotFirstVisible`

## Pick — inside a long measure (fallback owning)

**GIVEN** bars `[0, 100, 900]`, viewX=400, viewW=200  
**THEN** no on-screen bar; `pickBarIndex` = 100

Test: `TestPlayHighlight.noOnScreenBarFallsBackToOwningBar`

## Pick — empty / all zeros

**GIVEN** null or `[0, 0]`  
**THEN** `pickBarIndex` = NO_BAR

Test: `TestPlayHighlight.noBarsYieldsNoBarIndex`

## Restore X — preserve screen offset

**GIVEN** oldViewX=350, oldBarX=400 (offset 50), newBarX=450  
**WHEN** `restoreViewX`  
**THEN** 400  
(bar stays 50 px from left clip: 450 - 50 = 400)

Test: `TestPlayHighlight.restoreViewXKeepsBarAtSameScreenX`

## Restore X — layout unchanged is identity

**GIVEN** oldViewX=800, oldBarX=800, newBarX=800  
**THEN** 800

Test: `TestPlayHighlight.restoreViewXIdentityWhenBarDidNotMove`

## Restore X — offset zero (bar at clip)

**GIVEN** oldViewX=800, oldBarX=800, newBarX=860  
**THEN** 860

Test: `TestPlayHighlight.restoreViewXWhenBarWasAtClip`

## Restore Y (regression)

**GIVEN** yInStaff=20, newStaffY=80  
**THEN** 100

Existing: `TestPlayHighlight.restoreViewAfterLayeringYChange` — do not weaken.

## Failure — restore must not play-jump

**GIVEN** visible `[800,0,300,200]`  
**THEN** `advancedViewX` = 1000, but restore uses `restoreViewX` / oldViewX, **not** 1000

Test: `TestPlayHighlight.restoreViewXIsNotPlayJump` — assert `restoreViewX(800, 800, 800) == 800` and `advancedViewX != 800` for that rect (documents the split). Implementer also **must** delete `advancedViewX` from `restoreViewport` (code review / grep).

## Integration (manual)

**GIVEN** `sol-score.nwctxt`, scroll so a barline (or a mid-measure) is at/near the left clip, press F11  
**THEN** that first on-screen barline (or, if none, the same measure under the clip) stays at the same screen X; focused staff Y still tracks; toggling F11 again keeps the same bar glued; play 2/3 jump still works **during play**, not on F11.

# 7. Test strategy

- Geometry only in `PlayHighlight` (no Graphics2D, MIDI, EDT, font, `StaffHeader` construction).
- Do **not** construct `PositionedMusicalElement` / `StaffEditor` / `ScoreEditor`.
- Extend `TestPlayHighlight`. Keep clip tests in `TestStaffClipCulling`.
- Existing play-jump tests stay green; this story does not change them.
- No timeouts. Pure functions.
- After unit green: manual F11 at mid `sol-score.nwctxt` with a bar near the left edge **and** with the left clip mid-measure.
- Grep `restoreViewport` — it must not contain `advancedViewX`.

# 8. Open questions

none

## Decision log (do not re-ask)

| Item | Choice |
|---|---|
| Which bar | **A** — first on-screen barline `viewX <= barX < viewX+viewW` |
| Fallback | owning bar (`barX <= viewX`), then pixel `viewX` |
| Motion | `viewX' = round(newBarX - oldBarX + oldViewX)`, keep Y recipe |
| Source | `StaffHeader` bar list (focused staff), snapshot before solve |
| Play jump | unchanged; **forbidden** on relayout restore |
| Pixel-X restore | only if no bar index |
| Hidden notation layout | not this story |
| Sticky clef | out of scope |

## Implementation notes (for the dev agent)

1. Add pick/restore-X helpers + tests **first** (red/green on geometry).
2. Expose header bar count/position; extend `ViewportAnchor`; fix `snapshotViewportAnchor` / `restoreViewport` (remove `advancedViewX` there).
3. Do not touch `flushPlaying`.
4. Run `TestPlayHighlight` + full test suite.
5. Append dated `design.md` section; send `design.md` to the user.

Current bug to delete (`ScoreEditor.restoreViewport`):

```
final int newViewX = PlayHighlight.advancedViewX(getVisibleRect());
```

Replace with `restoreViewX` / fallback `anchor.viewX`, then existing `clampView`.
