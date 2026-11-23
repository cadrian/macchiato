---
type: Log
title: "2026-08-31 — Sticky clef/key reminder overlay"
description: "The reminder strip was drawn during each staff-content pass and used its width to cull content on the left. "
---


### Problem
The reminder strip was drawn during each staff-content pass and used its width to cull content on the left. This removed legitimate bars, beams, ledger lines, and spanning/grouped elements. It also allowed later staff/layer passes to overpaint a reminder, and used viewport position rather than the source glyph's rendered right edge, duplicating partially visible or mid-system clef/key changes.

### Fix
- `StaffEditor.drawContent()` no longer reserves, clips, or culls a reminder strip; score content paints normally underneath the overlay.
- `PlayHighlight.glyphOffscreenLeft()` treats a source glyph as off-screen only when `glyphX + glyphWidth <= viewX`. Clef and key signatures are evaluated independently, so a still-visible glyph is not duplicated.
- `StaffEditor.drawReminderOverlay()` paints only the independently off-screen glyphs with `AlphaComposite.SrcOver` at 55% opacity and the normal staff color.
- `ScoreEditor.paintComponent()` draws reminders in a final pass after all staff content, once per layered staff band, preserving topmost overlay order.
- `MainFrame.createEditor()` uses `JViewport.SIMPLE_SCROLL_MODE`, preventing BLIT scrolling from copying viewport-fixed overlay pixels into score content.

### Verification
`TestPlayHighlight` passes (52 tests); `TestStaffReminder` passes (19 tests); full project tests pass (78 tests). Project build passes with only two pre-existing unused-local warnings in `MusicFont.java`.

### User validation
On 2026-08-31, the user confirmed the overlay works in the GUI. No follow-up changes are required.


# Macchiato-gui — Design Notes
