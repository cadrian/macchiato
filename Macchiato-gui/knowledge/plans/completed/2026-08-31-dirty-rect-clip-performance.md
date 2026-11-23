---
type: Plan
title: "Drawing performance: dirty-rect + clip (no full-score bitmap)"
description: "Status: DONE — 2026-08-31"
---


**Status: DONE — 2026-08-31**

# 1. Context

Playback (`ScorePlayer.Listener.onEvent` → `ScoreEditor.playingAt`) currently mutates highlight state on the **player thread** and does `SwingUtilities.invokeLater(this::repaint)` on **every MIDI timestamp**. `paintComponent` then:

- fills the clip with the editor background,
- redraws **every** staff background, **all** Bravura `staff5LinesWide` tiles across the full staff width, and **every** element on every staff,
- ignores `Graphics` clip except for the initial `fillRect`.

`StaffEditor.drawContent` uses `clipmax = x + width` (staff **content** width), **not** the viewport/dirty clip. Same for `StaffHeader` bar ticks. Scrolling therefore still draws off-screen notes and staff-line tiles. `StaffEditor.playingAt` scans all elements and mutates `playing` / `playingElements` while the EDT paints (`PositionedMusicalElement.draw` reads `isPlaying()`).

Playback coloring (`isPlaying() ? ThemeColor.PLAY_HIGHLIGHT : getColor()`) only changes a few notes per tick. Full-score `BufferedImage` caching fights that (punch holes, reassemble beams). Agreed approach: **honor clip + dirty-rect `repaint(x,y,w,h)`**, no raster cache.

Out of scope (do not implement here):

- Auto-scroll playing notes into view (`ScoreEditor.playingAt` TODO). Compatibility constraints are frozen in §2 / §3 so that feature can be added without changing clip, dirty-rect, or coalescing.
- Full-score or viewport `BufferedImage` cache.
- Layout-solver caching (`TimeSlice.computeMaxWidth` — already deferred in design.md 2026-08-29).
- Per-note beam color (beam is currently drawn by the **last** group member's color). Dirty-rect expansion still redraws the whole group.
- Rewriting `drawStaff`'s last-tile flush loop (bounded; not the hot path once clipped).

# 2. Design decisions

| Decision | Choice | Why |
|---|---|---|
| Cache strategy | **None.** Dirty-rect + clip. | Playback recolors notes in place; a static bitmap requires punching and re-compositing beams. Swing already double-buffers. |
| Playback updates | Coalesce on EDT; `repaint(unionRect)` only if any highlight actually flipped | MIDI timestamps include CC/tempo with **no** visual change — today's full `repaint()` is wasted. Many timestamps can arrive in one burst. One `invokeLater` per burst; **no** extra 16 ms timer. |
| Threading | All `playAt` / `playingElements` / dirty-union / `stopPlaying` on the **EDT** | Today `playingAt` and `onFinished` run on `PlayerLoop`'s thread — races with `paintComponent`. |
| Staff lines | Keep Bravura `staff5LinesWide` glyphs; **tile only inside clip** (± one tile for overlap) | Cheap once clipped. Optional repeating-tile image later if profiling still shows this hot. |
| Beam / tuplet | If clip intersects a group's X-span, **draw every member** of that group | Flush requires all members this paint. If an element has **both** beam and tuplet, needed-span is the **union** of both groups' first…last. |
| Spanning glyphs | `MusicalEvent.getDrawMaxX(zoom)` default = `position + preferredWidth`; override on `MultiBarRestStartElement` to `end.position + end.preferredWidth` | One special case; avoids `instanceof` in the paint loop and missing the H-bar. |
| Background | Keep the two-pass (bg fill then content). `fillRect` of the staff row is **already clipped** by Swing if we do not reset the clip | No architecture change; just stop painting work outside the clip. Dirty-rect fill + staff-line strip + intersecting elements avoids trails. |
| Bounds | Conservative dirty box: staff row Y/height × element (or group/span) X-span + pad of one staff-space | Elements have no tight AABB today; usable-over-perfect. Neighbors that overlap the pad are redrawn because the paint loop draws **all** elements intersecting the clip. |
| Stop button | `PlayPauseButton.onStop` and `onFinished` both call `editor.stopPlaying()` on the EDT | Pre-existing gap: user Stop never cleared highlights. Needed for dirty-rect stop to have anything to erase. |
| Future auto-scroll | **Not implemented.** Same `flushPlaying` EDT pass is the only hook: apply highlight first, then (later) `scrollRectToVisible` on a dedicated play-cursor rect, then dirty `repaint`. | `scrollRectToVisible` must run on EDT; highlight state must already be updated so the newly exposed viewport paints the current notes. Dirty-rect stays independent of viewport motion — `JScrollPane` already issues its own clipped `repaint`s for the newly visible region. |

# 3. Architecture

## Current (slow)

```
PlayerLoop thread ──onEvent(t)──► ScoreEditor.playingAt(t)
                                      ├ StaffEditor.playingAt  (mutate playing, player thread)
                                      └ invokeLater(repaint entire component)
EDT paintComponent
  fill clip
  for each staff: drawBackground (full width)
  for each staff: drawContent (all elements until staff right edge)
```

## Target

```
PlayerLoop thread ──onEvent(t)──► enqueue t, schedule one EDT flush
EDT flush
  drain pending times
  for each t: StaffEditor.applyPlayingAt(t) → rectangles of notes whose highlight flipped
  expand each rect to beam/tuplet group X-span + pad
  union; if non-empty → ScoreEditor.repaint(union)

EDT paintComponent(g)  // clip = viewport ∩ dirty
  fill clip  (if clip==null, use 0,0,width,height)
  if header Y intersects clip: drawBackground + drawContent with X cull
  for each staff whose Y intersects clip:
    g.create() only now
    drawBackground (fillRect staff row; Swing clips)
    drawContent: skip/break on X; force-draw whole beam/tuplet if group span ∩ clip
```

Data flow of play highlight is unchanged (`AbstractTimedMusicalElement.playing` → `PositionedMusicalElement.draw` color). Only **who** is redrawn and **when** changes.

`ScoreDrawContext` stays per-paint (transient `HashMap`), created once in `paintComponent`, shared across staves (same as today). Do not reuse across paints.

## Clip culling rules (`StaffEditor.drawContent`)

Let `clip` = `g2.getClipBounds()` in component space. Staff origin `(sx, sy)`.

1. If `clip` is null, draw as today (defensive).
2. Skip staff entirely if `sy+height < clip.y` or `sy > clip.y+clip.height` (**before** `g.create()`, in `ScoreEditor`).
3. Walk `elements` in order; for each parent, walk `getElementsToDraw()` (already left-to-right).
4. Child span: `[sx + elt.getPosition(), sx + elt.getDrawMaxX(zoom)]`.
5. If `elt` is `PositionedMusicalElement` with `beamGroup` and/or `tupletGroup`, **group span** = first-note left … last-note `getDrawMaxX` (via `MusicalElementsGroup`). Needed if **union(own span, group spans) ∩ clip**.
6. If needed **and** (`!viewerMode || elt.isVisible()`) → `elt.draw(...)`. Still `g2.setColor(g2Color)` before each draw (draw may switch to `PLAY_HIGHLIGHT`).
7. If the element (and its groups) start **to the right of** `clip.x+clip.width` → `break` the inner walk; if that was the last child of this parent, also break the outer walk (elements are in score order).
8. If not needed and still left of clip → `continue` (do not break: a later beam may sit in view).

`drawStaff` tiling: start `x` at `max(LEFT_MARGIN_FACTOR*zoom, clipLocalX - dx)`, stop at `min(width, clipLocalX + clip.width + dx)`. Keep the existing last-tile flush **only when** the flush `lx` is inside that window (otherwise the last tile is off-clip and must not be drawn). `clipLocalX = clip.x - sx`.

`StaffHeader.drawContent`: same X test on `barPositions` against clip, not `x+width`. Draw a bar number only if the interval `[position, nextPosition]` intersects clip X (today it draws whenever `position` is before `clipmax`). Skip the whole header if its Y-band misses clip.

## Playback dirty-rect

`StaffEditor.applyPlayingAt(long time)` (EDT only):

- For each element (skip `isTimeless()` — `playAt` is a no-op for true timeless types; `MultiBarRestStartElement` is marked timeless but inherits timed `playAt`; skipping preserves current **visual** behavior because its `draw` uses `getColor()`, not `isPlaying()`):
  - `was = playingElements.contains(e)`
  - `now = e.playAt(time)`
  - add/remove from `playingElements`
  - if `was != now` → accumulate dirty
- Do **not** early-break on `startTime` (list is score order, not a pure time index). Empty flipped set → return `null` (caller must **not** `repaint`). MIDI-only timestamps therefore become a no-op.
- For each flipped `MusicalElement`, dirty rectangle:
  - span X0 = `staff.x + elt.getPosition()`
  - span X1 = `staff.x + elt.getDrawMaxX(zoom)`
  - if `PositionedMusicalElement` with beam and/or tuplet, replace with union of those groups' first…last spans
  - `x = floor(spanX0 - pad)`, `y = floor(staff.y)`, `w = ceil(spanX1 + pad) - x`, `h = staff.height`
- Return union `Rectangle` or `null`.

`ScoreEditor` unions staff rects, `repaint(rx, ry, rw, rh)`.

`stopPlaying` (EDT only): union bounds of current `playingElements` (expanded as above), then `element.stopPlaying()`, **then `playingElements.clear()`**, then one dirty `repaint`. If the set is empty, no-op (no repaint). Always dirty-union first; do not special-case "large union → full repaint" (YAGNI).

**Coalescing** (player thread → EDT) in `ScoreEditor`:

```
AtomicBoolean playFlushScheduled
ConcurrentLinkedQueue<Long> pendingPlayTimes

onEvent / playingAt(t):          // may be player thread
  pendingPlayTimes.add(t)
  if (playFlushScheduled.compareAndSet(false, true))
    SwingUtilities.invokeLater(this::flushPlaying)

flushPlaying():                  // EDT
  try {
    drain all pending times in order
    Rectangle union = null
    for each t: union = PlayHighlight.union(union, staff.applyPlayingAt(t)) …
    if (union != null && union.width > 0) repaint(union)
  } finally {
    playFlushScheduled.set(false)
    if (!pendingPlayTimes.isEmpty()) reschedule  // times arrived during flush
  }
```

Coalescing a short note that starts and ends in the same flush: both flips dirty the same rect; final `playing` is false; one paint. No flash.

Do **not** take only the latest timestamp (short notes would never highlight).

`stopPlaying()` from any thread: if already EDT, run; else `invokeLater`. Do not enqueue a play timestamp.

## PlayPauseButton

- `onStop()` (already EDT): after `player.stop()`, call `editor.stopPlaying()`.
- `onFinished` vs `player.stop`: `PlayerLoop` calls `onFinished` then sets `STOPPED`. Today `onFinished` does `stopButton.doClick()` from the **player thread**, which then calls `PlayerImpl.stop` (throws on STOPPED) plus `editor.stopPlaying()`. **Do not try to fix PlayerImpl state machine here.** Minimal change: `onFinished` → `SwingUtilities.invokeLater(() -> { setState(STOPPED); if (editor != null) editor.stopPlaying(); })` and do **not** `doClick`. Leave `player` as-is; loop is already finished. If `player != null`, set it to null without calling `stop()` when already finished.

Keep this block tiny. Do not refactor the player.

## Future auto-scroll (do not implement — freeze the hook)

`ScoreEditor` already implements `Scrollable` and lives in a `JScrollPane` (`MainFrame`). Auto-scroll is `scrollRectToVisible` (or `viewport.setViewPosition`) on the **EDT**, after highlight state is updated.

Constraints this story must satisfy so auto-scroll is additive, not a rewrite:

1. **One EDT flush remains the only player→UI marshalling point.** Auto-scroll reads the same union / play-cursor rect `applyPlayingAt` already produces. Do **not** add a second `invokeLater` from `onEvent`, and do **not** scroll from the player thread.
2. **Order in `flushPlaying`:** drain times → apply highlight (mutate `playing` / `playingElements`) → **then** (future) if the play-cursor rect is outside `getVisibleRect()`, `scrollRectToVisible(cursorRect)` → **then** `repaint(dirtyUnion)`. Highlight must be applied **before** scroll so the newly exposed viewport paints current colors, not stale ones.
3. **`repaint(dirty)` and scroll are independent.** Scrolling a `JScrollPane` already repaints the newly visible band with the **viewport** clip. Dirty-rect only needs to cover notes whose color flipped **inside the old visible region** (or wherever they still sit). Do not expand the dirty union to the whole new viewport — that would undo clip culling. If a note was off-screen, becomes visible by scroll, and also just flipped: Swing's scroll-repaint draws it; our dirty rect is extra and still correct.
4. **Play-cursor rect ≠ dirty union.** Dirty union is "everything whose highlight flipped this flush" (can be several notes + beam groups across staves). Auto-scroll target is typically **one** X (playhead / first currently-playing note / last flipped-on note) × a vertical band (focused staff or whole score). Keep `PlayHighlight` able to return both: dirty union (this story) and a simple span→`Rectangle` helper (already needed for dirty). Auto-scroll later picks *which* rect to follow; it must not require a new geometry API.
5. **`playingElements` stays the live set after flush.** Auto-scroll / "keep sounding notes in view" can iterate that set on the EDT without a second full `playAt` scan.
6. **Coalesce still drains every timestamp in order.** Auto-scroll follows the **last** applied `t` in the flush (current playhead), not the first. Do not collapse the queue to "latest only" for scrolling either (same short-note reason). Scrolling once per flush (not per MIDI event) is the desired rate.
7. **Do not cache a viewport bitmap** in this story. A later overlay cache would have to invalidate on **any** viewport move; dirty-rect + clip does not. That is why clip-honoring is the auto-scroll-safe choice.

Non-goals to leave as TODOs on `flushPlaying`, not as stubs that compile to no-ops beyond a comment:

```
// TODO auto-scroll: after applyPlayingAt, if play cursor outside getVisibleRect(), scrollRectToVisible
```

Place that comment on `ScoreEditor.flushPlaying` so the insertion point is obvious. Do not add a `PlayCursor` type or extra fields.

## Background and trails

`paintComponent` already `fillRect(clip)` with inactive background, then staff `drawBackground` overwrites the staff row with active/inactive color. With a small clip this erases the old glyph, then content redraws intersecting notes + staff-line tiles in that strip. Antialiased edges that bleed one pixel outside the element box are covered by `pad`.

Do not call `g2.setClip` to expand; we **set** the dirty rect via `repaint(x,y,w,h)` so Swing's clip is already the union we computed. Expanding happens when computing that union (beam group), not during paint.

# 4. Affected files

**Change**

| Path | What |
|---|---|
| `src/main/java/net/cadrian/macchiatogui/gui/editor/MusicalEvent.java` | Default `getDrawMaxX(double zoom)` = `getPosition() + getPreferredWidth(zoom)`. |
| `src/main/java/net/cadrian/macchiatogui/gui/editor/element/MultiBarRestStartElement.java` | Override `getDrawMaxX` using `endElement.getPosition() + endElement.getPreferredWidth(zoom)`. |
| `src/main/java/net/cadrian/macchiatogui/gui/editor/ScoreEditor.java` | `paintComponent`: null-safe clip; skip header/staves whose Y misses clip; `g.create()` only for visible staves. Replace `playingAt`/`stopPlaying` full-repaint with EDT queue + dirty `repaint(rect)`. EDT-safe `stopPlaying`. One `flushPlaying` with a TODO comment for auto-scroll **after** apply, **before** dirty `repaint`. Do not call `scrollRectToVisible` yet. |
| `src/main/java/net/cadrian/macchiatogui/gui/editor/StaffEditor.java` | `drawBackground`/`drawContent`/`drawStaff` honor clip; `playingAt` → EDT-only `applyPlayingAt` + return dirty union; `stopPlaying` returns union, **clears** `playingElements`. |
| `src/main/java/net/cadrian/macchiatogui/gui/editor/StaffHeader.java` | Cull bar ticks/numbers to clip X; numbers use `[position, nextPosition]` vs clip. |
| `src/main/java/net/cadrian/macchiatogui/gui/editor/element/MusicalElementsGroup.java` | Package-visible `spanLeft()` / `spanRight(zoom)` using first/last `getPosition` / `getDrawMaxX`. Empty group: do not call (groups always have ≥1 note). |
| `src/main/java/net/cadrian/macchiatogui/gui/main/PlayPauseButton.java` | User Stop → `editor.stopPlaying()`. `onFinished` marshal to EDT without `doClick` (see Architecture). |

**New**

| Path | What |
|---|---|
| `src/main/java/net/cadrian/macchiatogui/gui/editor/PlayHighlight.java` | Pure helper, no Swing paint: clip needed/break tests; staff-line tile range; padded union rect; optional flip loop over a tiny `Timed` view. Package-visible is enough. |
| `src/test/java/net/cadrian/macchiatogui/gui/editor/TestPlayHighlight.java` | Flip detection + rect union + beam expansion + stop-playing. |
| `src/test/java/net/cadrian/macchiatogui/gui/editor/TestStaffClipCulling.java` | Needed/break + staff-line tile range + multi-bar `getDrawMaxX` math (primitives, not the real element). |

**Unchanged**

- Layout (`ScoreLayout`, solvers, `TimeSlice`) — not on the paint hot path after `computePreferredSize`.
- `ChordLayout`, glyph drawing internals, `ThemeColor.PLAY_HIGHLIGHT`.
- `PositionedMusicalElement.getBeamGroup` / `getTupletGroup` already public — no new accessors required.
- `PlayerLoop` / `PlayerImpl` — still call `listener.onEvent(t)` / `onFinished()` on the player thread; `ScoreEditor` / `PlayPauseButton` are the marshalling boundary.
- `ScoreDrawContext`.

# 5. Rules & constraints

- Java 21, existing style, imports not FQCN, KISS/YAGNI.
- `ScoreEditor` stays `setOpaque(true)`; still fills the clip itself.
- Do not `g.setClip(null)` or replace the Swing clip with a larger one.
- Do not allocate a `BufferedImage` in this story.
- Iteration order of `StaffEditor.elements` stays insertion/score order (required for beam flush and for `break` when past clip).
- `ScoreDrawContext` remains per `paintComponent`; never persist beam positions across paints.
- `playAt` / `stopPlaying` / `playingElements` only on the EDT after this change.
- Dirty pad: `EditorUtils.getPixelsPerStaffSpace(musicFont, zoom)` (one staff space). Integer-round dirty rects **outward**.
- Layered staves: Y-cull still per staff; two layered staves sharing a band both paint if the clip hits that band (same as today). `drawBackground(..., fill)` stays as today (`fill==false` for non-first layered staff).
- Focus change / `computePreferredSize` keep **full** `repaint()` (staff background color / layout).
- API contracts to preserve: `MusicalElement.draw(...)`, `playAt`/`stopPlaying` signatures, `ScorePlayer.Listener.onEvent(long)`. Adding a **default** method on `MusicalEvent` is allowed.
- Logging: no per-note debug on the play path. `LOGGER.debug` only on flush if needed, off by default.
- Do not fix `PlayerImpl` state machine. Do not call `scrollRectToVisible` / change `Scrollable` in this story.
- Freeze for later auto-scroll: highlight apply and dirty `repaint` stay in **one** `flushPlaying`; `PlayHighlight` span→`Rectangle` stays package-visible (auto-scroll reuses it); `playingElements` remains valid after flush; timestamps are drained in order and scroll (later) follows the last `t`. `JScrollPane` owns newly-exposed-region paints — do not expand dirty union to the new viewport.

# 6. BDD acceptance

## Happy path — playback dirty-rect, not full repaint

**GIVEN** a staff with timed notes A then B (unbeamed), A not playing  
**WHEN** `applyPlayingAt(A.startTime)` runs  
**THEN** only A is in the flipped set; returned rectangle intersects A's X-span and staff Y, and does **not** cover B if A and B are more than pad apart  

Test: `TestPlayHighlight.noteOnDirtiesOnlyThatNote`

## Happy path — note off

**GIVEN** A is playing  
**WHEN** `applyPlayingAt(A.startTime + A.duration)`  
**THEN** A is flipped off; dirty rect is A's span again  

Test: `TestPlayHighlight.noteOffDirtiesThatNote`

## Happy path — MIDI event with no sounding notes

**GIVEN** no element with `startTime <= t < start+dur` and none currently playing  
**WHEN** `applyPlayingAt(t)`  
**THEN** flipped set empty; helper returns `null` (caller must **not** `repaint`)  

Test: `TestPlayHighlight.tempoOrCcDoesNotDirty`

## Beam group — dirty expansion

**GIVEN** three beamed 8ths, middle note flips playing  
**WHEN** dirty rect is computed  
**THEN** X-span covers first note left through last note right (+ pad), not only the middle note  

Test: `TestPlayHighlight.beamGroupExpandsDirtyX`

## Clip culling — off-screen element skipped

**GIVEN** clip `[100,0,50,100]` and an unbeamed element at x=10 width=20  
**WHEN** `PlayHighlight.elementNeeded(span, groupSpanOrNull, clip)`  
**THEN** false  

Test: `TestStaffClipCulling.skipsElementLeftOfClip`

## Clip culling — beam member left of clip still needed

**GIVEN** beam notes at x=10 and x=120, clip `[100,…]` intersecting the second  
**WHEN** needed-check for the first note with group span  
**THEN** true (must draw so `ScoreDrawContext` can flush the beam)  

Test: `TestStaffClipCulling.beamMemberLeftOfClipStillNeeded`

## Clip culling — break past clip

**GIVEN** element whose group/own span starts to the right of clip  
**THEN** needed=false and it is a valid `break` candidate  

Test: `TestStaffClipCulling.elementRightOfClipCanBreak`

## Clip culling — spanning multi-bar rest

**GIVEN** start at x=10, `getDrawMaxX` = 500, clip at `[200,0,50,100]`
**WHEN** needed-check with that span
**THEN** true

Test: `TestStaffClipCulling.spanningRestNeededWhenClipInMiddle`

## Staff-line tiles

**GIVEN** clip local X range and tile width `dx`  
**THEN** first tile index ≤ clipLeft, last tile index ≥ clipRight, and no tile starts more than `dx` left of clipLeft  

Test: `TestStaffClipCulling.staffLineTileRange`

## Failure — stop playing

**GIVEN** several playing notes  
**WHEN** `stopPlaying`  
**THEN** all those notes are flipped off; set is empty; one union dirty rect; after that `isPlaying()` is false  

Test: `TestPlayHighlight.stopPlayingDirtiesAllActive`

## Integration (manual / optional EDT)

**GIVEN** `sol-score.nwctxt` playing  
**THEN** highlight still tracks sounding notes; user Stop clears highlights; no trails; scrolling does not leave stale play color outside the viewport; multi-bar rest H-bar still visible when scrolled to its middle

# 7. Test strategy

- **No** `Graphics2D` / font / Bravura in unit tests. Extract geometry + set-diff into `PlayHighlight` (package `gui.editor`).
- Do **not** construct `PositionedMusicalElement` (needs `ApplicationContext` / font). Use package-visible static methods on primitives: `boolean needed(double x0, double x1, Rectangle clip)`, `Rectangle unionSpan(...)`, flip detection via a stub `Timed { long start; long dur; boolean playing; }`.
- Prefer **one** new test class for play-highlight set/rect logic and **one** for clip/tile arithmetic — do not hang tests on `TestBeamStraighter`.
- Do not start MIDI or Swing EDT in tests. No timeouts needed (pure functions).
- Existing tests (`TestBeamStraighter`, `TestChordLayout`, …) must stay green; this story does not change layout math.
