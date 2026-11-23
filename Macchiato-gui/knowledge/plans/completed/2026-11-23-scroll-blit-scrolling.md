---
type: Plan
title: "Score scroll-bar responsiveness — restore blit scrolling"
description: "Status: IMPLEMENTED (2026-11-23, user-confirmed). "
---


**Status: IMPLEMENTED** (2026-11-23, user-confirmed). Implemented via the custom
`JViewport` fallback (see "Alternatives rejected"), not `JLayer`: the `JLayer`
would have broken the two `panel.getComponent(0)` → `JScrollPane` casts in
`MainFrame`. Final scroll mode is `BACKINGSTORE_SCROLL_MODE`, not `BLIT`: BLIT's
window-`copyArea` fast path is gated by `isBlitting()`/`canUseWindowBlitter()`
and silently falls back to full repaint on Linux/XRender. See
`knowledge/log/2026-11-23-scroll-blit-scrolling.md`.

---

# 1. Problem

Dragging the horizontal scroll-bar thumb across the score feels heavy ("a
100-pound steel bar"): the thumb lags the pointer and large jumps stutter.

# 2. Root cause (evidence)

`MainFrame.createEditor` forces the viewport into the slowest scroll mode:

```java
noteEditorScroll.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
```

- `JViewport.SIMPLE_SCROLL_MODE` = "redrawing the **entire** contents of the
  scrollpane each time it is scrolled" (JDK javadoc, verified in
  `java.desktop/javax/swing/JViewport.java`). Every thumb-drag tick repaints the
  whole visible viewport: all staff glyphs, noteheads, groupings, barlines.
  A single full paint is ~2 ms headless (`2026-10-31-scrolling-paint-performance.md`),
  but a drag fires many ticks per second, so the EDT saturates and the thumb lags.
- `JViewport.BLIT_SCROLL_MODE` (the default) uses `copyArea` to shift the backing
  store and repaints only the newly exposed sliver. That is the fix.
- Blit was deliberately disabled in commit `a1aa53e4` ("Clef and Key signature
  reminders"), and the rationale is documented in
  `plans/completed/2026-08-31-sticky-clef-key-overlay-visibility-fix.md`
  ("Scroll artefacts"): the sticky clef/key reminder overlay is **viewport-fixed**,
  so `copyArea` copies it into the score. Their chosen alternative was
  `SIMPLE_SCROLL_MODE`, accepted as "slightly more paint on scroll; acceptable
  for a score." The user now reports it is not acceptable.

The reminder overlay is the **only** viewport-fixed element painted inside
`ScoreEditor.paintComponent` (the cursor is content-anchored and blits correctly;
groupings/barlines are content-anchored). Removing it from the blitted buffer is
therefore sufficient to enable blit scrolling cleanly.

# 3. Design

## Decision: move the reminder overlay out of the blitted view, then enable blit.

| Decision | Choice | Why |
|---|---|---|
| Scroll mode | `JViewport.BLIT_SCROLL_MODE` (remove the `SIMPLE_SCROLL_MODE` line) | Repaint only the exposed sliver on scroll; the whole point of the fix. |
| Reminder owner | A `JLayer<JScrollPane>` wrapping the scroll pane, whose `LayerUI` paints the reminder on top | The layer paints **after** the viewport's backing-store flush, so it is never inside the `copyArea`'d image and never ghosts. Non-invasive vs. `JScrollPane` internals. |
| Reminder code | Extract the current `ScoreEditor.paintComponent` second pass into `ScoreEditor.paintReminderOverlay(Graphics2D)` (keep `StaffEditor.drawReminderOverlay` / `currentClefKeyAt` / `reminderWidthAt` unchanged) | Reuse the exact existing drawing/show-condition logic; no behaviour change to the reminder itself. |
| Cursor | Unchanged, stays in `paintComponent` | Content-anchored; `copyArea` of resolved pixels is correct. |
| Coordinate mapping in the layer | In `LayerUI.paint`, `g2.translate(vp.getX(), vp.getY())` then `g2.translate(-viewX, -viewY)` before calling `paintReminderOverlay` | Converts layer coords → viewport origin → view component origin, so the existing component-space drawing code works as-is. `getVisibleRect()` still yields the right `viewX`. |
| Repaint propagation | Rely on the viewport's scroll repaint bubbling up through the scroll pane to the `JLayer` | Standard Swing; the layer repaints on every scroll tick and redraws the reminder at the correct fixed position. |

## Data flow (after)

```
user drags thumb
  JViewport.setViewPosition
    BLIT: copyArea shifts backing store (score content only, no reminder)
          repaint exposed sliver via super.paint(bsg)
          drawImage(backingStoreImage) -> g
    repaint propagates up to JLayer<JScrollPane>
  JLayer.paint:
    super.paint (paints scroll pane = viewport flush)
    LayerUI.paint: translate -> ScoreEditor.paintReminderOverlay (fresh, correct)
```

## Alternatives rejected

- **Keep `SIMPLE_SCROLL_MODE`, skip non-essential drawing during drag**
  (`valueIsAdjusting`): smaller win — notehead/glyph drawing is the bulk of the
  cost and still paid every tick.
- **`BLIT` + `AdjustmentListener` repainting the reminder band (and its ghost) on
  every horizontal tick**: works but fragile (must also clear the leftward-scroll
  ghost region; band width depends on scroll delta); the separate layer avoids the
  ghost entirely.
- **Custom `JViewport` subclass painting the overlay after `super.paint`**:
  equivalent to `JLayer`, slightly more coupled to `JViewport` internals; kept as
  a fallback if `JLayer` proves awkward with the header/corner layout.
- **Full-score cached bitmap**: rejected previously
  (`2026-08-31-drawing-performance-dirty-rect-clip-no-full-score-bitmap.md`) for
  playback re-colouring; a large score bitmap is also memory-heavy. Out of scope.

# 4. Affected files

| Path | What |
|---|---|
| `gui/main/MainFrame.java` | Remove `setScrollMode(SIMPLE_SCROLL_MODE)` (or set `BLIT_SCROLL_MODE`); wrap `noteEditorScroll` in `JLayer` with the reminder `LayerUI`. |
| `gui/editor/ScoreEditor.java` | Remove the reminder second pass from `paintComponent`; add `paintReminderOverlay(Graphics2D)`. |
| `gui/editor/ScoreReminderLayerUI.java` (new) | `LayerUI<JScrollPane>` that translates and calls `paintReminderOverlay`; holds the `ScoreEditor` reference. |
| `gui/editor/StaffEditor.java` | Unchanged (reuse `drawReminderOverlay`, `currentClefKeyAt`, `reminderWidthAt`). |

# 5. Rules & constraints

- Java 21, imports + simple class names, KISS/YAGNI.
- Reminder show-condition, inset, alpha, and jump-width contract are **unchanged**;
  only the paint owner moves.
- No layout / solver / model / `PlayHighlight` changes.
- `paintReminderOverlay` must not expand or null the incoming clip.

# 6. Verification

1. `mvn -pl Macchiato-gui clean test` — all existing tests green (incl.
   `TestStaffReminder`, `TestPlayHighlight`, `TestConnectedBarClipping`).
2. Add/adjust a test if feasible for the extracted `paintReminderOverlay` and the
   layer translation (pure geometry where possible).
3. Manual (interactive validation is required per prior perf logs):
   - Load a large score; drag the horizontal thumb far and fast → smooth, no lag.
   - Sticky clef/key reminder stays correct, no ghost/smear, in both directions.
   - Cursor, groupings, connected barlines, selection, play highlight unaffected.
4. Optional: JFR re-profile of a scroll burst to confirm EDT paint time drops
   from full-viewport to sliver-only.

---

# Confirmation needed

- Approve the `JLayer` overlay approach + `BLIT_SCROLL_MODE` (recommended), or
  prefer the custom-`JViewport` fallback.
