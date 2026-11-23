---
type: Log
title: "2026-07-05 — Ending bar: real fix, replacing the earlier band-aid"
description: "User pointed out NoteEditorBuider's if (!bar) guard (added early in this session to fix the original layout hang) has a real cost: it silently drops the ending bar's declared style (e.g. "
---


User pointed out `NoteEditorBuider`'s `if (!bar)` guard (added early in this
session to fix the original layout hang) has a real cost: it silently drops
the ending bar's declared style (e.g. `EndingBar:Section Close`) whenever a
staff already ends on an explicit bar — but NWC's actual behavior is to
*always* add the ending bar, with no special-casing based on what precedes
it, just visible spacing between them (useful later for editing too).

Traced this back to the *actual* root cause of the original hang, which the
`if (!bar)` guard had only worked around rather than fixed:
`MusicalEventsConstraintsSolver` groups same-type events (e.g. all `Bar`s in
a time slice) into a `SamePosition` constraint, intended for **cross-staff**
alignment (e.g. a grand staff's bar lines must line up vertically). It never
checked whether the paired events were even on different staves — so two
bars on the *same* staff at the same time slice (a regular bar immediately
followed by the ending bar) got both `SamePosition` (wrongly — they're
sequential, not meant to align) *and* `MinDistance` (correctly — they need
space), a direct contradiction that never converges. That contradiction,
not the mere existence of two bars, was the real cause of the original hang.

# Implemented (user confirmed)

1. **`NoteEditorBuider.fillEditor()`**: reverted the `if (!bar)` guard —
   always calls `staff.getClosingBar().accept(this)`, matching NWC.
2. **`MusicalEventsConstraintsSolver`**: the `SamePosition`-constraint loop
   now skips pairs where `event1.getStaff() == event2.getStaff()` — same-staff
   same-type events only get `MinDistance` (proper spacing, no contradiction).
   Cross-staff alignment (grand staff bar/clef/key-sig/time-sig alignment,
   the actual purpose of this constraint) is untouched.

This is a more principled fix than the original band-aid, and should
generalize: any future case of multiple same-type elements at one time slice
on one staff (relevant once editing support lands) will space out correctly
instead of risking the same hang.

Patches: `always-add-closing-bar.patch` (`NoteEditorBuider.java`),
`same-position-cross-staff-only.patch` (`MusicalEventsConstraintsSolver.java`).

# Implemented (user confirmed, explicitly not aiming for pixel-exact NWC parity)

New class `MusicalEventsConstraintBarMinDistance`: same shape as the generic
`MusicalEventsConstraintMinDistance`, but with a fixed, more generous gap
(`leftBar.getPreferredWidth(zoom) + zoom`, vs. the generic rule's
`+ zoom / 10` for two "timeless" elements like bars) — one zoom unit
(roughly one staff space) is a reasonable, easily-tunable starting point,
not a value derived from pixel-matching NWC.

`MusicalEventsConstraintsSolver`'s `eventsPerStaff` constraint-building loop
now checks `event1 instanceof BarElement && event2 instanceof BarElement`
and picks this new constraint for that pair, falling back to the existing
generic `MusicalEventsConstraintMinDistance` for every other element-type
combination — unaffected.

Patches: `MusicalEventsConstraintBarMinDistance.java` (new file),
`bar-specific-min-distance.patch` (`MusicalEventsConstraintsSolver.java`).

# Implemented (user confirmed both, outline also stretches to full width)

**Right side — staff background fills the viewport:**
- `ScoreEditor` now implements `Scrollable`. `getScrollableTracksViewportWidth()`
  returns `true` only when the viewport is wider than the content
  (`parent.getWidth() > getPreferredSize().width`) — standard Swing idiom:
  stretch to fill when there's extra room, scroll normally once content is
  wider than the window. `getScrollableTracksViewportHeight()` stays `false`
  (vertical scrolling untouched). Unit/block increments added for
  completeness (`(int) zoom`, and visible-rect width/height respectively).
- `StaffEditor.drawBackground()`: both the fill and the outline now use
  `Math.max(width, scoreEditor.getWidth() - x)` instead of just `width`, so
  the focused-staff row extends to the full component width once `Scrollable`
  lets that width exceed the content.

**Left side — reserved margin + system-start line:**
- New constant `StaffEditor.LEFT_MARGIN_FACTOR = 0.5` (in zoom units) — a
  starting guess, not tuned for pixel-exact NWC parity, easy to adjust.
- `ScoreLayout.setMinSlicePositions()`: element positions now start at
  `startx + LEFT_MARGIN_FACTOR * zoom` instead of `startx`, reserving the
  margin before the first element (typically the clef).
- `StaffEditor.drawStaff()`: line-tiling also starts at
  `LEFT_MARGIN_FACTOR * zoom` instead of `0`, so the 5 lines don't extend
  into the reserved margin.
- `StaffEditor.drawContent()`: new thin vertical "system start" line drawn
  at the staff's own left edge (`x`, before the margin), spanning the full
  staff height (`ey - EditorUtils.getPosition(8, ...)` to `ey`) — matches
  NWC's convention of showing this even for a single staff, not just a
  grand-staff brace.

Patches: `staff-margin-and-fullwidth.patch` (`StaffEditor.java`),
`score-editor-scrollable.patch` (`ScoreEditor.java`),
`score-layout-left-margin.patch` (`ScoreLayout.java`).

---
