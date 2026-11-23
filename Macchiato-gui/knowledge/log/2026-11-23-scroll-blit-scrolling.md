---
type: Log
title: "2026-11-23 — Score scroll-bar responsiveness: robust blit scrolling"
description: "The horizontal scroll-bar thumb lagged behind the mouse when dragged far (user report). "
---


The horizontal scroll-bar thumb lagged behind the mouse when dragged far (user
report). Two changes, in order:

1. Moved the sticky clef/key reminder overlay out of the blitted buffer, so the
   viewport can blit without smearing it. `ScoreEditor.paintComponent` no longer
   paints the reminder; the logic is extracted into
   `ScoreEditor.paintReminderOverlay(Graphics2D)`, and a new
   `ScoreReminderViewport extends JViewport` paints it after `super.paint()`.

2. Switched the viewport from `SIMPLE_SCROLL_MODE` (the original setting, which
   redraws the entire viewport every scroll tick) to
   `BACKINGSTORE_SCROLL_MODE`. `BLIT_SCROLL_MODE` was tried first but its
   window-`copyArea` fast path is gated by `JViewport.isBlitting()` and
   `canUseWindowBlitter()` (requires the view opaque, no fractional HiDPI scale,
   no dirty scroll-pane region, not obscured). On Linux/XRender these conditions
   often fail, so BLIT silently fell back to full repaint. `BACKINGSTORE` keeps
   its own offscreen image and does the `copyArea` blit in `paint()` with no such
   gating, repainting only the newly exposed sliver; it is the robust option for
   this environment.

The cursor and all other score elements are content-anchored and blit correctly,
so they remain in `paintComponent`. `mvn -pl Macchiato-gui clean test`: 239
tests passed. Interactive validation (thumb-drag smoothness) remains to be
confirmed by the user.
