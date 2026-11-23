---
type: Log
title: "2026-07-06 — Real-world multi-staff file hits the flagged soft-constraint bug"
description: "User uploaded sol-score.nwctxt, a real 5-staff piano piece (Right/Left Hand + secondary voices + Pedal, grand-staff-grouped via WithNextStaff:Brace,ConnectBars,Layer). "
---


User uploaded `sol-score.nwctxt`, a real 5-staff piano piece (Right/Left
Hand + secondary voices + Pedal, grand-staff-grouped via
`WithNextStaff:Brace,ConnectBars,Layer`). It hit the newly-added
`timeSlicesSolver` iteration cap (`BAILING OUT after 200 iterations`) —
the safety net worked as intended (no freeze), but the underlying
oscillation needed a real fix.

# Root cause: the non-monotone soft constraint, flagged early this session, never revisited

Confirmed this is exactly the bug flagged in the very first investigation
pass (before the beam-rendering work took over): `TimeSlicesConstraintLayout`
computes a **hard** candidate position (from same-staff overlap — always
grows, never shrinks) and a **soft** candidate (triggered when a
*different* staff also has overlapping content — meant to avoid
over-widening when other staves are busy). The soft path was allowed to
**shrink** a slice's position (`setNextSlicePosition(..., allowShrink=true)`),
unlike the hard path. In a single-staff score this branch never triggers
(needs a different staff with content spanning both slices), which is
exactly why none of this session's test files — all single-staff — ever
hit it. `sol-score.nwctxt`'s 5 staves with very uneven content density
across them is precisely the condition needed: a hard constraint pushes a
slice forward, a soft constraint from a different staff pair later shrinks
it back, a hard constraint pushes it forward again, forever — the exact
oscillation the iteration cap caught.

# Implemented (user confirmed)

Made the soft constraint non-shrinking too — same monotone rule as the hard
constraint (`Math.max`, only ever grow). Removed the `allowShrink` parameter
from `setNextSlicePosition()` entirely; both call sites now use the single,
always-grow version. Guarantees convergence. Tradeoff: in some edge cases
spacing may end up slightly more generous than the original "shrink when
possible" logic intended — acceptable given a hang is a hard failure and
loose spacing is cosmetic, matching the "usable over pixel-perfect" priority.

Patch: `soft-constraint-monotone-fix.patch`
(`TimeSlicesConstraintLayout.java` only).

# Fix didn't resolve it — need to know which loop is actually oscillating

User reports the bail-out still fires after the monotone soft-constraint
fix. Realized both bail-out messages are currently identical text
("BAILING OUT after {} iterations...") — no way to tell whether it's still
`timeSlicesSolver` (meaning the fix above is incomplete or there's a second
issue in the same area) or actually `musicalEventsSolver` (meaning the fix
was aimed at the wrong loop entirely — this file's 5-staff bars/dynamics/
markers could plausibly hit a *different* oscillation there, e.g. in the
cross-staff `SamePosition` handling).

Added solver name + slice index/time to both messages so the next log
capture will disambiguate immediately, instead of guessing a second time.

Patch: `distinguish-bailout-source.patch` (`ScoreLayout.java` only).

# Confirmed: musicalEventsSolver, not timeSlicesSolver

Log line: `BAILING OUT (musicalEventsSolver, slice t=595, time=1569960) after
200 iterations`. So the previous fix (`TimeSlicesConstraintLayout`) was
aimed at the wrong solver — needed to confirm rather than guess a second
time. Given the earlier same-staff exclusion already applied to
`SamePosition`, it's not obvious from static reading alone whether this
slice (likely a dense multi-staff chord/dynamic/marker convergence) is
genuinely cycling forever or just needs more than 200 monotone passes to
settle — added a targeted diagnostic instead of guessing again.

Added a call counter to `MusicalEventsConstraintsSolver.solve()`; once it
reaches 185 (15 shy of the 200-iteration cap), every node's object +
position is printed on each remaining call — will show directly whether
values are truly repeating (real cycle → needs a constraint fix) or still
monotonically creeping upward (just needs a higher cap).

Patch: `sol-score-node-diagnostic.patch`
(`MusicalEventsConstraintsSolver.java` only).

# Implemented (user confirmed, robust fix + performance improvement)

**New:** `MusicalEventsConstraintGroupPosition` — replaces the pairwise
`MusicalEventsConstraintSamePosition` (deleted). All members of a same-type
cross-staff group share one small mutable holder (`double[1]`) representing
the group's current maximum position; each member's constraint raises
itself to the shared max if behind, or records a new max if ahead.
Converges in a small, constant number of passes regardless of group size
(worst case 2: one pass to discover the true max wherever it lands in
`nodes.values()` iteration order, one more to broadcast it to anything
visited earlier) — replacing the old pairwise ripple, whose convergence
time grew with the number of staves and exceeded the 200-iteration cap on
`sol-score.nwctxt`'s 5-staff bar-alignment slices. Also cuts constraint
object count for a group of n members from O(n²) pairs to O(n) — fewer
objects, less work per pass.

**Also fixed, a latent issue the per-pair exclusion didn't fully cover:**
`MusicalEventsConstraintsSolver`'s constraint-building now selects only the
*last* same-type event per staff (`Map<StaffEditor, MusicalEvent>`, insertion
order, last write wins) as that staff's representative for cross-staff
alignment — groups with fewer than 2 distinct staff-representatives are
skipped entirely (nothing to align). This closes a real gap in the earlier
per-pair skip: with 3+ staves, a staff's *earlier* same-type duplicate (e.g.
a regular bar before its own staff's ending bar) could still have been
individually pulled toward a *different* staff's single event, directly
fighting the `MinDistance` against its own staff's later duplicate — a
contradiction our single-staff test files never exercised. Now only the
true representative per staff competes for alignment at all.

Since this fixes the actual scaling behavior rather than just budgeting for
it, the iteration caps didn't need to change — the existing 200 is now far
more headroom than this group of constraints should ever need.

Files: new `MusicalEventsConstraintGroupPosition.java`; deleted
`MusicalEventsConstraintSamePosition.java` (user needs to `rm` this file
manually, patches can't delete files); `group-position-broadcast-fix.patch`
(`MusicalEventsConstraintsSolver.java`, also removes the temporary
node-position diagnostic now that the cause is confirmed and fixed).

# Decisions made so far (continued)
- Added temporary diagnostic prints to `PositionedMusicalElement.java`
  (`drawStem()`, `straightenBeamPositions()`) for the extreme-pitch-leap
  beam bug — not a fix, waiting on console output before proposing one.
- Hang fix confirmed working by user (single-note file; other fixtures being
  tested).
- Open question (still open): extend the iteration-cap guard to the other
  two unbounded solver loops, or leave as-is.
- Secondary-beam overshoot fix: not yet implemented — awaiting confirmation
  on scope (overshoot fix only, or overshoot fix + beamlet support).

---
