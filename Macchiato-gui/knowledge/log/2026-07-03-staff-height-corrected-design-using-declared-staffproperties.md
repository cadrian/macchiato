---
type: Log
title: "2026-07-03 — Staff height: corrected design using declared StaffProperties"
description: "User pointed out a much better approach than my original min/max-note- position proposal: nwctxt files already declare staff vertical extent via StaffProperties, e.g. "
---


User pointed out a much better approach than my original min/max-note-
position proposal: nwctxt files already declare staff vertical extent via
`StaffProperties`, e.g. `|StaffProperties|...|BoundaryTop:18|BoundaryBottom:10|...`.

Checked the model: `Staff.getProperties().getBoundaryTop()`/
`getBoundaryBottom()` are already fully parsed by `NwcModelBuilder`
(`parseStaffPropertiesElement`) — this data exists, it's just never consumed
by the GUI layer. My original plan (compute height from note min/max
position) is scrapped in favor of using this directly.

# Revised design — awaiting confirmation

1. `StaffEditor` (GUI layer) currently only copies the staff's `name` from
   the model (`staffEditor.setName(staff.getName())`) — add `boundaryTop`/
   `boundaryBottom` fields + getters/setters.
2. `NoteEditorBuider.fillEditor()`: also copy
   `staff.getProperties().getBoundaryTop()`/`getBoundaryBottom()` onto the
   `StaffEditor` when building it.
3. `ScoreLayout.setSizes()`: replace the fixed `2 * zoom` with a height
   derived from `boundaryTop + boundaryBottom`, converted to pixels via the
   existing `EditorUtils.getPosition()`.

# Open uncertainty
- Units/reference point for `BoundaryTop`/`BoundaryBottom` assumed to match
  the same half-line-space position units as note `Pos` values (so directly
  usable via `EditorUtils.getPosition()`), each measured from the middle
  line — not yet confirmed against NWC's actual behavior; may need visual
  tuning.
- Fallback needed when both are `0` (file omits `StaffProperties` or these
  fields, e.g. some of our own test fixtures) — falling back to the old
  `2 * zoom` minimum so minimal files don't regress to a collapsed staff.

# Implemented (user confirmed)

**`StaffEditor.java`**: added `boundaryTop`/`boundaryBottom` fields +
getters/setters, and a `getMusicFont()` getter (needed for the pixel
conversion in `ScoreLayout`; the field already existed privately).

**`NoteEditorBuider.fillEditor()`**: now also copies
`staff.getProperties().getBoundaryTop()`/`getBoundaryBottom()` onto the
`StaffEditor` when building it, alongside the existing `setName()` copy.

**`ScoreLayout.java`**: replaced the fixed `sh = 2 * zoom` with a new
`computeStaffHeight(StaffEditor)` helper: converts
`boundaryTop + boundaryBottom` to pixels via the existing
`EditorUtils.getPosition()`, falling back to the old `2 * zoom` minimum only
when a staff declares no boundaries at all (both `0` — e.g. our own minimal
hand-written test fixtures that never set `StaffProperties`).

Patches: `staff-boundary-properties.patch` (`StaffEditor.java`),
`copy-staff-boundaries.patch` (`NoteEditorBuider.java`),
`staff-height-from-boundaries.patch` (`ScoreLayout.java`).

**Still open/unconfirmed:** exact unit/reference-point assumption for
`BoundaryTop`/`BoundaryBottom` (treated as same half-line-space position
units as note `Pos`, usable directly via `EditorUtils.getPosition()`) — not
yet visually verified against NWC.

# Root cause of "no visible change" clarified, then TODO fixed

User confirmed: `beam-test-bars1-4.nwctxt` never had `StaffProperties` at
all, so the fallback path was (correctly) taken — not a bug. Works fine
against the real NWC file, which does declare boundaries.

Provided an improved fixture,
`beam-test-bars1-4-with-boundaries.nwctxt`, with a realistic
`StaffProperties` line (`BoundaryTop:18|BoundaryBottom:10`) and bar 1's
malformed `Beam=Middle` corrected to `Beam=End`, so minimal hand-written
test files can exercise the boundary-based path too, not just the real NWC
file.

**Fixed the pre-existing TODO** found while investigating (`StaffEditor.
drawContent()` used a fixed `height * 3/4` ratio for the staff-line anchor,
never actually consulting `BoundaryTop`/`BoundaryBottom` despite the
comment above it saying "Later, we will have to adjust that to take into
account the staff properties"):
- `StaffEditor.drawContent()`: anchor (`ey`, the pixel Y of the bottom staff
  line) is now `y + EditorUtils.getPosition(boundaryTop + 8, musicFont, zoom)`
  — top of the box, down past the declared top margin, then down the full
  8-half-unit staff span — falling back to the old fixed ratio only when a
  staff declares no boundaries at all.
- `ScoreLayout.computeStaffHeight()`: found and fixed a related bug in the
  formula from the previous round — it summed `boundaryTop + boundaryBottom`
  without the staff's own 8-half-unit span, undersizing the total height by
  that amount. Now `boundaryTop + 8 + boundaryBottom`.

Both assumptions (margins measured from the staff lines, not the center;
`8` being the right span for a 5-line staff) are my best reading of the
property name and the existing `+4`-offset convention used elsewhere
(`drawStem`), not yet confirmed pixel-precise against NWC — worth a visual
check.

Patches: `staff-anchor-fix.patch` (`StaffEditor.java`),
`staff-height-plus8-fix.patch` (`ScoreLayout.java`).

# Correction — boundaries are likely measured from center, not the staff lines

User reports the staff space now looks too big compared to NWC with the
`+8` version. Reconsidered the model: NWC primarily uses `BoundaryTop`/
`BoundaryBottom` to space *stacked* staves, which suggests they're measured
from the staff's **center reference** (position 0, the middle line) rather
than from the outer staff lines — so the earlier `+8` (full staff span) was
likely wrong; reverted:

- `ScoreLayout.computeStaffHeight()`: back to `boundaryTop + boundaryBottom`
  (no `+8`) — this was the original formula from two rounds ago.
- `StaffEditor.drawContent()`: anchor changed from
  `y + EditorUtils.getPosition(boundaryTop + 8, ...)` to
  `y + EditorUtils.getPosition(boundaryTop + 4, ...)` — the bottom line
  sits 4 half-line-units below the center reference, not 8 below the top of
  a margin-only box.

Patches: `staff-boundary-center-reference-fix.patch` (`ScoreLayout.java`),
`staff-anchor-center-reference-fix.patch` (`StaffEditor.java`). Still
unconfirmed against NWC — awaiting user's next visual comparison.

# Implemented (user confirmed)

Found and fixed another pre-existing marked hack (`StaffEditor.drawStaff()`
had a `TODO to change when we deal with correct notes positionning.`
comment right above the buggy line): the staff-line tiling used the staff's
full reported `width` as the right edge, with a hardcoded fudge factor
(`- 2 - zoom / 10`) to land the last line-tile near it. But `width` is
`barPosition + barWidth` (from `ScoreLayout.setSizes()`), i.e. it includes
the closing bar's own glyph width *past* where the lines should actually
end — the fudge factor didn't precisely compensate, leaving a visible gap
before the last bar.

**Fix:** `drawStaff()` now targets the actual last element's real position
(`elements.get(elements.size() - 1).getPosition()`, typically the closing
bar) as the line-tiling right edge, instead of reverse-approximating it from
`width` via magic numbers. Falls back to `width` if the staff has no
elements at all (defensive; shouldn't happen).

Patch: `staff-line-end-fix.patch` (`StaffEditor.java` only).

# Correction — target should be the right edge (width), not the left edge (position)

User reports: for the end-of-staff double/final bar (`SECTION_CLOSE`, a
visibly wide thin+thick glyph), the five staff lines now stop too early —
at the glyph's left edge (where the thin stroke begins) instead of running
through to its right edge (past the thick stroke). Expects the same issue
for a plain single bar too, just less visible since that glyph is thin.

Re-diagnosed: the real bug in the *previous* round was only the imprecise
hardcoded fudge factor (`- 2 - zoom / 10`), not the target itself. The
target should stay the *right* edge of the last element
(`position + preferredWidth`) — which is exactly what the staff's own
`width` field already equals (`ScoreLayout.setSizes()`'s
`pw = lastElement.getPosition() + lastElement.getPreferredWidth(zoom)`).
Switching to the left edge (`position` alone) in the last round was an
overcorrection.

# Corrected fix — awaiting confirmation

Revert `drawStaff()`'s target back to `width` (right edge, correct for both
single and double bars), but keep the actual improvement: remove the
hardcoded fudge factor, aligning the final line-tile so its right edge lands
exactly at `width` with no magic-number adjustment.

# Implemented (corrected version)

Reverted `drawStaff()`'s line-tiling target back to `width` (the last
element's right edge — correct for both single and double/final bars),
while keeping the actual fix: the last tile is now placed at exactly
`width - dx` with no fudge factor, landing flush with no gap.

Patch: `staff-line-end-fix-v2.patch` (`StaffEditor.java` only, supersedes
the previous `staff-line-end-fix.patch`).

# Implemented — one-pixel overshoot fix

User reported the line now overshoots by one pixel. Cause: `dx` is defined
as `trueGlyphWidth - 1` (a 1px tiling-overlap adjustment), so the final
tile's right edge (`lx + trueGlyphWidth`) landed at `width + 1` when
`lx = width - dx`. Fixed: `lx = width - dx - 1`.

Patch: `staff-line-end-pixel-fix.patch` (`StaffEditor.java` only, applies on
top of `staff-line-end-fix-v2.patch`).

---
