---
type: Log
title: "2026-08-31 — Drawing performance: dirty-rect + clip (no full-score bitmap)"
description: "Playback (ScorePlayer.Listener.onEvent → ScoreEditor.playingAt) mutated highlight state on the player thread and did SwingUtilities.invokeLater(this::repaint) on every MIDI timestamp. "
---


# Problem
Playback (`ScorePlayer.Listener.onEvent` → `ScoreEditor.playingAt`) mutated highlight state on the **player thread** and did `SwingUtilities.invokeLater(this::repaint)` on **every MIDI timestamp**. `paintComponent` redrew **every** staff background, **all** Bravura `staff5LinesWide` tiles across the full staff width, and **every** element on every staff — ignoring the `Graphics` clip except for the initial `fillRect`. Scrolling painted off-screen content. Playback recolored only a few notes per tick but repainted everything.

# Design decisions
| Decision | Choice | Why |
|---|---|---|
| Cache strategy | **None.** Dirty-rect + clip. | Playback recolors notes in place; a static bitmap requires punching and re-compositing beams. Swing already double-buffers. |
| Playback updates | Coalesce on EDT; `repaint(unionRect)` only if any highlight actually flipped | MIDI timestamps include CC/tempo with **no** visual change — today's full `repaint()` is wasted. One `invokeLater` per burst; no extra 16 ms timer. |
| Threading | All `playAt` / `playingElements` / dirty-union / `stopPlaying` on the **EDT** | Today `playingAt` and `onFinished` run on `PlayerLoop`'s thread — races with `paintComponent`. |
| Staff lines | Keep Bravura `staff5LinesWide` glyphs; **tile only inside clip** (± one tile for overlap) | Cheap once clipped. |
| Beam / tuplet | If clip intersects a group's X-span, **draw every member** of that group | Flush requires all members this paint. |
| Spanning glyphs | `MusicalEvent.getDrawMaxX(zoom)` default = `position + preferredWidth`; override on `MultiBarRestStartElement` to `end.position + end.preferredWidth` | One special case; avoids `instanceof` in the paint loop and missing the H-bar. |
| Stop button | `PlayPauseButton.onStop` and `onFinished` both call `editor.stopPlaying()` on the EDT | Pre-existing gap: user Stop never cleared highlights. |

# Architecture
**Player thread → EDT marshalling:** `ConcurrentLinkedQueue<Long> pendingPlayTimes` + `AtomicBoolean playFlushScheduled`. `onEvent` enqueues time, CAS-schedules one `invokeLater` for `flushPlaying()`. `flushPlaying()` drains all times, applies highlights, unions dirty rects, `repaint(union)`. Re-schedules if more times arrived during flush.

**Clip culling** (`StaffEditor.drawContent`): walk elements in order; skip if span right of clip; break if past clip; force-draw whole beam/tuplet group if group span intersects clip. `drawStaff` tiles only within clip X-range.

**PlayHighlight.java** (new): pure geometry helper — `elementNeeded`, `staffLineTileRange`, `unionSpan`, `paddedRect`. No Swing/font deps.

# Files changed
- `MusicalEvent.java` — default `getDrawMaxX(zoom)` = `getPosition() + getPreferredWidth(zoom)`
- `MultiBarRestStartElement.java` — override `getDrawMaxX` using `endElement.getPosition() + endElement.getPreferredWidth(zoom)`
- `PlayHighlight.java` (new) — geometry helper for clip culling and dirty-rect computation
- `StaffEditor.java` — `applyPlayingAt` (EDT-only, returns dirty union); `stopPlaying` clears `playingElements`; `drawContent`/`drawStaff` honor clip
- `ScoreEditor.java` — `paintComponent` Y-cull; `flushPlaying` EDT marshal; `stopPlaying` EDT-safe; `PlayPauseButton.onStop`/`onFinished` wired to `editor.stopPlaying()`
- `StaffHeader.java` — bar ticks/numbers culled to clip X
- `PlayPauseButton.java` — `onStop` calls `editor.stopPlaying()`; `onFinished` marshals to EDT without `doClick`
- `TestPlayHighlight.java` (new) — flip detection, rect union, beam expansion, stop-playing
- `TestStaffClipCulling.java` (new) — needed/break, staff-line tile range, multi-bar `getDrawMaxX` math

# Unchanged
Layout (`ScoreLayout`, solvers, `TimeSlice`), `ChordLayout`, `MusicalElementsGroup` (no new methods — `PlayHighlight` uses existing public API), `PlayerLoop`/`PlayerImpl`.

# Verification
All 60 tests pass (2 new test classes + 58 existing). Manual: `sol-score.nwctxt` playback highlights only sounding notes; user Stop clears highlights; scrolling does not leave stale play color outside viewport; multi-bar rest H-bar visible when scrolled to its middle.
