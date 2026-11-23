---
type: Log
title: "2026-07-02 — Beam rendering investigation → hang discovered"
description: "Priority: make all elements display correctly (\"beams need some love\" — user's words). "
---


# Starting point
Priority: make all elements display correctly ("beams need some love" — user's words).
A synthetic test file (`beam-test.nwctxt`, 6 bars exercising: flat 2-note beam,
ascending 4-note beam, mixed 8th/16th secondary-beam group, an extreme-leap
2-note beam, a descending beam, and a plain rest/quarter/half) was opened in
both real NoteWorthy Composer (renders correctly, screenshot confirmed) and
Macchiato-gui.

# Observed
Macchiato-gui does **not** render the file at all. The window shows almost
nothing (one small blue dot, top-left) and CPU usage spikes ("CPU heats").
This is not a cosmetic beam bug — it's a hang.

# Diagnosis (static analysis only — no JDK available in my sandbox to attach
a debugger or profiler, so this is a hypothesis, not a confirmed root cause)

The GUI's layout engine is a hand-rolled constraint/relaxation solver with
**three unbounded fixpoint loops** and no iteration cap or convergence
tolerance anywhere:

1. `ScoreEditor` → `computePreferredSize()` (called once after a file loads)
   runs on the Swing EDT via `invokeLater`. It builds a `ScoreLayout` and
   calls `layout.solve(0, 0)`.
2. `ScoreLayout.solve()` contains an outer `do { ... } while (changedIndex < nt)`
   loop, and inside it, two inner unbounded loops:
   - `while (musicalEventsSolver.solve())` — intra-time-slice constraints
     (`MusicalEventsConstraintsSolver`, using `MusicalEventsConstraintSamePosition`
     and `MusicalEventsConstraintMinDistance`).
   - `while (timeSlicesSolver.solve())` — inter-time-slice constraints
     (`TimeSlicesConstraintsSolver` → `TimeSlicesConstraintLayout`).
3. `PositionedMusicalElement.refreshLayout()` also has its own
   `while (solver.solve()) { ... }` (`PositionedMusicalElementConstraintsSolver`),
   which runs per-note during both layout and painting.

None of these loops have a max-iteration safety net or an epsilon-based
"close enough" convergence check — they rely entirely on the constraints
being monotone (each `solve()` call only ever pushes a position up, never
down) so that the fixpoint is reached and `solve()` eventually returns
`false`.

I found **one constraint that is not monotone**:
`TimeSlicesConstraintLayout.solve()` has a "soft constraint" branch (used
when two *different* staves interact) that can call
`setNextSlicePosition(pos, allowShrink=true)`, which is allowed to *decrease*
a slice's position. If two different constraints push a slice's position up
and down alternately across iterations, the loop never converges. However,
this specific path only triggers when comparing **two different staves**
(`staff1 != staff2`), and the test file has only one staff — so this
particular non-monotone path is probably *not* what's hanging on our file,
but it's a real bug worth fixing regardless (likely to bite multi-staff
scores, e.g. piano grand staff).

Because the crash happens even on a single staff, the more likely trigger is
either:
- an oscillation between `MusicalEventsConstraintsSolver` and the accidental/
  width-dependent constraints causing `slice.computeMaxWidth()` to flip
  between two values forever (which would re-trigger the outer `do/while` in
  `ScoreLayout.solve()` indefinitely), or
- a genuine infinite loop inside one of the per-note solvers for a specific
  beam/duration combination in the test file (mixed 8th/16th secondary beams,
  or the extreme-leap 2-note beam are the most likely candidates, since
  they're the least common cases NWC itself has clearly special-cased).

I can't narrow this further without either running the code or getting a
stack trace of the hang.

# Next step — need your help to pin down the exact trigger
Two options, either works, first one is faster if you're comfortable with it:

**Option A (fast, precise):** while it's hung, grab a thread dump
(`jstack <pid>`, or your IDE's "pause"/thread dump feature) and share it.
That will show exactly which loop is stuck, immediately — no guessing needed.

**Option B (bisection):** I'll split `beam-test.nwctxt` into cumulative
smaller files (bar 1 only, bars 1-2, bars 1-3, ... bars 1-6) and you open each
in increasing order until one hangs. That tells us which bar/beam pattern
triggers it, and I take it from there.

# Update — bisection result: even the minimal 1-bar file hangs

User confirmed: **all** cumulative bisection files hang, including
`beam-test-bars1-1.nwctxt` (just bar 1: two same-pitch 8th notes with
`Beam=First` then `Beam=Middle`). So the trigger is already isolated to this
one bar — good, but that bar itself has a bug in it (see below), so it
doesn't yet tell us whether beaming in general is broken or just this
malformed case.

# Correction — "missing Beam=End" theory ruled out by code reading

Checked `NoteEditorBuider` (lines ~133-144, ~228-239): the `Middle` and `End`
cases both call `newNote.addToBeamGroup(currentBeamGroup)` identically — the
only difference is `End` also resets `currentBeamGroup` to `null` for the
*next* group. `MusicalElementsGroup.getGroupCount()` is just `group.size()`,
which reaches 2 either way. So the beam-drawing flush condition
(`beamPositions.size() == nb`) should still be satisfied even with the
malformed marker. **The missing `Beam=End` is probably not the actual
trigger** — don't want to chase a fix for the wrong bug.

# Next diagnostic step — four more minimal fixtures, in order

- `step0-single-note.nwctxt` — one plain quarter note, no beam at all.
  Sanity baseline: does *any* content render, or is loading itself broken?
- `step1-two-notes-nobeam.nwctxt` — two unbeamed 8th notes, same pitch.
  Isolates: is it about having 2 notes/a beam group at all, or unrelated?
- `step2-two-notes-beamed-correct.nwctxt` — two 8th notes, properly beamed
  (`Beam=First` / `Beam=End`). Isolates: does a *well-formed* minimal beam
  group hang too?
- `step3-two-notes-beamed-malformed.nwctxt` — same as the original malformed
  bar 1 (`Beam=First` / `Beam=Middle`, no `End`), for direct comparison
  against step2.

Waiting on results from these before forming a fix design.

# Update — beam hypothesis dead: even a single unbeamed note hangs

User confirmed **all** of `step0`–`step3` hang, including
`step0-single-note.nwctxt` (one plain quarter note, no beam, nothing else).

This rules out beams entirely. The bug is not in the beam-drawing code — it's
something more fundamental in the open → parse → layout → paint pipeline
that breaks on *any* file.

Hand-traced `ScoreLayout.solve()` for the single-note case: one time slice,
zero pairwise constraints to evaluate, the outer `do/while` and both inner
`while (solver.solve())` loops should all terminate on their first check.
So the three unbounded loops flagged earlier are probably **not** actually
where execution is stuck. Continuing to guess from static reading alone is
no longer productive.

# Real NWC-exported file received (`test_nwctxt.nwctxt`)

Notable format details worth remembering once the hang is fixed (neither
explains this hang, since it also happens on plain-LF synthetic files):
- Uses `\r\n` (CRLF) line endings.
- Uses a bare `Beam` option with no `=value` inside `Opts` (e.g.
  `Opts:Stem=Down,Beam`) to mean "Middle" — need to confirm the parser
  handles a valueless special mixed into a comma list correctly.
- Two-staff piano template (`Right Hand` / `Left Hand`, grand staff,
  `WithNextStaff:Brace,ConnectBars`) — relevant later for the
  previously-noted non-monotone multi-staff soft-constraint bug in
  `TimeSlicesConstraintLayout`, but not relevant to a single-staff hang.

# Next step — need a real stack trace, static analysis has stalled

Asking the user to capture a thread dump while the app is hung on
`step0-single-note.nwctxt` (the simplest reproducer):

```
jps -l                    # find the Macchiato-gui process id (or: ps aux | grep -i macchiato)
jstack <pid> > hang.txt   # dump all thread stacks to a file
```

Then share `hang.txt`. That will show exactly which method call is stuck
(EDT thread, look for "AWT-EventQueue-0"), which turns this from guesswork
into a two-minute fix.

# Update — thread dump received, hang pinpointed

`hang7130.txt` (captured on `step0-single-note.nwctxt`, the one-note file)
shows the EDT (`AWT-EventQueue-0`) with `cpu=38678.47ms` out of
`elapsed=58.38s` (~66% sustained CPU), stuck at:

```
java.util.HashMap$HashIterator.nextNode(HashMap.java:1609)
java.util.HashMap$ValueIterator.next(HashMap.java:1633)
net.cadrian.macchiato.gui.editor.constraint.MusicalEventsConstraintsSolver.solve(MusicalEventsConstraintsSolver.java:107)
net.cadrian.macchiato.gui.editor.layout.ScoreLayout.solve(ScoreLayout.java:80)
net.cadrian.macchiato.gui.editor.ScoreEditor.lambda$1(ScoreEditor.java:199)
```

i.e. exactly the `while (musicalEventsSolver.solve())` loop flagged in the
very first investigation pass, confirmed as the actual hang site (not one of
the other two unbounded loops).

Hand-traced `MusicalEventsConstraintsSolver.solve()` (lines 104-117),
`MusicalEventsConstraintMinDistance.solve()`, and
`MusicalEventsConstraintSamePosition.solve()`: for a single-staff, one-note
file the constraint set should be at most one `MinDistance` pair (note →
bar), which converges in 1-2 calls by itself. A single stack sample can't
distinguish "genuinely stuck forever inside one call" from "this tiny call
is being made an astronomical number of times because the outer `while`
never sees `solve()` return `false`" — both look identical in a snapshot,
and 38.6s of CPU on a map with ~1-2 entries strongly suggests the latter:
something's position never settles, so `solve()` returns `true` forever.

Not yet certain *which* value oscillates or why — need a targeted diagnostic
rather than a fourth guess.

# Proposed next step (diagnostic only, not a fix) — awaiting confirmation

Add temporary logging to `ScoreLayout.solve()`'s `while (musicalEventsSolver.solve())`
loop (line 80): cap at ~20 iterations, print every node's object + position
each pass, run against `step0-single-note.nwctxt`. Output will show exactly
which element's position is bouncing/growing, pinpointing the actual broken
constraint. Will be clearly marked temporary and removed once we have the
real fix.

# Implemented — temporary diagnostic logging (confirmed by user)

Added to `ScoreLayout.solve()`, wrapping the `while (musicalEventsSolver.solve())`
loop at the confirmed hang site (was line 80, now ~83-98):
- Counts iterations.
- On every iteration, prints (`System.err`, so it shows regardless of
  logback config) the slice index/time and every event in that slice with
  its current `position`.
- Bails out after 200 iterations with a clear `[DIAG] BAILING OUT` message,
  so the app won't actually freeze this time — should return control
  promptly either way.

Clearly marked `TEMPORARY DIAGNOSTIC` / `END TEMPORARY DIAGNOSTIC` in the
source, to be removed once the root cause is confirmed and the real fix is
in place.

Not yet touched: the `timeSlicesSolver` loop (~line 106) has the same
unbounded shape but is not the confirmed hang site, so left alone for now to
keep this change minimal and targeted.

# Root cause confirmed, via diagnostic log output

`scorelayout-diagnostic_out.txt` shows two `BarElement`s at the same time
slice (`time=5040`, same staff), with positions diverging by a constant
~4.76 every iteration, forever:

```
iter=31: [0]=8509152.71  [1]=8509157.47
iter=32: [0]=8509157.47  [1]=8509162.23   <- [0] jumped to previous [1]
iter=33: [0]=8509162.23  [1]=8509166.99   <- same pattern, unbounded
```

`MusicalEventsConstraintsSolver` logs "Created 2 constraints" for this pair:
one `MusicalEventsConstraintSamePosition` (both events are type `"Bar"`, so
they're grouped together and required to be at the same position) **and**
one `MusicalEventsConstraintMinDistance` (both on the same staff, so
required to be `minDistance` apart). These two constraints directly
contradict each other; applied repeatedly they leapfrog forever instead of
converging — matching the observed unbounded growth exactly.

**Why two co-located `BarElement`s exist at all:** `Staff.closingBar` (see
`nwc/model/Staff.java`) is a separate `Bar` object representing the *style*
of the staff's final barline (from the `EndingBar` staff property, e.g.
`SECTION_CLOSE`) — it isn't meant to be an independent extra element.
`NoteEditorBuider.fillEditor()` visits every real element in the staff, then
**unconditionally** also visits `staff.getClosingBar()`:

```java
for (int e = 0; e < ne; e++) {
    staff.getElement(e).accept(this);
}
staff.getClosingBar().accept(this);   // always runs
```

`NoteEditorBuider` already tracks a `bar` boolean flag (`true` right after
`visitBar()` runs, `false` after every other visitor method) that exists
specifically to know whether the most recent element was a bar line — but
`fillEditor()` doesn't consult it before adding the closing bar. So any
staff whose content already ends with an explicit `|Bar|` gets a duplicate,
co-located `BarElement`, triggering the contradictory-constraint hang above.
This is why *every* synthetic test file hung (they all end with `|Bar|`),
while the real NWC file's first staff happens not to end with one.

# Fix proposal — awaiting confirmation

1. **Root-cause fix** (`NoteEditorBuider.fillEditor()`): guard the closing-bar
   visit with the existing `bar` flag:
   ```java
   if (!bar) {
       staff.getClosingBar().accept(this);
   }
   ```
2. **Defense-in-depth** (optional, separate from the fix above): add an
   iteration cap / warning log to all three unbounded `while (solver.solve())`
   loops (`ScoreLayout.java` x2, `PositionedMusicalElement.refreshLayout()`
   x1) so any future contradictory-constraint combination fails safely
   instead of hanging the EDT forever.
3. **Cleanup**: remove the temporary diagnostic logging block added earlier
   to `ScoreLayout.java`, once the fix is verified.

# Fix applied (user-side), synced locally

User applied both changes directly and shared the diff:
- `NoteEditorBuider.fillEditor()`: root-cause fix, `if (!bar) { staff.getClosingBar().accept(this); }`
  (plus an incidental unrelated cleanup: `visitChord(Chord chord)` →
  `visitChord(final Chord chord)`, and a whitespace fix).
- `ScoreLayout.java`: kept a slimmed defense-in-depth guard on the
  `musicalEventsSolver` loop only (iteration cap at 200, bail-out message,
  no more per-node verbose diagnostic prints — those were removed since the
  root cause is now known).

Synced my local copy to match exactly.

**Not yet done:** the other two unbounded loops (`timeSlicesSolver` in
`ScoreLayout.java`, and the one in `PositionedMusicalElement.refreshLayout()`)
still have no iteration cap. Asked user whether to add the same guard there
for consistency, or leave them unguarded since the root cause is fixed and
they haven't actually misbehaved.

---
