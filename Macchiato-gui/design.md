## 2026-08-31 — Sticky clef/key reminder overlay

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

## Working agreement
- Design first, get explicit confirmation, *then* implement.
- Every design decision gets recorded here as we go.

---

## 2026-07-02 — Beam rendering investigation → hang discovered

### Starting point
Priority: make all elements display correctly ("beams need some love" — user's words).
A synthetic test file (`beam-test.nwctxt`, 6 bars exercising: flat 2-note beam,
ascending 4-note beam, mixed 8th/16th secondary-beam group, an extreme-leap
2-note beam, a descending beam, and a plain rest/quarter/half) was opened in
both real NoteWorthy Composer (renders correctly, screenshot confirmed) and
Macchiato-gui.

### Observed
Macchiato-gui does **not** render the file at all. The window shows almost
nothing (one small blue dot, top-left) and CPU usage spikes ("CPU heats").
This is not a cosmetic beam bug — it's a hang.

### Diagnosis (static analysis only — no JDK available in my sandbox to attach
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

### Next step — need your help to pin down the exact trigger
Two options, either works, first one is faster if you're comfortable with it:

**Option A (fast, precise):** while it's hung, grab a thread dump
(`jstack <pid>`, or your IDE's "pause"/thread dump feature) and share it.
That will show exactly which loop is stuck, immediately — no guessing needed.

**Option B (bisection):** I'll split `beam-test.nwctxt` into cumulative
smaller files (bar 1 only, bars 1-2, bars 1-3, ... bars 1-6) and you open each
in increasing order until one hangs. That tells us which bar/beam pattern
triggers it, and I take it from there.

### Update — bisection result: even the minimal 1-bar file hangs

User confirmed: **all** cumulative bisection files hang, including
`beam-test-bars1-1.nwctxt` (just bar 1: two same-pitch 8th notes with
`Beam=First` then `Beam=Middle`). So the trigger is already isolated to this
one bar — good, but that bar itself has a bug in it (see below), so it
doesn't yet tell us whether beaming in general is broken or just this
malformed case.

### Correction — "missing Beam=End" theory ruled out by code reading

Checked `NoteEditorBuider` (lines ~133-144, ~228-239): the `Middle` and `End`
cases both call `newNote.addToBeamGroup(currentBeamGroup)` identically — the
only difference is `End` also resets `currentBeamGroup` to `null` for the
*next* group. `MusicalElementsGroup.getGroupCount()` is just `group.size()`,
which reaches 2 either way. So the beam-drawing flush condition
(`beamPositions.size() == nb`) should still be satisfied even with the
malformed marker. **The missing `Beam=End` is probably not the actual
trigger** — don't want to chase a fix for the wrong bug.

### Next diagnostic step — four more minimal fixtures, in order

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

### Update — beam hypothesis dead: even a single unbeamed note hangs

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

### Real NWC-exported file received (`test_nwctxt.nwctxt`)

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

### Next step — need a real stack trace, static analysis has stalled

Asking the user to capture a thread dump while the app is hung on
`step0-single-note.nwctxt` (the simplest reproducer):

```
jps -l                    # find the Macchiato-gui process id (or: ps aux | grep -i macchiato)
jstack <pid> > hang.txt   # dump all thread stacks to a file
```

Then share `hang.txt`. That will show exactly which method call is stuck
(EDT thread, look for "AWT-EventQueue-0"), which turns this from guesswork
into a two-minute fix.

### Update — thread dump received, hang pinpointed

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

### Proposed next step (diagnostic only, not a fix) — awaiting confirmation

Add temporary logging to `ScoreLayout.solve()`'s `while (musicalEventsSolver.solve())`
loop (line 80): cap at ~20 iterations, print every node's object + position
each pass, run against `step0-single-note.nwctxt`. Output will show exactly
which element's position is bouncing/growing, pinpointing the actual broken
constraint. Will be clearly marked temporary and removed once we have the
real fix.

### Implemented — temporary diagnostic logging (confirmed by user)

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

### Root cause confirmed, via diagnostic log output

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

### Fix proposal — awaiting confirmation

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

### Fix applied (user-side), synced locally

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

## 2026-07-02 — Beam rendering bug #2: secondary-beam overshoot

With the hang fixed, real beam rendering is now visible. User confirms bars
1-2 of `beam-test-bars1-4.nwctxt` (flat 2-note beam, ascending 4-note beam)
look correct; bar 3 (mixed 16th/16th/8th/16th/16th — secondary-beam group)
renders as a tangled/overlapping wedge (screenshot).

### Root cause (confirmed by code reading, `PositionedMusicalElement.drawBeams()`)

`BeamPosition.n` = flag count for that note (1=8th, 2=16th, 3=32nd, ...),
set from `flagCount` at the call site (line 275).

The secondary-beam loop (lines ~428-459) scans for contiguous runs of notes
with `n >= b` (needing beam level `b`) and draws one segment per run. Bug:
when a run ends (`bpi.n < b`), it draws the segment ending at `bpi` — the
note that just *failed* the test — instead of the *previous* note (the last
one that actually qualified):

```java
} else if (bps != null) {
    final double xs = bps.posx;
    ...
    final double xi = bpi.posx;   // wrong: bpi failed n>=b
    ...
    drawBeam(g2, xs, ys, xi, yi, beamWidth);
```

Every secondary-beam segment therefore overshoots by one full note-width,
extending into the following (unrelated) note's stem/notehead — matching
the tangled wedge in bar 3 exactly (16th,16th end their run at the 8th note,
overshooting onto it).

Related gap, not the same bug but adjacent: this loop only handles
*contiguous runs* of ≥2 qualifying notes. A genuinely isolated note needing
a higher beam level should get a short partial "beamlet" stub, not a full
segment. Currently there's no beamlet logic at all — after fixing the
overshoot alone, an isolated qualifying note (run length 1) would produce a
zero-length (invisible) extra beam instead of a correct short stub.

### Proposed fix — awaiting confirmation on scope

1. **Overshoot fix (confirmed bug, high confidence):** track the last
   qualifying `BeamPosition` seen in the run and use *that* as the segment
   end point, not the disqualifying one.
2. **Beamlet support (adjacent gap, more design needed):** for a run of
   exactly one qualifying note, draw a short stub (~half the gap to a
   neighbor) instead of a zero-length segment. Needs a direction convention
   (which side to point toward) — proposing: point toward the previous note
   if this isn't the first note in the beam group, else point toward the
   next note. Can be done now or as a follow-up after part 1 is verified.

### Implemented — both parts together (confirmed by user)

Rewrote `PositionedMusicalElement.drawBeams()`'s secondary-beam loop:
- Tracks `runStart`/`runEnd` (indices into `beamPositions`) instead of a
  single `bps` pointer, so `runEnd` is always the last note that actually
  qualified for the beam level — fixes the overshoot bug.
- Extracted the per-run drawing into a new helper,
  `drawSecondaryBeamSegment()`: for a run of ≥2 notes, draws the full
  segment between the first and last qualifying note (as before, just with
  the correct endpoint); for a run of exactly 1 note (isolated), draws a
  short beamlet stub instead — half the horizontal distance to its nearest
  neighbour in the beam group (previous note, unless it's the very first
  note of the group, in which case the next note).

Patch: `beam-secondary-fix.patch` (touches only
`PositionedMusicalElement.java`, `drawBeams()` region).

---

## 2026-07-03 — Beam rendering bug #3: fixed staff height clips extreme positions

Secondary-beam fix confirmed good for bars 1-3 of `beam-test-bars1-4.nwctxt`.
Bar 4 (the extreme-leap 2-note beam, `Pos:-2` to `Pos:8`) is still wrong —
screenshot shows it cut off / clipped, unlike the secondary-beam "junk"
looked before. Different bug, unrelated to the secondary-beam fix.

### Root cause (confirmed by code reading, `ScoreLayout.setSizes()`)

```java
final int sh = (int) (2 * zoom + .5);
staff.setHeight(sh);
```

Every staff gets a **fixed** height of exactly `2 * zoom` pixels, regardless
of how far actual note positions (and their stems/beams/ledger lines) extend
above or below the 5-line staff. Bars 1-3 stay within a modest pitch range
and happen to fit inside that fixed band; bar 4 goes well below (`Pos:-2`)
and well above (`Pos:8`) the staff, so its content gets clipped by the
component's reported bounds/viewport.

### Proposed fix — awaiting confirmation

`PositionedMusicalItem.getPositionY()` already exposes each note/rest's
staff-position (used e.g. by `NoteHeadItem` for ledger-line placement), so a
real content-based height is computable:

1. Add a way to query the min/max staff-position of a `MusicalEvent`'s
   content — e.g. `getMinStaffPosition()` / `getMaxStaffPosition()` on
   `MusicalEvent`, meaningfully implemented on `PositionedMusicalElement`
   (min/max across its items), defaulted to a small fixed range (e.g. 0) for
   non-note elements (clef, bar, key/time signature) for now.
2. In `ScoreLayout.setSizes()`, compute `sh` per staff as
   `Math.max(2 * zoom, contentSpanInPixels + margin)`, where
   `contentSpanInPixels` comes from converting the min/max staff-position
   across all events in that staff via `EditorUtils.getPosition()`, and
   `margin` is a fixed allowance for stems/flags/ledger-line glyphs beyond
   the notehead itself.

This is a pragmatic fix (good enough to stop clipping, not pixel-perfect
bounding boxes) — a more thorough version (exact rendered bounding boxes via
a measure-then-paint pass, covering every element type) would be a natural
follow-up during the broader "all elements display prettily" pass, not
needed just to fix this clipping.

---

## 2026-07-03 — Correction: previous report was about bar 4, not bar 1

User clarified: the "starting beam is wrong" report was about bar 4 (the
extreme-leap beam), not bar 1. The bar-1 investigation above (beam bug #4)
was a misunderstanding on my part — no bug there, nothing further to chase.

---

## 2026-07-03 — Extreme-pitch-leap beam bug: hypothesis walked back, added diagnostics

Confirmed with user: the report is about bar 4 specifically (`Pos:-2` beamed
to `Pos:8`) — first note's stem starts ~one octave too high, and the beam
sits at notehead level instead of extending to a proper stem tip. This
matches a bug already flagged (unconfirmed) in earlier design notes: "stem
foot anchored to shared minYup/maxYup rather than the note's own notehead
position."

On closer reading, that specific mechanism doesn't hold up for this case:
bar 4's two notes are sequential (not a chord), so each is a separate
`PositionedMusicalElement` with its own single-item `itemsUp`, meaning
`minYup`/`maxYup` in `draw()` are already per-note, not shared. And in
`straightenBeamPositions()`, the first note's own `posy0`/`posy1` are left
completely unchanged (`bp.posx - first.posx == 0` for itself) — so the
group-wide slope adjustment shouldn't be able to corrupt the first note's
own foot position either, at least not through the mechanism written down
previously.

Rather than implement a fix aimed at a mechanism I can't actually confirm
in the current code (already got two hypotheses wrong earlier tonight —
beams, then bar 1), added temporary diagnostic prints instead:
- In `drawStem()`: prints `y0`, `y1`, `posy0`, `posy1`, `flagCount`,
  `isDefaultStem` for every stem drawn.
- In `straightenBeamPositions()`: prints each `BeamPosition`'s `posx`,
  `posy0`, `posy1` before and after the slope adjustment.

Both marked `TEMPORARY DIAGNOSTIC`, trivial to remove. Waiting on console
output from opening the bar-4 file to see the actual numbers before
proposing a fix.

---

## 2026-07-03 — Build note (not a code bug): font failed to load via bare exec:java

User hit `IOException: Problem reading font data` running the CLI Maven
command from earlier. Diagnosed: the source `Bravura.otf` is fine (valid,
512924 bytes, confirmed on user's machine); `target/classes/fonts/...` was
simply missing entirely. Cause: invoking
`org.codehaus.mojo:exec-maven-plugin:...:java` by full plugin coordinates
runs only that one goal, bypassing the normal lifecycle (`process-resources`,
`compile`), so resources never get copied to `target/classes` unless a full
build already did it. Not a source-code issue — fixed by chaining `compile`
before the exec-plugin goal in the same invocation so resources get copied
first. No design decision needed here, noted for completeness.

**Follow-up build note:** the corrected command still had `-am` left over
from the first command, which added the root aggregator POM (and
`Macchiato` core) into the reactor for that second command too — since
goals given on the CLI run against every reactor project in turn,
`exec:java` was attempted against the root POM project (packaging `pom`, no
code), causing `ClassNotFoundException` before ever reaching
`Macchiato-gui`. Fix: drop `-am` from the second command (not needed, since
the first command already installed `Macchiato` core to the local repo) —
`mvn -pl Macchiato-gui compile org.codehaus.mojo:exec-maven-plugin:...:java ...`
targets only the one module.

### Root cause confirmed via diagnostic output

Bar 4 (`Pos:-2` beamed to `Pos:8`), from `beam-extreme-leap-diagnostic_out.txt`:

```
[DIAG] drawStem up=true  y0=-2.0 y1=5.0 -> posy0=43.197 posy1=12.389   (Note 1, Pos:-2)
[DIAG] drawStem up=false y0=1.0  y1=8.0 -> posy0=29.994 posy1=-0.815   (Note 2, Pos:8)
[DIAG] straighten up=false slope=-0.7089 bp.posx=412.7 bp.posy0=43.197 bp.posy1=12.389
    -> adjustedY0=38.796 adjustedY1=12.389   (this is Note 1's data!)
```

`NoteEditorBuider` decides each note's stem direction **individually** from
its own pitch (`position > 4 → down, else → up`; see `visitNote()`), with no
awareness of the beam group. `Pos:-2` → up, `Pos:8` → down — genuinely
opposite stem directions within one beam group. Real notation always uses
**one shared stem direction per beam group**, never mixed per-note.

`straightenBeamPositions()` then processes the whole group with a single
`up` flag (here `false`), applied uniformly — even though Note 1 was built
with up-stem semantics (`posy0`=notehead, `posy1`=tip for up; reversed for
down). Applying the down-stem formula to Note 1's up-stem data shifts its
notehead-reference value by `-beamWidth` (`43.197 → 38.796`), a real,
confirmed corruption — though numerically only ~1 beam-width, not a full
octave, so the full visual severity likely also comes from the mismatched
stem directions themselves (one stem physically pointing up, one down,
joined by a single beam), not this offset alone.

### Proposed fix — awaiting confirmation

The real fix is upstream of the drawing code: **a beam group must be
assigned one stem direction for the whole group**, decided once, not derived
independently per note from each note's own pitch. This means changes in
`NoteEditorBuider` (or wherever stem direction is currently decided per
note) to:
1. Detect when a note belongs to a beam group (already tracked via
   `currentBeamGroup`/`BeamPosition` FIRST/MIDDLE/END).
2. For the whole group, compute a single direction using a real notation
   convention — common choices: the note furthest from the middle line
   determines the direction, or majority-of-notes-above/below decides it.
3. Apply that one direction to every note in the group, overriding each
   note's individual default.

**Needs a decision:** which convention to use for picking the group's
direction. Proposing "note furthest from the middle line wins" (standard in
most engraving software) as the default, open to alternatives.

This is a more structural change than previous fixes (touches how notes are
built, not just how they're drawn) — flagging that explicitly before
proceeding. Once this is fixed, the drawing-side `straightenBeamPositions()`
code should no longer receive mismatched per-note `up` values at all, so no
separate drawing-side patch should be needed for *this* bug.

### Implemented (user confirmed convention #1, "furthest note wins")

`NoteEditorBuider.java`:
- Added `computeBeamGroupStemDirections(Staff)`: pre-scans a staff's
  elements (before the main visitor pass) using `SoundingElement` (common
  base of `Note`/`Chord`) to find beam groups via `getBeamPosition()`
  (FIRST/MIDDLE/END), and for each resolved group of ≥2 notes, picks the
  note furthest from the middle line (position 0) and uses its side
  (above/below) to decide one shared stem direction for the whole group.
  Only overrides notes whose own `getStemDirection() == AUTO` — an explicit
  per-note `Stem=Up/Down` is still respected.
- Result stored in a new `Map<SoundingElement, Boolean> beamGroupStemUp`
  field (`IdentityHashMap`), recomputed per staff in `fillEditor()` before
  visiting elements.
- `visitNote()` and `visitChord()`'s `AUTO` case now consult this map first,
  falling back to the old per-note `position > 4` default only when the note
  isn't part of a (size ≥2) beam group.
- Defensive: a beam group with no explicit `End` (malformed input, as our
  own early test fixtures had) still gets its direction resolved rather than
  left inconsistent.

`PositionedMusicalElement.java`: removed the temporary diagnostic prints
from `drawStem()` and `straightenBeamPositions()` now that the root cause is
fixed further upstream (note-building time, not drawing time) — drawing code
should no longer receive mismatched per-note `up` values within one beam
group at all.

Patches: `beam-group-stem-direction-fix.patch` (`NoteEditorBuider.java`),
`beam-diagnostic-removal.patch` (empty — confirms `PositionedMusicalElement.java`
is back to its state after the earlier secondary-beam fix, no diagnostic
code left behind).

### "Nothing changed" after applying the fix — likely stale build, not a logic bug

User reported no visible change on bar 4 after applying
`beam-group-stem-direction-fix.patch` and rebuilding. Their build log shows:

```
[INFO] --- compiler:3.13.0:compile (default-compile) @ Macchiato-gui ---
[INFO] Nothing to compile - all classes are up to date.
```

This is the likely explanation: Maven's incremental compiler decided nothing
needed rebuilding, so the app probably ran the **old** `.class` files from
before the fix, not the patched source. Possible causes: the patch tool
didn't update the file's mtime, or a previously-installed jar is shadowing
the fresh module output. Asked user to (1) `grep` the source file to confirm
the patch actually landed, and (2) rerun with `clean compile` (forcing a
full wipe of `target/`) instead of plain `compile`, before concluding the
fix itself is wrong.

### Stem-direction fix confirmed correct, but a separate bug remains

User tested bar 4 after the fix: **both stems now point down**, matching
NWC's own rendering direction — confirms the beam-group stem-direction fix
works as intended. However, a distinct bug remains: the first note's stem
still starts far too high — the beam appears to come out of the notehead
directly instead of extending down to it, so this was never fully explained
by the direction-consistency bug alone.

Re-traced `draw()`'s down-stem branch (`minYdown - stemLength` →
`drawStem`) by hand for note 1 alone (single item, `minYdown = maxYdown =
-2`, `stemLength = 7`): computes `y0 = -9, y1 = -2`, which should extend the
stem correctly from the notehead down to well below the staff. Can't find
the bug from this reasoning alone — already got this specific bug wrong
once (the "shared minYup/maxYup" theory), so re-instrumenting instead of
guessing again.

### Re-added diagnostics (more complete this time, user confirmed "proceed")

Added `[DIAG]` prints covering the *whole* chain in one pass, in
`PositionedMusicalElement.java`:
- `draw()`: both the up-stem and down-stem branches now print
  `minYup`/`maxYup`/`minYdown`/`maxYdown`, `stemLength`, `flagCount`, and the
  `y0`/`y1` about to be passed into `drawStem()`.
- `drawStem()`: prints `y0`, `y1`, `delta`, and the resulting `posy0`/`posy1`.
- `straightenBeamPositions()`: prints each `BeamPosition` before/after the
  slope adjustment (unchanged from before).

Patch: `beam-full-chain-diagnostic.patch` (touches only
`PositionedMusicalElement.java`, applies on top of the already-applied
stem-direction fix). All still marked temporary, to be removed once the real
cause is found.

### Correction — earlier stem-direction fix was dead code; found the real mechanism

New diagnostic output revealed the earlier `NoteEditorBuider` fix had **no
actual effect**. Bar 2 (positions 0,2,4,6) showed all four notes unified to
`down-branch`, which looked like confirmation — but bar 4 (-2, 8) still
showed mixed up/down, exposing that "bar 2 working" was coincidental.

Root cause: `PositionedMusicalElementConstraintsSolver`'s
`StemDirectionDetector`/`StemDirectionDispatcher` (used by
`PositionedMusicalElement.refreshLayout()` to partition `items` into
`itemsUp`/`itemsDown` at draw time) is the code that actually decides
up/down — not the `stemPosition` computed in `NoteEditorBuider`. For any
`NoteHeadItem` whose raw model `stemDirection` is `AUTO` (every note tested
so far), it ignores the passed-in `stemPosition` entirely and re-derives
direction from scratch via `midy = (ymin+ymax)/2; midy >= 0 ? down : up`
(each item's own `positionY`, no beam-group awareness). `NoteHeadItem` never
even exposes a getter for `stemPosition` — it's only used internally for
`getStemPositionX()`. So `NoteEditorBuider`'s beam-group-aware decision had
no way to reach the code that matters; it's been dead code for non-chord
notes since it was written. For bar 2, positions 0,2,4,6 are all ≥0, so the
independent `midy >= 0` rule alone already yields "all down," coincidentally
matching what unification would have produced anyway. Bar 4 (-2, 8) exposed
the truth: -2→up, 8→down per that independent per-item rule, unaffected by
the earlier fix.

### Corrected fix — awaiting confirmation

1. Add a getter to `NoteHeadItem` exposing the already-computed
   `stemPosition` (`LEFT`/`RIGHT`/`null`).
2. In `StemDirectionDetector`/`StemDirectionDispatcher`
   (`PositionedMusicalElementConstraintsSolver.java`), prefer that
   `stemPosition` when set — route directly to `up`/`down` — falling back to
   the existing ymin/ymax auto-derivation only when it's genuinely unset
   (defensive; shouldn't happen for non-`WHOLE` notes given current code,
   but harmless to keep as a fallback rather than an assumption).

This makes `NoteEditorBuider`'s beam-group-aware decision (already
implemented, just not reaching this code) actually take effect.

### Implemented (user confirmed)

`NoteHeadItem.java`:
- Added a `stemPosition` field (was previously a constructor parameter that
  was never stored anywhere — accepted and silently discarded).
- Stored it in the constructor.
- Added `getStemPosition()` getter.

`PositionedMusicalElementConstraintsSolver.java`:
- `StemDirectionDetector.visitNoteHeadItem()`: now returns early (skipping
  the ymin/ymax auto-accumulation) when `noteHeadItem.getStemPosition() !=
  null` — i.e., when direction was already decided upstream.
- `StemDirectionDispatcher.visitNoteHeadItem()`: now checks
  `getStemPosition()` when the raw model direction is `AUTO`, routing
  directly to `up`/`down` (`RIGHT`→up, `LEFT`→down) instead of falling
  through to the generic `auto` setter. Falls back to the original
  ymin/ymax-based auto-derivation only when `stemPosition` is genuinely
  `null` (e.g. `WHOLE` notes, which have no stem at all).

This makes `NoteEditorBuider`'s beam-group-aware stem-direction decision
(implemented earlier, previously inert) actually reach the code that decides
`itemsUp`/`itemsDown` placement at draw time.

Patches: `notehead-stemposition-field.patch`, `stem-direction-dispatch-fix.patch`
(both apply on top of everything applied so far — the beam-group fix in
`NoteEditorBuider.java` and the diagnostic prints in
`PositionedMusicalElement.java`, which should now be removed since the real
mechanism is confirmed).

**Still pending:** removing the temporary diagnostic prints from
`PositionedMusicalElement.java` (per the "clean up once confirmed" plan) —
holding off until user confirms bar 4 actually renders correctly now, in
case another round of diagnostics is needed.

### Implemented (user confirmed both)

**1. Middle-line beam groups now default to stem-down** —
`NoteEditorBuider.resolveBeamGroupStemDirection()`: changed
`up = furthestPosition <= 0` to `up = furthestPosition < 0`, so a group
whose furthest note sits exactly on the middle line (position 0, as in
bar 1) resolves to down instead of up. The separate single-note fallback
(`position > 4`, used only outside beam groups) is untouched — not flagged,
left as-is.

**2. Beam slope capped for extreme intervals** —
`PositionedMusicalElement.straightenBeamPositions()`: added a `zoom`
parameter (needed to compute the cap), and after the existing slope
computation, clamp it so the total rise across the beam never exceeds about
one staff space (`EditorUtils.getPixelsPerStaffSpace(musicFont, zoom)`),
regardless of the underlying pitch interval — preserving direction, only
limiting steepness. Starting value chosen as a reasonable default; may need
visual tuning against NWC after testing.

**Cleanup:** removed all remaining temporary `[DIAG]` prints from
`PositionedMusicalElement.java` (`draw()`'s up/down branches, `drawStem()`,
and the `straightenBeamPositions()` update loop) — root cause fully
confirmed, no longer needed.

Patches: `middle-line-stem-down.patch` (`NoteEditorBuider.java`),
`beam-slope-cap-and-cleanup.patch` (`PositionedMusicalElement.java`, slope
cap + full diagnostic removal combined).

**Workflow note:** going forward, `design.md` is sent to the user
immediately whenever it's modified (added as a standing memory preference
for this project, not just this session).

### Implemented (user confirmed)

User checked bar 1 against real NWC: those notes are **not beamed** in NWC
— because the sequence ends on `Beam=Middle` with no proper `End` (my own
test-fixture bug from early in this session), and NWC apparently falls back
to individual flagged notes for a malformed sequence like that rather than
drawing a beam. Also confirmed: for *unbeamed* notes, position 0 (middle
line) should default to stem-down, not up.

**1. Malformed beam sequences now render as individual flagged notes,
matching NWC.** Renamed `computeBeamGroupStemDirections()` →
`analyzeBeamGroups()`, which now populates two outputs in one pass over the
staff: the existing `beamGroupStemUp` direction map, and a new
`invalidBeamMembers` identity-set. A group is added to `invalidBeamMembers`
whenever it doesn't cleanly close with `End` — either a new `First` starts
before the current group closed, or the staff ends mid-group. In
`visitNote()`/`visitChord()`, the beam-switch (`createBeamGroup`/
`addToBeamGroup`) is now skipped entirely for members of
`invalidBeamMembers` (`if (beam != null && !invalidBeamMembers.contains(note))`),
so they never enter a `MusicalElementsGroup` and fall through to normal
individual-note rendering (flags instead of a beam) — exactly like any other
unbeamed note elsewhere in a file.

**2. Consistent middle-line threshold for unbeamed notes.** Changed the
single-note `AUTO` fallback (used when a note isn't part of a beam group,
including ones just detected as invalid above) from `position > 4` to
`position < 0`, matching the beam-group rule exactly. This makes an unbeamed
note at position 0 default to down (as confirmed), and also flips the
default for unbeamed notes at positions 1-4 from up to down — those weren't
specifically tested, so flagging this in case it doesn't match NWC; easy to
special-case position 0 alone instead if positions 1-4 turn out to need the
old behavior.

Patch: `malformed-beam-and-middle-line-fix.patch` (`NoteEditorBuider.java`
only).

---

## 2026-07-03 — Staff height: corrected design using declared StaffProperties

User pointed out a much better approach than my original min/max-note-
position proposal: nwctxt files already declare staff vertical extent via
`StaffProperties`, e.g. `|StaffProperties|...|BoundaryTop:18|BoundaryBottom:10|...`.

Checked the model: `Staff.getProperties().getBoundaryTop()`/
`getBoundaryBottom()` are already fully parsed by `NwcModelBuilder`
(`parseStaffPropertiesElement`) — this data exists, it's just never consumed
by the GUI layer. My original plan (compute height from note min/max
position) is scrapped in favor of using this directly.

### Revised design — awaiting confirmation

1. `StaffEditor` (GUI layer) currently only copies the staff's `name` from
   the model (`staffEditor.setName(staff.getName())`) — add `boundaryTop`/
   `boundaryBottom` fields + getters/setters.
2. `NoteEditorBuider.fillEditor()`: also copy
   `staff.getProperties().getBoundaryTop()`/`getBoundaryBottom()` onto the
   `StaffEditor` when building it.
3. `ScoreLayout.setSizes()`: replace the fixed `2 * zoom` with a height
   derived from `boundaryTop + boundaryBottom`, converted to pixels via the
   existing `EditorUtils.getPosition()`.

### Open uncertainty
- Units/reference point for `BoundaryTop`/`BoundaryBottom` assumed to match
  the same half-line-space position units as note `Pos` values (so directly
  usable via `EditorUtils.getPosition()`), each measured from the middle
  line — not yet confirmed against NWC's actual behavior; may need visual
  tuning.
- Fallback needed when both are `0` (file omits `StaffProperties` or these
  fields, e.g. some of our own test fixtures) — falling back to the old
  `2 * zoom` minimum so minimal files don't regress to a collapsed staff.

### Implemented (user confirmed)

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

### Root cause of "no visible change" clarified, then TODO fixed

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

### Correction — boundaries are likely measured from center, not the staff lines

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

### Implemented (user confirmed)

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

### Correction — target should be the right edge (width), not the left edge (position)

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

### Corrected fix — awaiting confirmation

Revert `drawStaff()`'s target back to `width` (right edge, correct for both
single and double bars), but keep the actual improvement: remove the
hardcoded fudge factor, aligning the final line-tile so its right edge lands
exactly at `width` with no magic-number adjustment.

### Implemented (corrected version)

Reverted `drawStaff()`'s line-tiling target back to `width` (the last
element's right edge — correct for both single and double/final bars),
while keeping the actual fix: the last tile is now placed at exactly
`width - dx` with no fudge factor, landing flush with no gap.

Patch: `staff-line-end-fix-v2.patch` (`StaffEditor.java` only, supersedes
the previous `staff-line-end-fix.patch`).

### Implemented — one-pixel overshoot fix

User reported the line now overshoots by one pixel. Cause: `dx` is defined
as `trueGlyphWidth - 1` (a 1px tiling-overlap adjustment), so the final
tile's right edge (`lx + trueGlyphWidth`) landed at `width + 1` when
`lx = width - dx`. Fixed: `lx = width - dx - 1`.

Patch: `staff-line-end-pixel-fix.patch` (`StaffEditor.java` only, applies on
top of `staff-line-end-fix-v2.patch`).

---

## 2026-07-05 — User-contributed additions synced (theme switching, proper quit)

User made these changes directly (not implemented by me) and shared the
updated module; synced my copy to match. Documenting for the record, no
design decisions needed on my end — purely descriptive.

**Light/Dark theme switching:**
- `MacchiatoGui.java`: registers both `FlatDarkLaf` and `FlatLightLaf` via
  `installLafInfo()` (previously only dark was available), defaults to
  `FlatLightLaf` on startup (was hardcoded dark), and adds Linux-specific
  window-decoration setup (`JFrame`/`JDialog.setDefaultLookAndFeelDecorated(true)`
  gated on `SystemInfo.isLinux`).
- `HelpMenu.java`: new "Look and Feel" submenu, listing every installed
  FlatLaf variant as a radio button; selecting one calls
  `UIManager.setLookAndFeel(...)` then `context.getHelpActions().lookAndFeelChanged(className)`.
- `HelpActions` interface: new `lookAndFeelChanged(String className)` method.
- `MainFrame`: new `HelpActionsImpl`, whose `lookAndFeelChanged()` calls
  `SwingUtilities.updateComponentTreeUI(MainFrame.this)` to apply the new
  theme live, no restart needed.
- `NoopGuiActions`: updated with no-op implementations of the two new
  interface methods (`lookAndFeelChanged`, `quitApplication`) to stay in
  sync with the expanded interfaces.
- Custom-painted UI elements made theme-aware instead of hardcoded for dark
  mode: `StaffEditor` (focus highlight fill + border, via
  `FlatLaf.isLafDark()` and `UIManager.getColor("TextField.selectionBackground")`),
  `ScoreEditor` (background/foreground via `UIManager` keys instead of
  `Color.lightGray`/`Color.black`), `ButtonTabComponent` (close-button X
  color and rollover color).

**Proper quit handling (previously just `EXIT_ON_CLOSE`, no interception):**
- `FileActions` interface: new `quitApplication()` method.
- `FileMenu`: new "Quit" item (Ctrl+Q) wired to it.
- `MainFrame`: `setDefaultCloseOperation` changed from `EXIT_ON_CLOSE` to
  `DO_NOTHING_ON_CLOSE`; added a `WindowListener` so the window's own close
  button also routes through the same path; both funnel into a new
  `closeApplication()` (disposes + `System.exit(0)`, with a TODO noting it
  should eventually prompt to save unsaved files first — not implemented
  yet).

**Other:** default window size increased from 800×600 to 1024×768;
`flatlaf` dependency bumped 3.6 → 3.7.1 (needed for the LAF-switching APIs
used above).

Verified: none of this conflicts with or touches the beam/staff-height work
from this session — all changes are additive and orthogonal. Synced files:
`MacchiatoGui.java`, `NoopGuiActions.java`, `ScoreEditor.java`,
`StaffEditor.java`, `ButtonTabComponent.java`, `MainFrame.java`,
`FileActions.java`, `FileMenu.java`, `HelpActions.java`, `HelpMenu.java`,
`pom.xml`.

---

## 2026-07-05 — Ending bar: real fix, replacing the earlier band-aid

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

### Implemented (user confirmed)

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

### Implemented (user confirmed, explicitly not aiming for pixel-exact NWC parity)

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

### Implemented (user confirmed both, outline also stretches to full width)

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

## 2026-07-06 — User-contributed additions synced (options, theming, highlight colors, robustness)

User implemented this round entirely themselves — a much larger set of
changes than the left-bar-thickness fix discussed just before, but all
coherent. Compared their upload against my sandbox file by file and synced
to match exactly (source trees now identical). Documenting for the record.

**Left margin / active-staff marker (resolves the two open items from the
previous exchange):**
- `LEFT_MARGIN_FACTOR` tuned from `0.5` down to `0.3` after visual testing.
- The unconditional "system start line" I'd added is removed — replaced
  with a real leading `BarElement` added to every staff in
  `NoteEditorBuider.fillEditor()` (`new Bar(); startBar.setExcludeFromBarCount(true);`),
  giving each staff a proper model-backed opening bar-line instead of a
  decorative one.
- `StaffEditor.drawBackground()`: the active-staff marker is now a thick
  left-edge bar (`4 * zoom / DEFAULT_ZOOM` wide) drawn only when `focused`,
  exactly as discussed — plus a background fill for the *inactive* case too
  (`ThemeColor.EDITOR_INACTIVE_BACKGROUND`), which wasn't part of the
  original ask but fits naturally with the new theming system below.

**New: full options/theming system:**
- `ApplicationOptions` (new): loads/saves a `Properties` file in the OS's
  standard config directory (`%APPDATA%` on Windows, `$XDG_CONFIG_HOME` or
  `~/.config` elsewhere), layered under a bundled `application.properties`
  default. Owned by `ApplicationContext`, exposed via `getOptions()`.
- `ThemeColor` (new, `gui.main`): an enum of every themable color (staff
  highlight, active/inactive backgrounds, active/inactive staff, 7 numbered
  highlight colors, etc.), each with light/dark defaults sourced directly
  from FlatLaf's own theme defaults where sensible. Colors are stored in
  `UIManager` (so they participate in the existing theme system) and
  persisted via `ApplicationOptions`. `ThemeColor.get(name)` also resolves
  NWC's own named colors (e.g. `"Highlight1"`) via `ThemeColor.highlight()`.
- `gui.options` package (new): `OptionsDialog` plus seven tabbed panels
  (`ColorOptionsPanel`, `MidiOptionsPanel`, `RecordOptionsPanel`,
  `ImportOptionsPanel`, `FoldersOptionsPanel`, `EditorOptionsPanel`,
  `FileOptionsPanel`) — a full preferences UI. Wired up: `MainFrame` gets a
  `ToolsActionsImpl` whose `showOptions()` opens it; `ToolsMenu`'s
  previously-disabled "Options…" item is now enabled. (`showMuteList()`/
  `showTransposeStaff()` remain TODO stubs, correctly not yet implemented.)

**New: per-element highlight-color support from the nwctxt `Color:`
property** — threaded through the whole element hierarchy:
- `AbstractMusicalElement`/`AbstractTimedMusicalElement`/
  `AbstractTimelessMusicalElement`: constructors now take a `color` String,
  stored and exposed via `getColor()`.
- Every concrete element (`BarElement`, `ClefElement`, `KeySignatureElement`,
  `MultiBarRestStart/EndElement`, `TimeSignatureElement`,
  `PositionedMusicalElement`) passes its model object's `getColor()` through,
  and in `draw()`, if non-null, sets `g2.setColor(ThemeColor.highlight(color).getColor())`
  before drawing — same pattern in each, consistently applied.
- `NoteEditorBuider`: `PositionedMusicalElement`'s constructor call sites
  updated to pass `chord.getColor()`/`note.getColor()`/`rest.getColor()`.
- `NwcModelBuilder`: `Color` property parsing changed from `getSpecial()` to
  `getBigDecimal(color).toString()` — suggests these values are numeric/hex
  codes in practice, matching `ThemeColor`'s ARGB `BigInteger` parsing.

**Other robustness/correctness fixes:**
- `PositionedMusicalElement.refreshLayout()`: the third previously-unguarded
  `while (solver.solve())` loop (`PositionedMusicalElementConstraintsSolver`,
  used for accidental positioning) now has an iteration cap (100, with a
  `LOGGER.warn("Too many changes")` if exhausted) — the defense-in-depth
  item flagged as still-open earlier in this document. `ScoreLayout`'s
  `timeSlicesSolver` loop remains unguarded (still open, not addressed this
  round).
- `NoteEditorBuider`: beam `MIDDLE` case now creates a new beam group if
  `currentBeamGroup` is somehow `null` (defensive — avoids an NPE on a
  `Middle` with no preceding `First`), instead of assuming a group is always
  already open.
- `MainFrame`: file-open now catches `RuntimeException` in addition to
  `IOException`, and shows a proper `JOptionPane` error dialog instead of
  only logging — real user-facing feedback on a bad/unsupported file
  instead of a silent failure.
- **Bug fix:** `HelpMenu` was calling `super("Tools")` instead of
  `super("Help")` — a pre-existing copy-paste bug meaning the Help menu's
  title was literally "Tools". Fixed.
- `NwcModelBuilder`: two more recognized (stubbed) element types,
  `SustainPedal` and `TempoVariance`; `Muted` note option now parsed
  (`SoundingElement.setMuted()`, new field); `XNoteSpace` changed from `int`
  to `float` for finer control.
- `ScoreLayout`: verbose `LOGGER.debug` tracing removed from the solve loop;
  the last remaining `System.err` diagnostic print (the 200-iteration
  bail-out warning) replaced with a proper `LOGGER.warn`.
- Minor Java 21 modernization pass in `NoteEditorBuider` (arrow-style
  `switch` expressions for beam/tuplet handling, pattern-matching
  `instanceof`).

Verified no conflicts with prior session work — all changes build on top of
it cleanly. Full file list synced: `ApplicationContext.java`,
`ApplicationOptions.java` (new), `ScoreEditor.java`, `StaffEditor.java`,
`MusicalEventsConstraintsSolver.java`, `TimeSlicesConstraintsSolver.java`,
`AbstractMusicalElement.java`, `AbstractTimedMusicalElement.java`,
`AbstractTimelessMusicalElement.java`, `BarElement.java`, `ClefElement.java`,
`KeySignatureElement.java`, `MultiBarRestEndElement.java`,
`MultiBarRestStartElement.java`, `PositionedMusicalElement.java`,
`TimeSignatureElement.java`, `ScoreLayout.java`, `TimeSlice.java`,
`MainFrame.java`, `NoteEditorBuider.java`, `ThemeColor.java` (new),
`HelpMenu.java`, `ToolsMenu.java`, `gui/options/*` (new package, 8 files),
`SoundingElement.java`, `NwcModelBuilder.java`, `pom.xml`.

### Implemented (user confirmed) — last unguarded loop closed

Added the same iteration cap (200, `LOGGER.warn` on bail-out) to
`ScoreLayout`'s `timeSlicesSolver` loop, matching the other two loops
(`musicalEventsSolver` here, and `PositionedMusicalElementConstraintsSolver`
in `PositionedMusicalElement.refreshLayout()`, both already guarded). All
three of the layout engine's originally-unbounded fixpoint loops (flagged
back at the very start of the beam-rendering investigation) are now capped.

Patch: `timeslices-iteration-cap.patch` (`ScoreLayout.java` only).

On the `Color:` parsing question raised last round: user notes NWC's own
color scheme isn't internally coherent, so the current `getBigDecimal()`
handling is a reasonable pragmatic choice rather than a bug to chase further.

---

## 2026-07-06 — Real-world multi-staff file hits the flagged soft-constraint bug

User uploaded `sol-score.nwctxt`, a real 5-staff piano piece (Right/Left
Hand + secondary voices + Pedal, grand-staff-grouped via
`WithNextStaff:Brace,ConnectBars,Layer`). It hit the newly-added
`timeSlicesSolver` iteration cap (`BAILING OUT after 200 iterations`) —
the safety net worked as intended (no freeze), but the underlying
oscillation needed a real fix.

### Root cause: the non-monotone soft constraint, flagged early this session, never revisited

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

### Implemented (user confirmed)

Made the soft constraint non-shrinking too — same monotone rule as the hard
constraint (`Math.max`, only ever grow). Removed the `allowShrink` parameter
from `setNextSlicePosition()` entirely; both call sites now use the single,
always-grow version. Guarantees convergence. Tradeoff: in some edge cases
spacing may end up slightly more generous than the original "shrink when
possible" logic intended — acceptable given a hang is a hard failure and
loose spacing is cosmetic, matching the "usable over pixel-perfect" priority.

Patch: `soft-constraint-monotone-fix.patch`
(`TimeSlicesConstraintLayout.java` only).

### Fix didn't resolve it — need to know which loop is actually oscillating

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

### Confirmed: musicalEventsSolver, not timeSlicesSolver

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

### Implemented (user confirmed, robust fix + performance improvement)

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

### Decisions made so far (continued)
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

## 2026-07-11 — Housekeeping: two open items closed

### boundaryTop + 4 anchor confirmed correct
User confirmed the `boundaryTop + 4` anchor in
`StaffEditor.drawContent()` (last flagged as "still unconfirmed against NWC"
in the 2026-07-03 staff-boundary-center-reference round) is correct — no
further visual tuning needed. Item closed.

### refreshLayout() iteration-cap bug — user already fixed
`PositionedMusicalElement.refreshLayout()`'s loop guard
`int i = 100; while (solver.solve() && i > 0) { i--; } ... if (i < 0)`
could never fire its warn-on-bail-out branch: with `i--` inside a
`i > 0` loop, `i` bottoms out at `0`, never below it, so the
`LOGGER.warn("Too many changes")` was unreachable dead code. User fixed
this directly; no further action needed from this session.

---

## 2026-07-11 — Chords not beaming correctly (root cause: parser never read their Opts)

### Symptom
User reported (comparing against real NWC): "more problems with beams.
Sometimes they are not properly strung together. Some have flags and go
the other way." Confined to passages containing **chords** — single-note
beam groups render correctly.

### Wrong first hypothesis (corrected by user)
I initially guessed that NWC leaves middle beam notes unmarked, so
`NoteEditorBuider` skipped them. User corrected: a bare valueless `Beam`
in `Opts` (e.g. `Opts:Stem=Up,Beam`) means "Middle" — already handled by
`NwcModelBuilder.parseNoteOptions` at the `NwcTextString` `"Beam"` branch
(sets `BeamPosition.MIDDLE`). All beam notes *do* carry a `BeamPosition`.
That theory was wrong.

### Root cause
`NwcModelBuilder.parseChord()` never called `parseNoteOptions()`. Every
`Opts:` field on a chord line — `Beam`, `Stem`, `StemLength`, `Slur`,
`Tie`, `XNoteSpace`, `Muted` — was silently dropped. So a `|Chord|` with
`Opts:Stem=Up,Beam=First` parsed as a chord with no beam position and an
AUTO stem direction: it never entered a beam group, fell through to
individual flagged-note rendering, and picked its own per-note stem
direction — exactly "has flags and goes the other way."

Confirmed by comparing `parseNote` vs `parseChord`:
```
parseNote:  parsePosition → parseNoteOptions → parseVisibility(false)
parseChord: parsePosition → parsePosition(Pos2) → parseVisibility(true)  ← no parseNoteOptions!
```

Two more bugs found adjacent to the fix while reading the same code:

1. **`parseChord` double-parsed `Pos`.** It called
   `parseVisibility(chord, element)` (the one-arg overload, which defaults
   to `parsePosition=true`), re-parsing `Pos` into the chord a second time
   and corrupting the positions list. `parseNote` correctly uses the
   `false` overload. Fixed: `parseVisibility(chord, element, false)`.

2. **`parsePosition` had `index++` outside the for loop**, so every
   comma-separated position in a multi-position value (e.g. `Pos:-2,5`)
   inserted at index 0, reversing their order. Pre-existing (affects
   notes too, but a single position never exposed it). Fixed by moving
   `index++` inside the loop body.

### Why the drawing side needed no change
`PositionedMusicalElement` was already designed for multiple noteheads —
`items` is a list, `itemsUp`/`itemsDown` partition it, `minYup`/`maxYup`
/`minYdown`/`maxYdown` compute stem bounds across all items, and beam
accumulation is at the element (not per-item) level. A single note is
just the N=1 case. Once `visitChord` feeds it all the chord's noteheads,
the existing draw chain (`draw` → `drawStem` → beam flush) handles the
rest. The previous `visitChord` had a `// TODO For now, just display the
first note` — it created exactly one `NoteHeadItem` from
`chord.getPosition(0)` and dropped the rest.

### Implemented (user confirmed to proceed)

1. **`NwcModelBuilder.parseChord()`** — added `parseNoteOptions(element,
   chord)` between the position parsing and `parseVisibility`, and
   changed `parseVisibility(chord, element)` → `parseVisibility(chord,
   element, false)`. `Chord extends SoundingElement`, so
   `parseNoteOptions` accepts it directly.

2. **`NwcModelBuilder.parsePosition()`** — moved `index++` inside the
   for loop so multi-position values assign correct indices.

3. **`VisibleElement`** — added `getPositionCount()` (the number of
   positions/noteheads), needed by `visitChord` and the new
   `furthestPosition` helper.

4. **`NoteEditorBuider.visitChord()`** — removed the `// TODO` and the
   single-notehead fallback; now iterates `chord.getPositionCount()`
   creating one `NoteHeadItem` per position (position, accidental,
   courtesy-accidental all per-notehead). The AUTO stem-direction
   fallback now uses `furthestPosition(chord)` instead of
   `chord.getPosition(0)`, so a chord's most extreme notehead decides
   its stem direction (standard "furthest note wins" convention) —
   matching what `resolveBeamGroupStemDirection` already does for beam
   groups, now extended to the per-chord fallback too.

5. **`NoteEditorBuider.resolveBeamGroupStemDirection()`** — extracted
   the per-element "furthest notehead from the middle line" logic into a
   static `furthestPosition(SoundingElement)` helper (iterates all
   positions, not just index 0), and call it both here and in
   `visitChord`'s AUTO path. This means a chord inside a beam group now
   contributes its true most-extreme notehead to the group's shared
   direction decision, not just its first notehead.

Files touched: `NwcModelBuilder.java`, `VisibleElement.java`,
`NoteEditorBuider.java`.

### Known limitations (not addressed now)
- Adjacent noteheads a second apart (e.g. positions -2 and -3) should be
  horizontally offset per standard engraving ("voicing"); currently
  they'd overlap. No such case in the test file.
- Two-voice chords (`Pos2`/`Dur2`) are not handled by `visitChord` — it
  only reads `Pos` (the first voice). Not present in the test file.

---

## 2026-07-12 — Chord notehead & accidental placement

### Scope (confirmed with user)
Reference: **standard engraving** (Gould-style conventions, not NWC
parity). Priority: **usable over pixel-perfect** (consistent with
earlier rounds). All four placement bugs in scope; ledger lines folded
in (see below).

### Root cause
Chord placement is computed **per-notehead independently**, but the four
problems are inherently *coordinated* across noteheads — no per-item
computation can solve them:

- `NoteHeadItem.position` (notehead X offset) is **never set** → always
  0 → all noteheads stacked at one X. (The "Known limitations" item
  above.)
- `accidentalOffset` is set per-notehead to *its own* accidental width
  (`PositionedMusicalElementConstraintAccidental`) → noteheads with and
  without accidentals misalign within a chord.
- No accidental **stacking**: colliding accidentals (≤ a third apart)
  overlap at the same X.
- `stemUpX`/`stemDownX` read from `items.get(0)` only
  (`PositionedMusicalElementConstraintsSolver:82-83,94-95`) → wrong once
  noteheads split sides.

### Ledger lines (folded in, found during design)
`NoteHeadItem.draw()` draws a `legerLine` glyph per notehead at the
*unadjusted* `posx = x`. Three issues:

1. **X tracking breaks under the new data model** — once `position`
   shifts a notehead, the ledger would detach. Mandatory to fix.
2. **No span across split noteheads** — a chord with a second draws two
   broken short ledgers instead of one continuous line.
3. **Size is glyph-fixed** — the `legerLine` glyph width is whatever
   Bravura ships, unrelated to the actual notehead width. Standard
   engraving: a ledger extends ~half a notehead-width beyond the
   notehead on each side. (The Y math, `pos+3`/`pos+5`, is correct.)

### Decision: one deterministic chord-layout pass (Approach B)
The placement problems are coordinated-by-nature, and an iterative
solver risks the oscillation/hang class that bit this codebase earlier
(the accidental constraint currently converges trivially in 1 pass only
because it's independent; coordinating across items while staying
monotone is fiddly). Decision: a **single deterministic pass** that sees
the whole chord at once. Stem-direction partitioning stays in the
solver; the per-item accidental constraint is removed.

### Data model change (`NoteHeadItem`)
Keep the two existing fields, **redefine their semantics** (contained to
this class):

| field | old meaning | new meaning |
|---|---|---|
| `position` | unused (always 0) | **notehead X** — absolute offset from the element's `x` (includes voicing side + shared accidental space) |
| `accidentalOffset` | gap to accidental (shifts notehead right) | **accidental X** — absolute offset from `x` where the accidental glyph is drawn (per notehead; meaningful only if `hasAccidental`) |

Invariant: `accidentalOffset + accidentalWidth <= position`.

Update in `NoteHeadItem`: `draw()` (notehead at `x + position`,
accidental at `x + accidentalOffset`, no ledger — moved out),
`getWidth()`, `getStemPositionX()`, `getNotePositionX()`.
`AbstractPositionedMusicalItem.drawExtraGlyphs` already uses `position`
— now correct.

### The deterministic layout (new `ChordLayout`, one-shot)
Runs after stem-direction partitioning, **per stem side**
(`itemsUp` / `itemsDown`), in 4 steps:

**1. Voicing (seconds).** Sort the side's noteheads by pitch. Group runs
where consecutive `|ΔPos| == 1` (a second). Within a group, **alternate
sides**, the lowest placed **opposite the stem** — i.e. the **upper
note of a second sits on the stem side** (standard engraving / Gould;
confirmed with user). Net offsets within a 2-note second group:
- Stem up (stem on right): lower at `0`, upper at `+noteheadW`.
- Stem down (stem on left): lower at `+noteheadW`, upper at `0`.
- Clusters of 3+ alternate L-R-L-R continuing the pattern.
- Isolated notes (≥ a third from neighbors): offset `0`.

**2. Accidental stacking.** Of the side's noteheads, take those with
accidentals, sorted bottom-up. Walk upward; when one is within
`≤ ACCIDENTAL_COLLIDE_THRESHOLD` position-steps (a third or less,
default `2`) of the previous, push it one **column further left**;
otherwise reset to column 0. `maxCol` = deepest column reached. Column
width = `max(accidentalWidth) + zoom/10` (uniform; right-edge-aligned
glyphs within a column).

**3. Per-notehead assignment.**
- `sideAccSpace = (maxCol+1) * colWidth` if any accidentals on the
  side, else `0`.
- Each notehead: `position = voicingOffset + sideAccSpace`.
- Each accidental: right edge aligned at
  `noteheadLeftEdge − zoom/10 − column * colWidth`;
  `accidentalOffset = thatRightEdge − thisAccidentalWidth`.

→ All noteheads on a side share `sideAccSpace` → **vertically
aligned**; colliding accidentals **step left**.

**4. Stem X (from all laid-out noteheads, not `items.get(0)`):**
- `stemUpX   = max(position + noteheadW)` over `itemsUp`
- `stemDownX = min(position)` over `itemsDown`

### Ledger lines — moved to element level, drawn as rectangles
`PositionedMusicalElement.draw()` computes, for the whole chord, the
ledger Y values needed (union of every notehead with `|Pos| > 4`, even
Y's only: `-6,-8,...` below, `6,8,...` above). For each ledger Y, one
filled **rectangle** spanning the **union of the laid-out notehead X's**
(`min(position)` to `max(position + noteheadW)`) plus an **extension**
of `noteheadW / 2` on each side, thickness from the
`legerLineThickness` engraving default (`0.16` fallback — matches the
existing `stemThickness`/`beamThickness` convention). Same idiom as the
filled rectangles already used for stems/beams.

Noteheads no longer draw their own ledgers
(`AbstractPositionedMusicalItem.ledgerLineGlyphs` / the per-item loop in
`NoteHeadItem.draw()` removed).

### File changes
1. **`NoteHeadItem.java`** — field semantics + `draw`/`getWidth`/
   `getStemPositionX`/`getNotePositionX` formulas; ledger loop removed.
2. **`AbstractPositionedMusicalItem.java`** — remove
   `ledgerLineGlyphs` (no longer drawn per-item).
3. **`ChordLayout.java`** (new, `editor/element` package) — the
   algorithm above. Takes partitioned items + zoom; sets each item's
   `position`/`accidentalOffset`, returns `stemUpX`/`stemDownX`.
4. **`PositionedMusicalElementConstraintsSolver.java`** — keep
   partitioning (detector/dispatcher); after partition, call
   `ChordLayout`; compute `stemUpX`/`stemDownX` from all items.
   `solve()` returns `false` (no iteration).
5. **Delete** `PositionedMusicalElementConstraintAccidental.java`.
6. **`PositionedMusicalElement.refreshLayout()`** — `while(solver.solve())`
   loop exits immediately; left structurally (harmless).
7. **`PositionedMusicalElement.draw()`** — add the element-level ledger
   rectangle pass before/after drawing items.

### Single-note preservation
N=1: no seconds, no stacking →
`sideAccSpace = hasAccidental ? accWidth + gap : 0`,
`position = sideAccSpace` — matches today's `accidentalOffset` exactly;
`stemUpX = position + noteheadW`, `stemDownX = position` — identical to
current. No regression for the `visitNote` path. Ledger: one rectangle
per ledger Y, spanning `position` to `position + noteheadW + extension`
— visually equivalent to the single `legerLine` glyph, sized to the
notehead.

### Tunable constants (defaults, "usable over perfect")
- `VOICING_SECOND_THRESHOLD = 1` (certain: `|ΔPos| == 1`)
- `ACCIDENTAL_COLLIDE_THRESHOLD = 2` (a third or less → offset; tunable)
- `baseGap = zoom/10` (matches existing convention)
- `ledgerExtension = noteheadW / 2` (half a notehead each side)
- `legerLineThickness` default `0.16` (matches stem/beam convention)

### Out of scope
Two-voice chords (`Pos2`/`Dur2`), cross-staff accidental collisions,
pixel tuning against NWC, `RestItem` ledger handling (rests use a
different path — `RestItem.draw()` lines 77-87 — unchanged).

### Implemented (plan: docs/superpowers/plans/2026-07-12-chord-placement.md)
All four scope items + ledger lines, per the design above. Files touched:
`NoteHeadItem.java` (field semantics, `getNoteheadWidth`, ledger loop
removed), `AbstractPositionedMusicalItem.java` (`ledgerLineGlyphs`
removed), `ChordLayout.java` (new), `PositionedMusicalElementConstraintsSolver.java`
(deterministic layout, `solve()` no-op, stem-X from all items),
`PositionedMusicalElementConstraintAccidental.java` (deleted),
`PositionedMusicalElement.java` (element-level ledger rectangles),
`RestItem.java` (own `ledgerLineGlyphs` field). New tests:
`TestNoteHeadItem`, `TestChordLayout`,
`TestPositionedMusicalElementConstraintsSolver`.

Awaiting visual confirmation against a chord-containing test file before
closing.

---

## 2026-08-10 — Better accidental computation: avoid noteheads

### Problem
The previous ChordLayout implementation (2026-07-12) had a limitation: when
accidentals appeared on notes that were a second apart (voicing threshold),
the noteheads could collide with their accidentals. The static API also made
it difficult to propagate extra note spacing from the parser through to the GUI.

### Decision
Refactored `ChordLayout` from a static utility method to an instance-based API
that returns both stem position and side accidental space. This allows:

1. **Pre-setting positions before accidental computation** — notehead positions
   are established first (step 1: voicing), then used to compute accidental
   offsets (steps 2-3), preventing notehead/accidental collisions.

2. **Voicing alternation detection** — when a run of seconds triggers alternating
   placement (L-R-L-R pattern), the stem X is adjusted by subtracting one
   notehead width to account for the alternating offset pattern.

3. **Extra note space propagation** — the `extraNoteSpace` value from the parser
   (already propagated to `PositionedMusicalElement` in 3eddb8c) is now passed
   through `PositionedMusicalElementConstraintsSolver` and used to compute a
   `solverExtraNoteSpace` that offsets all drawing operations in
   `PositionedMusicalElement`.

4. **Accidental column computation improvement** — `computeAccidentalColumns` now
   accepts `colWidth` and `zoom` parameters, and handles the case where notes
   with accidentals are a second apart by accounting for the notehead X spacing
   in the column calculation.

### API Change
```java
// Before (static method):
double stemX = ChordLayout.layout(items, noteheadWidth, zoom, up);

// After (instance with getters):
ChordLayout layout = new ChordLayout(items, noteheadWidth, zoom, up);
double stemX = layout.getStemX();
double sideAccSpace = layout.getSideAccSpace();
```

### New fields in ChordLayout
- `private final double stemX` — cached result, stem X position
- `private final double sideAccSpace` — cached result, side accidental space

### New fields in PositionedMusicalElementConstraintsSolver
- `private final double extraNoteSpace` — from parser, used to compute solver extra space

### New fields in PositionedMusicalElement
- `private double solverStemUpX` — renamed from `stemUpX`
- `private double solverStemDownX` — renamed from `stemDownX`
- `private double solverExtraNoteSpace` — extra space computed by the solver

All drawing in `PositionedMusicalElement` (ledgers, noteheads, stems, rests,
debug text) is now offset by `solverExtraNoteSpace`, ensuring consistent
spacing across the entire chord.

### Test updates
`TestChordLayout.java` updated to use the new instance-based API:
- Changed all `ChordLayout.layout(...)` calls to `new ChordLayout(..., true/false)`
- Updated assertions for `testStemXFromAllItemsStemUp` — stem X now accounts
  for the alternating voicing adjustment (subtracts noteheadWidth when
  alternation occurred)
- Added `getStemX()` calls to retrieve results from the layout instance

### Files changed
- `ChordLayout.java` — refactored to instance-based API with improved accidental
  column computation and voicing alternation detection
- `PositionedMusicalElementConstraintsSolver.java` — updated to use new API
  and compute extra note space
- `PositionedMusicalElement.java` — updated field names, propagate extra note
  space to all drawing operations
- `TestChordLayout.java` — updated to use new API and adjust expectations


---

## 2026-08-29 — Key-signature cancel naturals fix

### Root cause
`KeySignatureElement.recomputeSignature()` emitted a natural for every letter that was **not** accidental in the previous key, ignoring the new key entirely. C min (Bb/Eb/Ab) → Bb maj (Bb/Eb) produced 11 naturals + 2 flats instead of 1 natural + 2 flats.

### Fix
Extracted `computeSignatureGlyphs(current, previous, clefType)` as a pure static method. Cancel logic: natural only if previous had FLAT/SHARP **and** current does not have that same accidental. New-signature loops unchanged. `getPreferredWidth` returns 0 for empty list.

### Files changed
- `KeySignatureElement.java` — new static method, updated `recomputeSignature()`, empty-list width guard
- `TestKeySignatureElement.java` (new) — 10 tests covering all cases

### Verification
All 36 tests pass (10 new + 26 existing). Manual check on `sol-score.nwctxt` bar 41 Right Hand: one Ab natural then Bb+Eb flats (was 11 naturals + 2 flats). Same fix applies to all later key changes on all staves.


---

## 2026-08-29 — Performance Optimization Plan (partial)

### Scope
Caching `computeMaxWidth`/`computeMinWidth` in `TimeSlice`, optimizing constraint creation in `MusicalEventsConstraintsSolver`, and general solver optimizations.

### Status
Design documented; implementation deferred — no performance bottleneck reported yet. Key insight: `TimeSlice.computeMaxWidth()` recalculates every call; caching with invalidation on layout change would reduce repeated work.

### Files touched (design only)
- `ScoreLayout.java`, `TimeSlice.java`, `MusicalEventsConstraintsSolver.java` — no changes applied yet.

---

## 2026-08-29 — Optical-center whole noteheads

### Problem
Whole noteheads (`noteheadWhole`) are wider than black/half heads in Bravura. `ChordLayout` left-aligns every head using a single `noteheadWidth`. A whole next to a quarter in the same chord or layered staff looks right-shifted.

### Root cause
`PositionedMusicalElementConstraintsSolver` used the first `NoteHeadItem`'s glyph width for `noteheadWidthOf`, making whole heads sit further right than adjacent quarter heads when `GroupPosition` aligns their event left edges.

### Fix
- `NoteHeadItem.getReferenceNoteheadWidth(zoom)` → always Bravura `noteheadHalfFilled` width.
- `PositionedMusicalElementConstraintsSolver` passes reference width to `ChordLayout`, not first-head width.
- `ChordLayout`: after voicing + accidental space, WHOLE-only shift: `position += (referenceWidth - getNoteheadWidth(zoom)) / 2`. Stem X computed only from stemmed heads.
- All-whole chords get the same optical shift; accidentals stay on the column, not the oval.

### Files changed
- `NoteHeadItem.java` — `getReferenceNoteheadWidth`, `hasStem()` unchanged
- `PositionedMusicalElementConstraintsSolver.java` — reference width, stem X from all items
- `ChordLayout.java` — optical shift, stemless skip
- `TestChordLayout.java` — whole/mixed cases

### Verification
All 36 tests pass. Manual: layered whole over quarter at same beat → ovals centered.

---

## 2026-08-29 — Beam clearance for interior octave chords

### Problem
Beam drawn through interior chord's outer notehead (sol-score bars 36, 40). Stem-up 8ths: first/last tip at staff pos 5, interior chord (5+12) tip at pos 12. `straightenBeamPositions` set all tips to first's tip (pos 12) — beam sat through the octave head.

### Root cause
`straightenBeamPositions` computed slope from first/last, then set every tip to `first.posy1 + slope·dx`. Interior extremes were ignored — beam cleared only the first/last note, not the tallest interior chord.

### Fix
After slope computation and cap, compute **envelope intercept**: up = `min(posy1 − slope·(x−x0))` across all notes; down = `max(posy0 − slope·(x−x0))`. Assign adjusted Y from that line. Slope unchanged; only lengthens stems, never pulls beam into heads.

### Files changed
- `PositionedMusicalElement.java` — `BeamPosition` + static `straightenBeamPositions` package-private; envelope after slope cap
- `TestBeamStraighter.java` — 9 tests covering interior octave, sloped groups, slope cap, empty, uniform

### Verification
All 36 tests pass. Manual: bars 36, 40 → beam above Pos:12 heads, stems lengthened on Pos:5 notes.

---

## 2026-08-29 — Key-signature cancel naturals fix

### Root cause
`KeySignatureElement.recomputeSignature()` emitted a natural for every letter that was **not** accidental in the previous key, ignoring the new key entirely. C min (Bb/Eb/Ab) → Bb maj (Bb/Eb) produced 11 naturals + 2 flats instead of 1 natural + 2 flats.

### Fix
Extracted `computeSignatureGlyphs(current, previous, clefType)` as a pure static method. Cancel logic: natural only if previous had FLAT/SHARP **and** current does not have that same accidental. New-signature loops unchanged. `getPreferredWidth` returns 0 for empty list.

### Files changed
- `KeySignatureElement.java` — new static method, updated `recomputeSignature()`, empty-list width guard
- `TestKeySignatureElement.java` (new) — 10 tests covering all cases

### Verification
All 36 tests pass. Manual: sol-score bar 41 Right Hand → one Ab natural then Bb+Eb flats (was 11 naturals + 2 flats).

---

## 2026-08-31 — Drawing performance: dirty-rect + clip (no full-score bitmap)

### Problem
Playback (`ScorePlayer.Listener.onEvent` → `ScoreEditor.playingAt`) mutated highlight state on the **player thread** and did `SwingUtilities.invokeLater(this::repaint)` on **every MIDI timestamp**. `paintComponent` redrew **every** staff background, **all** Bravura `staff5LinesWide` tiles across the full staff width, and **every** element on every staff — ignoring the `Graphics` clip except for the initial `fillRect`. Scrolling painted off-screen content. Playback recolored only a few notes per tick but repainted everything.

### Design decisions
| Decision | Choice | Why |
|---|---|---|
| Cache strategy | **None.** Dirty-rect + clip. | Playback recolors notes in place; a static bitmap requires punching and re-compositing beams. Swing already double-buffers. |
| Playback updates | Coalesce on EDT; `repaint(unionRect)` only if any highlight actually flipped | MIDI timestamps include CC/tempo with **no** visual change — today's full `repaint()` is wasted. One `invokeLater` per burst; no extra 16 ms timer. |
| Threading | All `playAt` / `playingElements` / dirty-union / `stopPlaying` on the **EDT** | Today `playingAt` and `onFinished` run on `PlayerLoop`'s thread — races with `paintComponent`. |
| Staff lines | Keep Bravura `staff5LinesWide` glyphs; **tile only inside clip** (± one tile for overlap) | Cheap once clipped. |
| Beam / tuplet | If clip intersects a group's X-span, **draw every member** of that group | Flush requires all members this paint. |
| Spanning glyphs | `MusicalEvent.getDrawMaxX(zoom)` default = `position + preferredWidth`; override on `MultiBarRestStartElement` to `end.position + end.preferredWidth` | One special case; avoids `instanceof` in the paint loop and missing the H-bar. |
| Stop button | `PlayPauseButton.onStop` and `onFinished` both call `editor.stopPlaying()` on the EDT | Pre-existing gap: user Stop never cleared highlights. |

### Architecture
**Player thread → EDT marshalling:** `ConcurrentLinkedQueue<Long> pendingPlayTimes` + `AtomicBoolean playFlushScheduled`. `onEvent` enqueues time, CAS-schedules one `invokeLater` for `flushPlaying()`. `flushPlaying()` drains all times, applies highlights, unions dirty rects, `repaint(union)`. Re-schedules if more times arrived during flush.

**Clip culling** (`StaffEditor.drawContent`): walk elements in order; skip if span right of clip; break if past clip; force-draw whole beam/tuplet group if group span intersects clip. `drawStaff` tiles only within clip X-range.

**PlayHighlight.java** (new): pure geometry helper — `elementNeeded`, `staffLineTileRange`, `unionSpan`, `paddedRect`. No Swing/font deps.

### Files changed
- `MusicalEvent.java` — default `getDrawMaxX(zoom)` = `getPosition() + getPreferredWidth(zoom)`
- `MultiBarRestStartElement.java` — override `getDrawMaxX` using `endElement.getPosition() + endElement.getPreferredWidth(zoom)`
- `PlayHighlight.java` (new) — geometry helper for clip culling and dirty-rect computation
- `StaffEditor.java` — `applyPlayingAt` (EDT-only, returns dirty union); `stopPlaying` clears `playingElements`; `drawContent`/`drawStaff` honor clip
- `ScoreEditor.java` — `paintComponent` Y-cull; `flushPlaying` EDT marshal; `stopPlaying` EDT-safe; `PlayPauseButton.onStop`/`onFinished` wired to `editor.stopPlaying()`
- `StaffHeader.java` — bar ticks/numbers culled to clip X
- `PlayPauseButton.java` — `onStop` calls `editor.stopPlaying()`; `onFinished` marshals to EDT without `doClick`
- `TestPlayHighlight.java` (new) — flip detection, rect union, beam expansion, stop-playing
- `TestStaffClipCulling.java` (new) — needed/break, staff-line tile range, multi-bar `getDrawMaxX` math

### Unchanged
Layout (`ScoreLayout`, solvers, `TimeSlice`), `ChordLayout`, `MusicalElementsGroup` (no new methods — `PlayHighlight` uses existing public API), `PlayerLoop`/`PlayerImpl`.

### Verification
All 60 tests pass (2 new test classes + 58 existing). Manual: `sol-score.nwctxt` playback highlights only sounding notes; user Stop clears highlights; scrolling does not leave stale play color outside viewport; multi-bar rest H-bar visible when scrolled to its middle.


## 2026-09-01 — Clef/key lookup cache

### Problem
`StaffEditor.currentClefKeyAt()` linearly walked every staff element and drawable child for every sticky-reminder paint and playback auto-scroll lookup.

### Fix
- Added a lazy, staff-local cache of sorted `double[]` change positions and matching running `CurrentClefKey[]` snapshots.
- Builds snapshots in original encounter order (including `getElementsToDraw()`), using a `TreeMap` only to publish sorted unique positions; a later event at the same X replaces that snapshot after preserving both running clef and key state.
- Uses `Arrays.binarySearch()` to return the exact or preceding snapshot; empty and before-first lookups return `(null, null)`.
- Invalidates on staff element add/remove and at every `ScoreLayout.solve()` completion path, including the empty layout path, so position changes rebuild lazily.
- `invalidateClefKeyCache()` is public rather than package-private because `ScoreLayout` is in the distinct `gui.editor.layout` package; Java subpackages do not share package-private access.

### Verification
`TestStaffReminder` passes (32 tests), including empty, boundary, floor, duplicate-position merge, independent clef/key persistence, rebuild, and linear-scan parity cases. Full project tests pass (127 tests). Project build passes with the two pre-existing unused-local warnings in `MusicFont.java`.

---

## 2026-09-02 — Doc fix: stale `net.cadrian.macchiato` package references

### Problem
`ARCHITECTURE.md`, `AGENTS.md`, and `gap_analysis.md` still referenced the pre-rename Java package `net.cadrian.macchiato.*` (no `gui`) for Macchiato-gui source. Commit `43853aa` ("Renamed Macchiato-gui parent package to avoid conflicts with Macchiato", 2026-08-29) moved the real package to `net.cadrian.macchiatogui.*`. Verified on disk: 160 files under `.../net/cadrian/macchiatogui/`, 0 under the old path.

### Fix
- `ARCHITECTURE.md`: package-tree header and the `exec:java -Dexec.mainClass=...` command now say `net.cadrian.macchiatogui`. Left the Maven `<groupId>net.cadrian.macchiato</groupId>` line untouched — the Maven artifact coordinates were never renamed, only the Java package.
- `AGENTS.md`: main-entry path and the two `src/.../net/cadrian/macchiato*/` rows in the Quick Reference table updated to `macchiatogui`.
- `gap_analysis.md`: four `file://` links to `NoteEditorBuider.java`, `ChordLayout.java`, `Chord.java`, `NoteHeadItem.java`, `ScoreEditor.java`, `StaffEditor.java` updated to the `macchiatogui` package **and** the correct absolute path prefix (`/home/cadrian/Workspace/Dev/Macchiato/macchiato/...`; the old links pointed at a non-existent `/home/cadrian/Workspace/Macchiato/...` without the `Dev` segment).

### Explicitly left unchanged (correct as-is, not stale)
- `docs/superpowers/plans/2026-07-12-chord-placement.md` and all `Macchiato-gui/peon-plan/overview-done-*.md` / `plan-request.md` files: dated historical plan records authored before the rename — they accurately describe the package layout at the time and should not be rewritten retroactively.
- This file (`design.md`) itself, lines 195–197 (thread-dump excerpt from the 2026-07-02 investigation): a literal quote of a captured stack trace predating the rename; rewriting it would misrepresent the evidence.
- The Maven `groupId` in `ARCHITECTURE.md` / `pom.xml` (`net.cadrian.macchiato`): unrelated to the Java package rename, still correct.

### Verification
`grep -rn "net\.cadrian\.macchiato\b" --include="*.md"` across the repo shows only: the intentionally-historical files above, the Maven groupId lines, and the newly-authored root `macchiato/AGENTS.md` (which documents this exact history and correctly uses the bare `net.cadrian.macchiato` package only when referring to the separate `Macchiato/` MIDI-filter project or narrating the stale-doc history). No live Macchiato-gui doc left pointing at the wrong package.
---

## 2026-09-02 — Slurs and ties: rendering + MIDI playback

### Problem
Slurs and ties were fully parsed (`NwcModelBuilder.parseNoteOptions`: `Opts:Slur=...`/`Opts:Tie=...` → `SlurDirection`/`TieDirection`; per-pitch `^` markers → `SoundingElement.setTie(index, true)`, chords' second stem → `Chord.setTie2`) but were dead ends: the GUI builder never read them, nothing drew arcs, and the MIDI player played every note at full written duration.

### Model
- `SoundingElement`: new `boolean slur` / `boolean tie` presence flags (the existing `SlurDirection`/`TieDirection` fields could not distinguish "AUTO" from "absent"). Parser sets them in the `Opts` `Slur`/`Tie` cases.

### Rendering
- New `gui/editor/element/SlurTieArc.java`: one arc between a source element and the next sounding element. Holds type (SLUR/TIE), forced direction, the source's effective stem direction (null for whole notes), the source's furthest staff position, and the tied staff positions (null = all positions, for `Opts:Tie`).
- `NoteEditorBuider` links arcs while visiting staves: a source note/chord carrying a slur or tie gets an outgoing arc, the next sounding element gets the matching incoming arc. Rests and multi-rest bars break the chain (no slur/tie across a rest). Non-sounding elements (bars, clefs) do not.
- `PositionedMusicalElement.draw` now ends with `drawSlurTies`: the source element registers its notehead anchors in the `ScoreDrawContext` (same deferred-draw mechanism as beams), the target element retrieves them and draws the curves. If the source was culled from the current draw pass, the arc is skipped (same fragility as beams under clip culling — accepted for v1).
- Direction rules (Gould, *Behind Bars*): forced direction always wins; otherwise the arc is on the side opposite the effective stem (beamed groups use the group stem direction, so the arc lands outside the beam); stemless notes (wholes) use the pitch rule — at/above the middle line → arc below, below → above. Logic lives in the testable `SlurTieArc.computeAbove`.
- Geometry: quadratic Bézier (`QuadCurve2D`), stroked with `slurThickness` × pixels-per-staff-space. Ties are flatter (height 0.5 staff space) than slurs (1.0). Endpoints are inset a quarter notehead width from the notehead centers, offset 0.75 staff space toward the arc side. Slurs anchor at the extreme notehead toward the arc side; per-pitch ties pair noteheads of equal staff position; when every source notehead ties to a matching target notehead, a single arc spans the outer noteheads.

### MIDI playback (`ScorePlayerVisitor`)
- NWC semantics implemented (user-confirmed): standard notes play at **3/4 of their written value** (was: full duration for `|Note|`, a fixed thirty-secondth gap for `|Chord|` — both replaced by the 3/4 rule); notes carrying a slur play at **full value** (the chain-ending note is unslurred, hence shortened); the last note of a slur group therefore plays 3/4.
- Ties merge: a tied pitch emits one note-on and one note-off at the merged chain end (no re-trigger). Per pitch, keyed by MIDI note, so chord partial ties work. Tie chains broken by an element that doesn't contain the pitch (rest, different pitch) end at the source's own end (`finalizeOrphanTies`, called after each sounding element with the element's start time). Chains still open at staff end are closed by `finalizeTies()`, called by `PlayerSequencerImpl` after each staff loop.

### Files changed
- `nwc/model/SoundingElement.java` (slur/tie flags)
- `nwc/parser/NwcModelBuilder.java` (set the flags)
- `gui/editor/element/SlurTieArc.java` (new)
- `gui/editor/element/PositionedMusicalElement.java` (anchor computation + arc drawing)
- `gui/editor/NoteEditorBuider.java` (arc linking, chain resets)
- `midi/player/ScorePlayerVisitor.java` (3/4 rule, slur full value, tie merging)
- `midi/player/PlayerSequencerImpl.java` (`finalizeTies` per staff)
- Tests: `gui/editor/element/TestSlurTieArc.java` (direction rules), `midi/player/TestScorePlayerVisitor.java` (3/4 duration, slur full value, tie merge, broken tie)

### Known limitations / future work
- Arcs skipped when the source element is outside the paint clip (inherited from the beam deferred-draw mechanism).
- No collision avoidance yet (articulations, dots, ledger lines); no cross-system tie stubs; slur curve is a single quadratic Bézier, not a cubic with thickness variation.
- Muted notes still don't advance the timestamp in the player (pre-existing behavior, unchanged).

### Verification
`mvn -pl Macchiato-gui test`: 134 tests, 0 failures (4 new player tests, 3 new direction-rule tests).

### Follow-up (same day): tapered arcs instead of stroked curves
First version drew the arc as a `BasicStroke` of `slurThickness` (fallback 0.5 staff space) — uniformly far too thick. Fixed by reading the real Bravura metrics (`bravura_metadata.json`: `slurMidpointThickness` 0.22, `slurEndpointThickness` 0.1 staff spaces) and drawing a filled tapered shape: two quadratic curves sharing their endpoints (outer apex = height + thickness/2, inner apex = height − thickness/2), pinched at the ends, thickest at the middle — the way engraved fonts and LilyPond render slurs. Verified: `mvn -pl Macchiato-gui test` => 134 tests, 0 failures.

### Follow-up 2 (same day): slurs invisible on real files — two fixes
User reported no slur on `halloween2023-d01.nwctxt`. Root causes:

1. **Real NWC writes slurs in the `Dur:` field, not `Opts:`** — `|Note|Dur:16th,Slur|Pos:3`. The parser routed that to `Articulation.SLUR`, which nothing consumed (articulations are currently dead model data). `parseDurationSpecials` now sets `SoundingElement.setSlur(true)` for `Articulation.SLUR` instead of adding it to the (unused) articulation set. `Opts:Slur=...` still works and only carries the forced direction.

2. **Chained slurs would stack arcs** — that file has long runs of consecutive slurred 16ths; per-pair arcs (n→n+1 for every flagged note) would pile up. The builder now merges consecutive slurred notes into a single arc, from the first slurred element of the chain to the first unslurred one (NWC-like continuous slur). Chain state (`slurChainStart/Sounding/StemUp`) is reset on rests, multi-rest bars, and staff starts. Per-pitch ties stay per-pair, which is correct engraving for chained ties.

Note: the tie marker in `Pos:` is *trailing* (`Pos:0^`), per the parser's `POSITION` regex — the initial test guess `Pos:^0` was wrong.

Regression tests: `nwc/parser/TestSlurTieParsing.java` (Dur:Slur, Opts:Slur, per-pitch `Pos:0^`). Fixture gotcha: files must end with `!NoteWorthyComposer-End` plus trailing newline or the parser rejects them. Verified: `mvn -pl Macchiato-gui test` => 137 tests, 0 failures.

### Follow-up 3 (same day): long slurs culled away — arcs now layout-driven
Chain arcs spanning bars (e.g. halloween2023-d01 staff 1, bars 5-7) were invisible when the slur's source note was outside the paint clip: `StaffEditor.drawContent` culls off-clip elements, and the deferred `ScoreDrawContext` anchor registration then never happened, so the target element skipped the arc (the known limitation from the first version, now biting for real).

Fix: slur/tie arcs no longer use the deferred sdc mechanism at all. The target element computes the staff layout origin from its own draw position (`originX = x - getPosition()`) and derives the source's absolute X directly from the source element's layout position (`originX + source.getPosition()`), refreshing the source's item layout itself. The arc renders regardless of whether the source was drawn in the pass; the `Graphics` clip still limits what is painted. The outgoing-arc attachment on the source element is kept for linkage/debug only.

Remaining known limitation: the arc is drawn while drawing the *target* element — if the target is off-clip but the arc's middle section is visible (source visible, target past the right edge), the visible stub is not painted.

Verified: `mvn -pl Macchiato-gui test` => 137 tests, 0 failures.

### Follow-up 4 (same day): slurs still invisible — wrong pairing branch
After the layout-driven fix, slurs were *still* invisible in the GUI. Isolated with a headless element-level drawing test (`gui/editor/element/TestSlurTieDraw.java`: two `PositionedMusicalElement`s linked by a `SlurTieArc`, draw the target into a `BufferedImage`, count pixels). Debug output showed `sourceAnchors=1 targetAnchors=1` yet no arc drawn: the anchor-pairing fallback paired source and target anchors by *equal staff pitch* — correct for ties, nonsense for slurs (the slur's extreme noteheads almost always differ in pitch), so `drawArc` was never called. Real slur chains never matched, hence nothing anywhere.

Fix in `PositionedMusicalElement.drawSlurTies`: SLUR arcs draw one arc between the extreme anchors unconditionally; the all-positions outer-notehead shortcut and the per-pitch pairing remain TIE-only.

Also removed: a first attempt at a ScoreEditor-level rendering test (headless layout crashes on `staffHeader` NPE — `ScoreEditor.addNotify` needs Swing peers; the temporary `ScoreEditor.getStaffEditor()` accessor added for it went away with it). The element-level test covers draw + linkage and is the right altitude.

Verified: `mvn -pl Macchiato-gui test` => 138 tests, 0 failures.

### Follow-up 5 (same day): slurs collided with accidentals of intervening notes
User report (bars 6-7, staff 1): the slur grazed the accidentals of the notes it spans. The arc geometry only considered its two endpoint noteheads, so intervening higher noteheads with sharps were crossed.

Fix — chain-aware geometry:
- `SlurTieArc` now carries the full list of spanned elements (`chainElements`; the builder collects them during slur-chain tracking; ties get `[source, target]`).
- At draw time, `computeChainConstraints` produces one clearance constraint per chain notehead: `(x, limitY)` with an allowance of 2.25 staff spaces from the notehead center (notehead + accidental + margin).
- `drawArc` solves the quadratic control point of the *inner* arc boundary exactly: for each constraint, `y(t) = (1-t)^2 y1 + 2t(1-t) ctrl + t^2 y2 <= limit` gives an upper bound on `ctrl`; the tightest bound wins over the geometric default. Constraints within 10% of either endpoint are ignored — the arc is pinched to its noteheads there (which carry the 0.75-space endpoint clearance) and the formula degenerates (`2t(1-t) -> 0`; the first single-limit attempt flung the arc off-screen with a near-endpoint constraint).

Note: chain constraints use the element x, not the notehead center — half a notehead of slack, well within the 0.25-space margin.

Regression test: `TestSlurTieDraw.slurClearsMiddleNoteheadAccidentals` — a chain of three elements whose middle notehead carries a sharp; asserts zero arc pixels in the notehead+accidental zone. (First version of the test scanned the wrong x window: the arc x-space origin is `x - getPosition()`, so a chain element at layout position 500 draws at origin+500 — caught via debug logging of the actual constraint x.)

Verified: `mvn -pl Macchiato-gui test` => 139 tests, 0 failures.

### Follow-up 6 (same day): subtler clearance + partially visible arcs
Two user reports after the constraint solver landed:

1. **Arcs too pronounced without accidentals** (staff 3, bar 5, C-A slur). The uniform 2.25-space allowance was sized for sharps; plain noteheads forced the same lift. `computeChainConstraints` now uses a per-notehead allowance: 0.75 staff space (half notehead + margin) without accidental, 1.75 with — so accidental-free chains keep the gentle default curve, matching the equivalent slur between bars 5-6.

2. **Arc vanished when not fully visible.** The arc is drawn by its *target* element, and culling skipped the target as soon as it was outside the clip — killing the whole arc even when most of it was visible. `PlayHighlight.cullingGroupSpan` now includes the source position of every incoming `SlurTieArc`, so the target is drawn whenever any part of the arc intersects the clip; the `Graphics` clip does the actual trimming.

Verified: `mvn -pl Macchiato-gui test` => 139 tests, 0 failures.

### Follow-up 7 (same day): slur kept the play-highlight color after playback passed it
The arc is painted in the *target* element's color, but the play-highlight dirty rect (`PlayHighlight.elementOrGroupSpan`) only covered the element and its beam/tuplet groups — the arc tail reaching back to its source (possibly bars away) was never repainted when the target flipped out of the playing state, leaving it stuck in the highlight color.

Fix: `elementOrGroupSpan` now also extends to the source position of every incoming `SlurTieArc` (mirroring the culling-span fix), so a playing-state flip repaints the full arc extent.

Verified: `mvn -pl Macchiato-gui test` => 139 tests, 0 failures.

## 2026-09-02 — Rest highlighting during MIDI playback

### Problem

During playback, rests (and multi-bar rests) were never highlighted. The sequencer-based player drives GUI refresh via `META_UI_TRIGGER` meta events on the master track, but those were only emitted as a side-effect of real MIDI messages (`PlayerSequencerMessageVisitor.visitPlayerMidiMessage`): a timestamp got a UI trigger only if a note-on/off/program-change existed there. `ScorePlayerVisitor.visitRest` emits nothing, so no trigger fired during a rest (and a stale highlight could persist when nothing follows at the same tick).

### Root cause confirmed

UI-refresh triggers were coupled to MIDI event presence; rests produce no MIDI events.

### Fix applied

Decoupled UI triggers from MIDI messages:

- New `PlayerUiMessage` (UI-only, no MIDI event) with `PlayerMessageVisitor.visitPlayerUiMessage`.
- `PlayerSequencerMessageVisitor`: trigger emission refactored into `addUiTrigger(timestamp)` (keeps the one-trigger-per-timestamp `lastTimestamp` dedup); called for both MIDI and UI messages. `MidiMessages.accept` iterates in timestamp order (TreeMap), so dedup stays correct.
- `MidiMessages.addUiMessage(timestamp)`.
- `ScorePlayerVisitor.visitRest`: UI message at rest start and rest end (end clears the highlight when nothing follows).
- `ScorePlayerVisitor.visitMultiRestBar`: one UI message per bar boundary (`start + k*barLength`), plus the end — groundwork for the future viewer-mode per-bar multi-rest display (out of scope here).

No behavior change for notes; UI messages only add meta events on the master (UI-only) track, never sent to MIDI devices.

Files: `midi/player/PlayerUiMessage.java` (new), `PlayerMessageVisitor.java`, `PlayerSequencerMessageVisitor.java`, `MidiMessages.java`, `ScorePlayerVisitor.java`; tests in `midi/player/TestScorePlayerVisitor.java` (2 new: rest triggers, per-bar multi-rest triggers; existing tests updated to render UI messages).

Verified: `mvn test` => 141 tests, 0 failures.

---

## 2026-09-03 — Articulations: display + playback (accent, staccato, staccatissimo, tenuto)

### Problem
Articulations were parsed into `SoundingElement`'s articulation set (`Dur:8th,Staccato` form via `parseDurationSpecials`, and `Opts:` forms) but were dead model data: nothing drew them, nothing played them. (`Articulation.SLUR` had already been diverted to the slur flag on 2026-09-02.)

### Model
- `SoundingElement.getArticulations()` added (unmodifiable set).

### Rendering
- New `gui/editor/element/ArticulationItem.java`: pure logic, no drawing — drawable set (GRACE and SLUR excluded; grace-note rendering is deferred), Gould stacking order from the notehead outward (staccato, staccatissimo, tenuto, accent), SMuFL glyph names (`articStaccatoAbove/Below`, `articTenutoAbove/Below`, `articStaccatissimoAbove/Below`, `articAccentAbove/Below` — all confirmed present in the Bravura metadata), and the side rule `isAbove(stemUp, stemDown, furthestPosition)`: opposite the stem; two-stem chords get above; stemless whole notes use the pitch rule (note below middle line → above, else below — same rule as `SlurTieArc.computeAbove`).
- `PositionedMusicalElement`: new `setArticulations(...)` (stores the pre-filtered drawable list) and `drawArticulations`, called from `draw` after the stems. With a stem, glyphs are centered on the stem tip, one staff space beyond it; stemless glyphs are centered on the notehead. Multiple articulations stack outward half a staff space apart. Chords draw one glyph set (NWC semantics: articulation is per chord).
- `NoteEditorBuider.visitNote`/`visitChord` wire `getArticulations()` into the positioned element.

### MIDI playback (`ScorePlayerVisitor`)
- New `soundingLength(element, duration)` replacing the inline 3/4 computations (notes, chords, chord Dur2): slur or tenuto → full value; staccatissimo → 1/4; staccato → 1/2; default 3/4. Slur wins over tenuto; staccatissimo wins over staccato. Minimum sounding length 1 tick.
- Accent: note-on velocity × 5/4, capped at 127 (`getVelocity(accented)`; accent flag threaded through `playNote`/`addNoteOn`/`addNoteOnOff`). Tie-chain continuations keep the chain-start velocity.
- GRACE: deferred (time-stealing playback is a separate future feature).

### Files changed
- `nwc/model/SoundingElement.java` (getter)
- `gui/editor/element/ArticulationItem.java` (new, testable logic)
- `gui/editor/element/PositionedMusicalElement.java` (field, setter, drawArticulations, flagCount helper)
- `gui/editor/NoteEditorBuider.java` (wiring, note + chord)
- `midi/player/ScorePlayerVisitor.java` (soundingLength, accent velocity)
- Tests: `nwc/parser/TestArticulationParsing.java` (Dur: form, notes + chords), `gui/editor/element/TestArticulationItem.java` (stacking order, glyph names, side rules, GRACE/SLUR filtering), `midi/player/TestScorePlayerVisitor.java` (staccato 1/2, staccatissimo 1/4, tenuto full, slur-beats-staccato, accent 64→80 and cap at 127)

### Known limitations / future work
- No collision avoidance yet (slurs on the same side, dots, ledger lines) — pre-existing limitation, now more likely to bite.
- Grace notes: neither rendered nor played specially; deferred.
- Staccato/staccatissimo/tenuto/accent factors are fixed constants; user-configurable fine-tuning (per notes.org "MIDI export fine-tuning") is planned for later. Values are our own choice, not reverse-engineered NWC defaults (NWC has no such fine-tuning either, per user).

### Verification
`mvn -pl Macchiato-gui test`: 154 tests, 0 failures (13 new).

### Follow-up (same day): parse failure on real file — Marcato added
User reported `halloween2023-d01.nwctxt` failed to open: `|Note|Dur:16th,Slur,Marcato|Pos:4` → `Invalid value` at NwcModelBuilder.parseDurationSpecials. Root cause: `Marcato` was missing from the `Articulation` enum, so any NWC file using it died at parse time.

Fix (after auditing all `Dur:` specials used by that file — no other gaps):
- `Articulation`: new `MARCATO("Marcato")`.
- Rendering: `articMarcatoAbove/Below` glyphs (confirmed in Bravura), last (outermost) in the Gould stacking order.
- Playback: accent boolean replaced by a velocity factor (`velocityFactor`: accent 125%, marcato 150% — marcato wins if both are present), still capped at 127. Marcato does not change the sounding length (keeps the default 3/4 rule).

Tests updated/added: marcato parsing, glyph names, stacking order, velocity 64 → 96; verified with a headless parse of the real file (`OK staffs=5`). `mvn -pl Macchiato-gui test`: 156 tests, 0 failures.

### Follow-up 2 (same day): articulation placement moved to the note head
User feedback: articulations rendered at the stem tip look wrong; they should sit near the note HEAD. `drawArticulations` no longer uses the stem tip anchor: the glyphs are placed about one and a half staff spaces beyond the extreme notehead toward the articulation side (the highest notehead when above, the lowest when below), centered on that notehead — same anchor for stemmed and stemless notes, chords included. `flagCount`/`noteheadCenterX` helpers removed, replaced by `extremeNoteheadCenterX`. Tests unchanged (placement is pixel logic, not unit-tested): `mvn -pl Macchiato-gui test` => 156 tests, 0 failures.

### Follow-up 3 (same day): articulation side was inverted — colliding with the stem
User feedback: with the note-head anchor, articulations landed on the stem's own side (stem up → glyph above the note head, in the stem's path). Root cause: `ArticulationItem.isAbove` returned true for stem-up — inverted. Fixed to the standard rule: stem up → articulation below the note head, stem down → above; two-stem chords → above; stemless unchanged (pitch rule). Side test updated. `mvn -pl Macchiato-gui test` => 156 tests, 0 failures.

---

## 2026-09-03 — Grace notes: layout (zero written time) + rendering (small notes) + NWC-like playback

### Problem
`Dur:8th,Grace` parsed into the (then dead) `GRACE` articulation; nothing consumed it. The grace kept its full written duration in the builder (`time +=`) and in the player, so the staff drifted and bars desynced across staves (user-observed on halloween2023-d01, staff durations diverging).

### NWC semantics (measured on the user's NWC MIDI export, halloween2023-d01.mid, 192 ticks/quarter)
Around `|Note|Dur:8th,Grace,Slur|Pos:6` before a Half:
- Grace ON exactly at the main note's written beat, sounds **1/4 of its written value** (8th → 24 ticks = a 32nd)
- Main note ON delayed by exactly the grace length; grace OFF == main ON (contiguous: the slur's full-value effect comes free)
- Grace takes **zero written time**: the main note's written end and everything after are unshifted (next event at beat+384+96 exactly), so staves stay in sync
- Grace velocity = normal (no boost)

### Layout (mechanism A, user-specified)
- `NoteEditorBuider`: a grace note/chord does not advance `time` — it gets the same `startTime` as the element that follows it, lands in the same `TimeSlice`, and the events solver's MinDistance pushes the main note right by the grace's width. Cross-staff group alignment (last same-type event per staff = the main note) makes the main notes move together in all staves. Graces are excluded from beam and tuplet groups and from the main slur/tie chains.
- Verified headlessly on halloween2023-d01: grace at 141120 (= bar + main Half start), following elements at written times, staff 0 total end 171360 == staffs 1-3.

### Rendering
- `NoteHeadItem`: new `grace` flag (`GRACE_SCALE` 0.65, user-approved); notehead/accidental glyphs, widths and stem-position X computed at 65% zoom; staff-relative Y unchanged.
- `PositionedMusicalElement`: `setGrace` scales the stem length and thickness and the flag glyph.
- **Grace slurs are separate from main slurs** (user-specified): a slurred grace gets its own small arc (`SlurTieArc` with `grace=true`) to the element that follows it; main slur chains skip grace notes entirely. The grace slur is always drawn **below** unless `Opts:Slur` forces up (NWC behaviour); its geometry (clearance, height, thickness) is scaled by `GRACE_SCALE`. Pending grace slurs are flushed to the next note/chord element (grace→grace chains link each grace to the next), dropped on rests/multi-rests/staff end.

### MIDI playback (`ScorePlayerVisitor`)
- Grace branch in `visitNote`/`visitChord`: sounds `soundingLength(element, max(1, written/4))` (so a slurred grace plays its full short value, staccato even shorter), starts at `timestamp + graceDelay`, does not advance `timestamp`; `graceDelay` accumulates the stolen time.
- The next real note/chord starts at `timestamp + graceDelay` (head stolen), its written end unchanged (`timestamp + duration`), then `graceDelay` resets. Grace chains split the stolen window in order. Rests drop a pending delay. `resetTimestamp` also resets `graceDelay`.

### Known limitations / future work
- Unslurred graces get the 3/4 rule on their (already short) sounding length → tiny gap before the main note; NWC's exact behavior for unslurred graces unmeasured — fine-tune later.
- Play-highlight window of a grace uses its full written duration (element metadata), slightly long; harmless v1.
- A pending grace delay is dropped (not shifted) if a rest/bar follows the grace.
- Grace slur vs main slur collision is free in the default case (main slur opposite the stem, grace slur below); a forced-up grace slur can still collide — accepted v1.
- Grace chords with Dur2 play both stem sets at the same grace length (degenerate case, not in real files).

### Verification
`mvn -pl Macchiato-gui test`: 160 tests, 0 failures (new: grace steals time from the following note, grace chain window split, zero written time; grace slur direction rules; grace notehead 65% scaling).

### Follow-up (same day): beamed grace notes
The user's file now beams its two graces together (`Dur:8th,Grace,Slur ... Beam=First` / `Beam=End`). Playback needed no change: the re-exported NWC MIDI shows exactly our chain model — each grace gets its own 24-tick slot back-to-back (5376, 5400) and the main Half starts at 5424 (sum of the stolen window), everything later unshifted. User confirmed Macchiato already sounded right.

Rendering: grace notes now beam **with their own group, never mixed with main notes** (user-specified). `NoteEditorBuider` keeps a separate `currentGraceBeamGroup` behind a shared `attachBeamGroup` helper (the old note/chord beam switch duplication is factored into it, with a null-guard on `Beam=End` without an open group). `analyzeBeamGroups` already computed per-group stem directions for grace groups (all-grace groups resolve their own "furthest note wins" direction). The beam thickness is scaled by `GRACE_SCALE` for grace groups (`drawStem`); grace slur arcs stay per-pair (grace→grace, grace→main) under the beam, matching the file's `Grace,Slur` markers.

Verified headlessly on the updated file: both graces share one beam group, distinct from all main-note groups, at the same time slice as the main Half; staff 0 end unchanged (171360). `mvn -pl Macchiato-gui test`: 160 tests, 0 failures.

### Follow-up 2 (same day): grace slur chains — one arc beyond the beam
User correction: consecutive slurred graces share ONE slur (not per-pair arcs), drawn **beyond the grace beam** — above it if the beam goes up, below it if it goes down.

- `NoteEditorBuider.flushGraceSlurs` now emits a single chain arc from the first slurred grace to the element that follows the last one (`chainElements` = all graces + target); the `GraceSlur` record carries the first grace's effective stem direction and extreme position. A mid-chain unslurred grace closes the arc at the next element (same chain semantics as main slurs).
- `SlurTieArc.isAbove` for grace arcs: forced direction wins; otherwise the arc is on the beam's own side (`sourceStemUp` → above, stems-down → below); stemless graces default to below. This refines the earlier "always below" rule recorded above.
- `PositionedMusicalElement.computeChainConstraints`: for grace elements whose stem is on the arc side, the clearance allowance grows from ~0.75 space to the full stem+beam extent (`graceBeamClearanceSpaces`: scaled stem length + beam thickness + margin), so the arc is lifted beyond the beam instead of cutting through it.

`mvn -pl Macchiato-gui test`: 160 tests, 0 failures (grace slur direction test updated to the beyond-the-beam rule).

### Follow-up 3 (same day): grace slur chain bug — flush fired too early
User reported still seeing one slur per grace. Root cause: `flushGraceSlurs` was called unconditionally at the start of every note/chord visit, so the first slurred grace flushed an arc to the *next grace* before that grace could extend the chain (grace1→grace2, then grace2→main: two arcs).

Fix: the flush is skipped when the new element is itself a slurred grace (`targetExtendsChain`), so the chain keeps growing; it is only emitted when a non-slurred-grace element (the main note, an unslurred grace, or nothing via the rest/multi-rest resets) ends it. Verified headlessly on the updated file: grace1 out=1, grace2 out=0, main Half in=2 (the single grace-chain arc + the pre-existing main slur from the preceding 16th group, which correctly skips the graces). `mvn -pl Macchiato-gui test`: 160 tests, 0 failures.

### Follow-up 4 (same day): beamed grace slur starts at the beam
User refinement: when the source grace is beamed, the slur's starting point is the beam (the stem's other extremity), not the notehead. `computeSlurTieAnchors` now returns a `graceBeamAnchor` (stem-tip position and stem X, mirroring `drawStem`'s tip geometry, zero-width so the arc starts exactly at the stem) for grace SLUR arcs when the source grace has a beam group and a stem on the arc side. Unbeamed graces keep the notehead anchor; the target anchor is unchanged. `mvn -pl Macchiato-gui test`: 160 tests, 0 failures.

## 2026-09-04 — Staff groupings: orchestral bracket, grand staff brace, connected bars

The `WithNextStaff` flags (`Bracket`, `Brace`, `ConnectBars`, `Layer`) were parsed since the staff-properties work but only `Layer` was consumed. This change surfaces the other three in the score rendering (per the agreed scope: display only — the Staff menu checkboxes stay disabled, no music modification).

### Design decisions
- **`StaffGrouping`** (new, `gui.editor`): pure computation from per-staff flags — a flag on staff `i` links it to `i+1`; consecutive flags chain, so a group is `i..j` where staves `i..j-1` all carry the flag (a flag on the last staff is ignored). Groups are also described in *band* terms (a band = maximal run of staves layered on the same vertical area; in edit mode every staff is its own band, so the computation is mode-transparent via `isLayeredWithNext`). Unit-testable without Swing (`compute(boolean[], boolean[], boolean[], boolean[])`).
- **Column assignment for symbol X positions**: braces are assigned first (so a brace is always innermost, closest to the staves), brackets after; a group gets the smallest column ≥1 not used by an already-placed *overlapping* group (overlap on band ranges, inclusive). This makes both nesting and the (strange but tolerated) **interleaved** case — e.g. bracket 0-1, brace 1-2, bracket 2-3 — render without collisions: every vertically-overlapping symbol gets its own horizontal slot. Disjoint groups may share a column.
- **Layered-stave semantics**: a group's pixel extent is `min(topY) .. max(bottomY)` over its member staves, so a group that starts or ends inside a layered band spans the whole band; two staves layered into one band connected by a brace produce a brace around the shared band. For `ConnectBars`, the connector is only drawn across *distinct* bands (between staff `k`'s bottom line and staff `k+1`'s top line when they are not layered together) at each barline X of the upper staff (`StaffEditor.getBarPositions`, from `BarElement` positions).
- **Left indent**: `ScoreLayout` reserves `maxColumn * 2.3 staff spaces` (`GROUP_COLUMN_WIDTH`) of extra left margin (set on each `StaffEditor.groupIndent`, added to `drawStaff`'s margin start and to `setMinSlicePositions`' initial X) so symbols sit left of the clef instead of colliding with content.
- **Rendering** (`ScoreEditor.paintComponent`, new `drawStaffGroupings` pass before content): brace = Bravura `brace` glyph scaled *proportionally* (both dimensions, per SMuFL implementation notes) to the group height around its baseline; bracket = `bracketTop`/`bracketBottom` terminals (drawn so the curled tip lands at the group's outer staff line, verified against Bravura's wedge-shaped terminals) joined by a stroked vertical line (0.16 space thick); connectors = 0.16-space vertical lines at barline positions. Clip-rect culled like the other passes.
- **Grand staff brace labels** (user rule): if more than one staff of a brace group has a label, only the *first* one is kept and it is drawn **vertically centered on the brace**. `ScoreLayout.setSizes` now runs a dedicated label pass after geometry: it computes the first labeled staff of each brace group, sets a `labelYOverride` on it (brace midpoint), and calls the new `ScoreEditorStavesHeader.clearLabel` for the suppressed staff entries (needed also to erase stale entries from a previous layout).

### Verification
- `TestStaffGrouping` (new): chains of 2+ staves, last-staff flag ignored, brace+bracket coexistence (brace col 1 / bracket col 2), interleaved groups, layered-band collapse, group ending on a layered staff spanning both bands, braceGroupOf, connectBars independence. 10 tests.
- Headless render checks (temporary harnesses, not committed): pixel probing of `/tmp` PNGs confirmed bracket stem + terminals at the expected X column and Y extent, brace ink in the innermost column stretched over the group, barline connectors drawn in the inter-band gaps only, label centered at the brace midpoint (222.7 = (167.6+277.8)/2) with the second label suppressed, and correct band/column computation in viewer mode with layered staves.
- `mvn -pl Macchiato-gui test`: 170 tests, 0 failures.

### Known limitations / future work
- Bracket `bracketTop`/`bracketBottom` placement assumes the terminal curl tip at the outer staff line (verified on Bravura 3.x metadata bboxes); a font with mirrored terminals would need `reversedBracketTop/Bottom`.
- Barline connectors use the upper staff's bar positions only (staves are on a shared time grid, so they coincide).
- Symbol color is the score foreground; per-staff colors are not mixed into multi-staff symbols.
- Menu actions (toggle bracket/brace/connectBars on the focused staff) deliberately not wired: no music modification for now.

### Follow-up (same day): brace label centering + seamless bar connectors
User feedback on the first pass: the brace label sat too low, and the ConnectBars connectors showed visible seams against the staves' barlines.

- **Label centering**: `ScoreEditorStavesHeader.drawLabel` drew the text baseline at `labelY + ascent`, which pushes the glyph block half a line below the target. The baseline is now `labelY + (ascent - descent) / 2`, i.e. the glyphs' visual block is truly centered on the label Y (the brace midpoint for grouped labels, the staff midline for plain labels — both were previously too low by `(ascent+descent)/2`). Measured headlessly: "Piano" label ink center 222.5 px vs brace midpoint 222.7 px.
- **Seamless connectors**: the old connector was a stroked `Line2D` at the unrounded bar X with an arbitrary 0.16-space width — up to half a pixel off the barline's actual ink and of different thickness. Now `BarElement.getVerticalStrokes(zoom)` rasterizes the barline glyph (cached per font+glyph string) and scans for columns whose ink covers ≥90% of the staff height (the tolerance absorbs the antialiased top/bottom edges; repeat dots at 2 short runs stay far below it). The connector is then a filled rect per detected stroke, at the exact same `posx` rounding as `BarElement.draw`, overlapping 1px into each staff so the antialiased edges fuse. Repeat/final bars connect every vertical stroke (dots excluded); dashed/dotted bars fall back to prolonging a thin solid line at the origin. Connectors also honor the bar's play-highlight color. Verified: at the connected barline X, the strip from staff 0's top line to staff 1's bottom line is one continuous ink column (rows 17..127), single-pixel wide exactly like the glyph.
- `TestBarElementStrokes` (new): single bar = one stroke at the glyph origin; final bar = thin + thicker stroke separated by a gap; repeat bars = 2 strokes, dots excluded. `mvn -pl Macchiato-gui test`: 173 tests, 0 failures.

### Follow-up 2 (same day): brace/bracket extend over layer chains in edit mode
User feedback: when layered staves are *displayed separately* (edit mode, layers not visually collapsed), a brace or bracket reaching into a layer chain must still span the whole chain — layered staves "belong" to the same group.

`StaffGrouping.compute` now distinguishes two layer notions: `bandLayer` (mode-aware, from `isLayeredWithNext`, used for band computation and column overlap) and `chainLayer` (the raw `WithNextStaff:Layer` flag, new `StaffEditor.isLayerWithNext()` accessor). After raw flag chaining, each brace/bracket group is expanded through the chain both directions (`expandLayerChains`): while the staff above the group's first staff carries Layer, extend up; while the group's last staff carries Layer, extend down. In viewer/layering mode this is a no-op pixel-wise (chain staves already share a band); in edit mode it makes the symbol span the visually separate staves. `ConnectBars` groups are deliberately NOT expanded (it is a purely visual link between displayed bands). Verified headlessly in edit mode: bracket group over a Layer-flagged pair plus a third staff renders a continuous stem from the first staff's top line to the last staff's bottom line (rows 17..202). `mvn -pl Macchiato-gui test`: 176 tests, 0 failures (3 new/updated layer-chain tests).

### Follow-up 3 (same day): brace width capped when layers are open
User feedback: with layers displayed open, the brace spanning several staves becomes "too imposing" — it was scaled *proportionally* (both dimensions, per the SMuFL implementation note), so a 2.4-staff-high group produced a 2.4× wide, 2.4× bold brace.

`drawBrace` now stretches the glyph vertically to the full group height but caps the horizontal scale at `BRACE_MAX_WIDTH_SCALE` (1.5×): engraved braces keep a modest width regardless of system height. The layered (collapsed) case is unaffected — its height is ~1 staff, below the cap. The brace's right edge stays pinned at the same gap from the staves, so only the drawn width shrinks.

### Follow-up 4 (same day): brace width tuned
The 1.5× width cap was too tight (user). The width now grows proportionally up to a **2-staff** system (`BRACE_MAX_WIDTH_SCALE = 2.0`) — the normal grand-staff appearance — and only the vertical stretch continues beyond that.

### Follow-up 5 (same day): truly seamless bar continuation
User still saw fuzziness at the connector junctions. Root cause: the connector was a *filled rect* approximating the stroke, rasterized without the live paint's rendering hints (TEXT_ANTIALIAS/RENDER_QUALITY), so its antialiasing profile never matched the real barline glyph's. The junction rows blended two different AA profiles.

The connector is now drawn as **the barline glyph itself**: `drawConnectBars` stretches the glyph vertically over the two staves (translate to the lower staff's bottom line, scale y by span/4-spaces, X untouched at the same `posx` as `BarElement.draw`), clipped to (a) the gap rows ±2px and (b) each detected stroke's X extents. Since it is the same glyph, at the same X, under the same rendering hints, the continuation's antialiasing is by construction identical to the barlines it joins — verified headlessly: the luminance profile across the connected barline is byte-identical inside the staves and across the gap (core 0, AA neighbor ~180 at every row). Repeat dots stay excluded by the stroke-column clip; the stroke probe (`BarElement.getVerticalStrokes`) now sets the same rendering hints and caches per zoom. `mvn -pl Macchiato-gui test`: 176 tests, 0 failures.

### Follow-up 6 (same day): broken (dashed/dotted) barline continuation
Answering "how will broken barlines show?": they previously fell back to a *solid* thin connector (no full-height stroke to prolong). Now:

- `BarElement.isBrokenBarline(zoom)` (new, from the stroke-detection cache): true when no full-height stroke column exists. Detection was also refined to use the **longest contiguous ink run** per column instead of total ink: Bravura's `barlineDashed` has 1px gaps that made its coverage 32/36 rows — exactly at the 90% tolerance — so a dashed bar was misdetected as solid. With the run criterion, dashes (11px runs) and repeat dots are clearly excluded while solid barlines (34+ contiguous rows) still pass.
- `drawConnectBars` for broken bars: the glyph is **repeated at its natural size** (no stretching — stretching would distort the dash pitch), anchored on the upper staff's barline baseline and tiled at 4-space intervals, clipped to the gap ±2px. The dash pattern therefore continues through the gap at exactly the same pitch as the upper staff's bar. Verified headlessly: the vertical strip across the connected broken bar shows the dash gaps continuing uninterrupted from the staff into the gap.
- New test `brokenBarIsDetected` (BROKEN_SINGLE/BROKEN_DOUBLE broken; SINGLE/final/repeat not). `mvn -pl Macchiato-gui test`: 177 tests, 0 failures.

## 2026-10-31 - Early edit cursor scrolling

The direction check compared the new cursor bounds with themselves after updating `currentBounds`, so horizontal jumps never occurred. The viewport code also failed to scroll vertically to the cursor.

The cursor now compares the previous and new bounds, jumps from the outer third to the opposite third, and clamps horizontal movement to the actual view size. Swing's original `scrollRectToVisible` still handles vertical visibility and off-screen cursors. Headless `JViewport` tests cover both directions, thresholds, score edges, initial positioning, and vertical scrolling. `mvn -pl Macchiato-gui -Dtest=TestCursorScrolling test`: 5 tests passed.

### Follow-up: integer viewport thirds
The viewport third is calculated once with integer division and reused for both thresholds and jump destinations. For widths not divisible by three, this rounds the third down to a whole pixel. The cursor scrolling tests pass.

## 2026-10-31 - Scrolling paint performance

A Java Flight Recorder profile of repeated 1000-by-600 offscreen viewport paints on the five-staff Sol score showed substantial EDT time drawing connected barlines, including bars outside the clip. In this headless benchmark, 300 warmed paints had a median of 1.86-2.04 ms and 95th percentile of 2.43-2.65 ms before the change; a subsequent run measured 1.68 ms median and 2.30 ms at the 95th percentile. These are indicative measurements, not interactive GUI latency, and layout width varied slightly between runs.

Connected barlines now skip broken-glyph tiles and solid stroke columns whose actual clipping spans are outside the horizontal paint clip. The existing rendering and sticky-reminder scroll mode are otherwise unchanged. `TestConnectedBarClipping` compares single-pixel clipped renders against a full render for solid, broken, and repeat bars. `mvn -pl Macchiato-gui clean test`: 183 tests passed. Interactive scrolling still needs user verification.

## 2026-10-31 - Cursor contrast and interactive painting

An interactive JFR recording of Sol scrolling showed EDT samples in XRender background fills and XOR cursor drawing. The cursor now uses a black and white bordered marker instead of XOR, includes its entire marker in repaint and visibility bounds, and remains visible for one second after movement before resuming its half-second blink.

Opaque, pixel-aligned background and cursor rectangles use non-antialiased fills, while fractional transforms, transparency, other composites and the focused staff outline retain the original rendering path. A display-backed microbenchmark of five 1000-by-100 fills with a toolkit sync measured median 79.569 ms before and 0.025 ms after; these are isolated fill timings, not end-to-end scroll latency. Pixel comparison tests cover opaque and translucent fills, clipping, and fractional and integer transforms. The existing simple viewport scroll mode remains unchanged. `mvn -pl Macchiato-gui clean test`: 186 tests passed. Interactive validation remains necessary.

### Follow-up: jump highlight and scroll responsiveness

The user preferred the original small XOR cursor. Its original dimensions and blinking are restored, with a 600 ms golden glow following the cursor after an effective early horizontal jump. Dirty rectangles include the glow while it moves and when it expires; ordinary movement and clamped jumps do not trigger it.

Interactive samples also implicated the focused staff outline and header backgrounds. The header fills use the existing guarded non-antialiased rectangle path. For integer-aligned transforms, the focused outline is drawn without antialiasing; other transforms retain the original path. Pixel comparisons cover clipped outlines at several scales. On the display-backed XRender microbenchmark, five 23000-pixel-wide outlines with toolkit sync measured median 19.031 ms with antialiasing and 0.098 ms without; this is not an end-to-end scroll measurement. An alternative that clipped the outline geometry was discarded after measuring a regression. `mvn -pl Macchiato-gui clean test`: 188 tests passed. Interactive verification remains necessary.

### Follow-up: smaller scroll jumps

Early horizontal scrolling retains the outer-third triggers but moves the viewport by one sixth of its width in either direction, clamped at the score edges. Normal visibility scrolling still handles cursor positions beyond the viewport. `TestCursorScrolling` covers both directions and widths not divisible by six.

### Follow-up: sixth-width trigger zones

The trigger zones are now the outer sixth on each side. Entering one while moving toward that edge scrolls the viewport by one third of its width, subject to score-edge clamping. The jump highlight and normal vertical visibility scrolling remain unchanged. `TestCursorScrolling` verifies both thresholds, directions, clamping, and integer rounding.

## 2026-11-01 - Note insertion: position→tick and measure anchoring

`StaffEditor.insertNewNote` was a rough stub: it mapped the cursor's x position to an element *index* and then derived the note's tick with broken formulas (`tick = next element's tick`, or a hard-coded `0` for mid-score insertions). It also shifted the staff header when a note was inserted at the left, so the "left-most bar" moved and notes could be placed before it.

The insertion now maps the cursor x to the start time of the element at that slot (position→tick), and shifts only the elements downstream of the insertion point. The header — the leading timeless elements (synthetic start bar, initial clef, key signature and time signature), all at tick 0 — is anchored on the left: it is never shifted and a note can never precede it. Later time signatures and barlines are measure markers, not part of the header, and shift together with the notes of their measure, which is what "insert a bar" will need too. Appending at the end uses `getEndTick()`.

`TestNoteInsert` covers inserting at the left (note after the header, start bar unmoved), the initial time signature staying anchored, a mid-score time signature change shifting with its measure, and inserting between two notes. `mvn -pl Macchiato-gui test`: 193 tests passed.

## 2026-11-01 - Backspace removes the element left of the cursor

Bound `VK_BACK_SPACE` to a new `removeLeftElement` keyboard action (`KeyActions`, `NoopGuiActions`, `ApplicationContext`, and `ScoreEditor.KeyActionsImpl`, the latter wiring an undoable edit into the undo manager). `StaffEditor.removeLeftElement(Cursor, zoom)` removes the element immediately to the left of the cursor's insertion point — the element at `getInsertionIndex(position) - 1` — returning `null` (a no-op) when the cursor sits at or before the anchored header.

The removal reuses the insertion-index and header notions now factored out of `insertNewNote` into `getInsertionIndex` and `getHeaderCount`. Removal shifts every later element backwards by the removed element's `getDuration()`, which is `0` for timeless elements (barlines, time signatures, tempo/dynamic/pedal markings) and the note's tick duration for timed elements — one rule covering both. A new `EditRemoveElement` undoable edit re-inserts the element (shifting forwards) on undo.

The anchored header (synthetic start bar, initial clef/key/time signature) is protected from deletion. Known edge cases deferred: multi-bar rests are a start+end pair and would need removal as a pair; the closing bar at the far right is currently reachable as a "left element". `TestNoteRemove` covers timed and timeless removal, undo, and header protection. `mvn -pl Macchiato-gui test`: 197 tests passed.

### Follow-up: time signature removal + a freeze

Removing a time signature did not work: `removeLeftElement` reused the insertion-index helper, which clamps to the anchored header, so the "left element" always resolved to the header's last element and the guard then rejected it. It also let the index point before element 0 at the far left. The removal now uses its *unclamped* insertion index and protects only the synthetic start bar (element 0) — clef, key signature and time signature are removable, but a note still cannot be inserted before them. Removing the *initial* time signature works the same as a mid-score change: the cursor sits on the element after it.

A freeze was also reported. Two root causes were fixed:

1. The insertion/removal shift loops maintained `timedElements` incrementally by moving whole lists with `remove`/`put`, which overwrote colliding keys and lost elements sharing a start time; a later removal then dereferenced a missing key (NPE) or the map silently diverged. All four shift paths (`insertNewNote`, `removeElementAt`, `undoRemoveElementAt`, `undoInsertNewNote`) now only change element start times and call `rebuildTimedElements()` to rebuild the map from the list.
2. `ScoreLayout.solve` had an uncapped outer `do/while` loop (only the inner solvers were capped at 200). It now bails out after `nt + 1` outer iterations with a warning, so a non-converging constraint set can no longer spin forever.

`TestNoteRemove` gained a time-signature removal case. `mvn -pl Macchiato-gui test`: 198 tests passed.

### Correction: insert at the cursor, not after a "header"

The earlier note-insertion section modelled the staff as having an anchored *header* (start bar + clef + key/time signature) that a note could never precede. That is wrong versus NWC: **NWC inserts at the cursor, period**, and leaves musical correctness to the composer — the tool does not forbid inserting a note before a clef/key/time signature.

`getInsertionIndex` therefore no longer clamps to the leading timeless elements. It now returns the cursor's slot clamped only to stay right of the synthetic start bar (`Math.max(1, insertIndex)`) — the start bar is the single structural left edge; the clef, key signature and time signature are ordinary elements that an inserted note may precede (and shift). `getHeaderCount()` is removed. `TestNoteInsert` now asserts the note lands right after the start bar (before the clef) and that a note can be inserted directly before a time signature.

### Single source of truth: dropped the redundant tick index

`StaffEditor` kept the score twice — as the ordered `elements` list and again as `timedElements`, a `NavigableMap<Long,List<MusicalElement>>` keyed by tick. That second container was re-indexing by a key that isn't a total order (a clef, key, time signature and the first note can all sit at tick 0), so it collapsed distinct elements and then silently lost them — the direct cause of the earlier corruption. Its only reader, `getClosestTick`, was dead code (never called), and the render path never touched it (`drawContent` scans `elements`; the clef/key overlay uses `clefKeyCache`).

`timedElements`, `getClosestTick` and `rebuildTimedElements()` are removed. `elements` is now the single source of truth for ordering; the shift loops in `insertNewNote`/`removeElementAt`/`undoRemoveElementAt`/`undoInsertNewNote` only adjust element start times, no longer maintaining a parallel index. Tick remains a per-element attribute, and `position` remains a layout-derived value.

Reinstate a tick index later **only** as a derived, invalidated cache (built lazily, read-only between edits) if an actual O(log n) tick lookup ever shows up in the hot path. `mvn -pl Macchiato-gui test`: 198 tests passed.

### Follow-up: cursor position after backspace

`EditRemoveElement` re-positioned the cursor to the removed element's stale `getPosition()`, which `getClosestPosition` then snapped to whichever neighbour happened to be nearest — off by one for timeless element (barline/time signature) removals, since those don't shift ticks and leave the cursor's old x "empty". It now re-positions to the **successor** (the element immediately right of the removed one, captured before removal) whose position is re-derived after relayout; when nothing was to the right (removed the last element), it falls back to the new last element.

### Performance: insert/remove felt slow

Insert/remove re-layouts the entire score on every keystroke. Two cheap first steps were applied in `ScoreEditor.computePreferredSize`:

- The 3-level nested `invokeLater` chain was flattened into a single `invokeLater` (revalidate/repaint and the cursor callback now run in the same event), removing several EDT hops of added latency.
- A `LOGGER.info` line times the three layout phases (`build=` `solve=` `sizes=`, in ms) so the bottleneck can be measured in the GUI.

(`StaffGrouping.compute` was checked and is O(staves), so caching it was dropped as negligible.)

Next step, driven by the measurements: if `solve` dominates, pursue incremental relayout (an insert/remove at tick `T` leaves the `< T` prefix invariant and shifts the `≥ T` suffix by a roughly constant amount, so only a local window needs re-solving); if `build` dominates, reduce the per-edit allocation in `buildTimeMap` and the constraint-solver construction.

### Follow-up: defer the full layout to a background thread

The first incremental-relayout attempt (persist solved positions, re-solve the suffix) was found incorrect — the suffix diverged from a full solve by a constant offset (the left margin + group indent), because the suffix seed could not reproduce the inter-slice relaxation's content end at the boundary (`currentPositionDelta` and the `next` relationships that the edit itself perturbs). It was reverted.

Instead the layout is now **deferred off the EDT**: `ScoreLayout.solve` only computes positions (thread-safe, writes the already-`volatile` position fields) and returns the time slices; a new `ScoreLayout.apply` pushes bar positions to the header. `ScoreEditor.computePreferredSize` runs `solve` on a single daemon `macchiato-layout` thread and applies `setSizes` + revalidate/repaint back on the EDT via `invokeLater`, with a `layoutRunning`/`layoutDirty` guard to coalesce edits that land mid-solve.

This makes insert/remove feel immediate and position-independent (the EDT no longer blocks on the O(score) solve), while keeping the full solve for correctness. It does not yet reduce the *total* work on the worker thread — O(local) relayout would still need a correct persisted-state/delta design, deferred for now.

### Chord noteheads: Ctrl+Enter / Ctrl+Backspace

Ctrl+Enter (`enterChord`, previously a stub) now adds a notehead to the chord immediately to the left of the cursor; Ctrl+Backspace (`removeChordNote`, added to `KeyActions` and bound to the key) removes one. Both are no-ops when the left element is not a chord (a rest, barline, clef, etc.), and: for insert, when a notehead already sits at the cursor's staff position; for remove, when none does or when it is the chord's last notehead. `PositionedMusicalElement` gained `getNoteHeads`, `isRest`, `hasNoteHeadAt`, `getNoteHeadAt`, `insertItem` and `removeItem`; two small undoable edits (`EditAddChordNote`, `EditRemoveChordNote`) handle undo/redo.

The background layout (previous section) made position-based tests racy, so `ScoreEditor.awaitLayout()` was added to deterministically drain the layout chain, and the editor-based tests (`TestNoteInsert`, `TestNoteRemove`, `TestChordNote`, `TestLayoutBenchmark`) call it after building the editor.

### Follow-up: chord stem correctness after notehead edits

Three bugs surfaced once chords became editable, all rooted in state that was `final` because the element was previously read-only:

1. **`refreshLayout` only cleared `itemsDown`, not `itemsUp`.** Every re-layout accumulated stale noteheads in the up side, so drawing (and the stem-Y range) used ghost noteheads. Both lists are now cleared before the solver runs.
2. **The stem side/pitch was `final` on `NoteHeadItem`.** `stemPosition` is now mutable (`setStemPosition`), and `PositionedMusicalElement.recomputeStem()` re-derives the side from the noteheads (whole → no stem; explicit UP/DOWN → fixed side; AUTO → the furthest notehead from the middle, matching `NoteEditorBuider.furthestPosition`) and applies it uniformly. It is invoked from `addItem`/`insertItem`/`removeItem`.
3. **`ChordLayout`'s stem-down voicing was wrong.** For a stem-down chord with a "second" (adjacent pitches), `assignRun` placed the opposite-stem (lowest) notehead at `+noteheadWidth` (right) instead of `-noteheadWidth` (left), and `stemX` used `min(position)` (which then included that opposite notehead). `assignRun` now uses `-noteheadWidth` for stem-down, and `stemX` uses `max(position)` for both sides, so the stem lands on the boundary between the opposite note (left) and the stem-side notes (right). `TestChordLayout.testSecondIntervalStemDown` was updated to assert the corrected left placement.

### Follow-up: bar-level and home/end cursor movement

Added four cursor shortcuts: **Ctrl+Left/Right** jump to the previous/next measure bar (landing just before/after it), and **Home/End** go to the start/end of the staff.

`StaffEditor` gained `getNextBarPosition`/`getPreviousBarPosition` (find the nearest `BarElement` past/before the cursor and return `getNextPosition`/`getPreviousPosition` of its position, falling back to `getEndPosition`/`getStartPosition`) and `getStartPosition`/`getEndPosition`. `Cursor` gained `leftBar`/`rightBar`/`home`/`end`, wired through `KeyActions`, `NoopGuiActions`, `ApplicationContext` (Ctrl+Left/Right, and `VK_HOME`/`VK_END`) and `ScoreEditor.KeyActionsImpl`. `TestCursorBar` covers the jumps and the boundary fallbacks.

## 2026-11-01 - Ctrl+Left bar-side cursor placement

The insertion slot after a bar uses the position of the next element, which can be visibly far from the bar. Ctrl+Left now retains that logical slot while drawing the cursor directly after the bar. A subsequent Ctrl+Left moves to the preceding bar; ordinary horizontal movement and explicit cursor positioning clear the visual anchor. The anchor follows the bar and its successor after layout changes. `TestCursorBar` checks repeated jumps, insertion slots, boundary behavior, and actual cursor rendering. `mvn -pl Macchiato-gui -am -Dtest=TestCursorBar -Dsurefire.failIfNoSpecifiedTests=false test` passes.

## 2026-11-01 - Ctrl+Right bar-side cursor placement

Ctrl+Right now uses the same bar-side visual anchor as Ctrl+Left, including at the closing bar. A subsequent Ctrl+Left therefore moves to the preceding bar rather than returning to the bar just reached. Consecutive Ctrl+Right jumps preserve the anchor and recognize consecutive bars. `TestCursorBar` verifies rendered placement and movement in both directions.

## 2026-11-01 - Mouse cursor placement

An unmodified left click in edit mode selects the staff under the pointer and snaps the cursor to the nearest insertion position and staff pitch. Layered staff overlap keeps the focused staff when possible; clicks outside staff bounds leave the cursor unchanged. The cursor uses staff-local horizontal positions and displays at the corresponding component coordinate. Mouse positioning clears any bar anchor, makes the cursor visible, and avoids keyboard-style viewport jumps. `TestCursorMouse` covers staff selection, snapping, pitch, note insertion, ignored clicks, viewport stability and bar-anchor clearing. `mvn -pl Macchiato-gui -am test`: 209 tests passed.

## 2026-11-01 - Cursor placement after preceding elements

The cursor still identifies the insertion slot by the following element, but its marker is drawn immediately after the preceding element. Note and rest extents exclude duration spacing, while barlines and other symbols use their glyph widths. Mouse clicks select the nearest displayed insertion slot. Ctrl+Left recognizes a cursor already displayed after a bar regardless of how it reached that slot, and Ctrl+Right handles a cursor immediately before a bar. Cursor tests cover rendering, mouse selection and insertion, as well as bar navigation. `mvn -pl Macchiato-gui -am test`: 211 tests passed.


## 2026-11-21 - Standard Swing Action System Architecture Refactoring

### Problem
The legacy action handling model in `Macchiato-gui` suffered from several design issues violating the Open-Closed Principle (OCP):
1. **Monolithic interfaces**: Huge `*Actions` interfaces (`FileActions`, `EditActions`, `NotesActions`, `ViewActions`, `StaffActions`, `InsertActions`, `ToolsActions`, `HelpActions`, `KeyActions`). Adding any action required changing multiple files across the repository.
2. **Growing God object**: `NoopGuiActions` implemented every single action interface with dozens of empty stubs just to satisfy component initialization.
3. **Fragile wiring**: `ApplicationContext.installKeyboardActions` manually bound ~150 lines of KeyStrokes to string IDs and anonymous `AbstractAction` closures forwarding to `KeyActions`.
4. **Boilerplate menu building**: Menus each contained hundreds of lines creating `JMenuItem`s, assigning mnemonics/accelerators, and wiring action listener callbacks manually.

### Architecture & Solution
A modular, extensible action architecture adhering to standard Swing conventions was introduced in `net.cadrian.macchiatogui.gui.action`:

1. **`ActionId`**: Centralized registry of action ID constants (preserving exact legacy string IDs such as `"cursorLeftBar"`, `"enterNote"`, `"noteDurationEight"` to guarantee 100% backward compatibility with tests like `TestCursorBar`).
2. **`BaseAction`**: Abstract base extending `AbstractAction` providing fluent builders for mnemonic, accelerator, description, icon, and secondary keystrokes.
3. **`EditorAction`**: Abstract base extending `BaseAction` for score-scoped actions. Automatically tracks the active `ScoreEditor`, enables/disables itself based on editor presence and validity, and provides `actionPerformed(ActionEvent e, ScoreEditor editor)`.
4. **`StubAction`**: Lightweight, permanently disabled `BaseAction` used as placeholders for unimplemented menu items, maintaining the exact NoteWorthy Composer (NWC) menu hierarchy without bloated code.
5. **Concrete Action Classes**:
   - `CursorMoveAction`: Unified handler for all 8 cursor directions (`UP`, `DOWN`, `LEFT`, `RIGHT`, `LEFT_BAR`, `RIGHT_BAR`, `HOME`, `END`) including primary arrow keys and numeric keypad secondary shortcuts.
   - `StaffNavigateAction`: Unified handler for staff jumping (`PREVIOUS` / `NEXT` staves via Page Up / Page Down).
   - `UndoAction` / `RedoAction`: Bound to Ctrl+Z / Ctrl+Y, tracks editor `canUndo()` / `canRedo()`.
   - `EnterNoteAction` / `EnterChordAction`: Enter / Ctrl+Enter score insertion.
   - `RemoveLeftElementAction` / `RemoveChordNoteAction`: Backspace / Ctrl+Backspace score deletion.
   - `SelectNoteDurationAction`: Whole, Half, Quarter, 8th, 16th, 32nd notes (1-6 & Numpad 1-6).
   - `SelectAccidentalAction`: Natural, Flat, Sharp accidentals (7-9 & Numpad 7-9).
   - `ZoomAction`: Zoom in, out, and reset.
   - `ToggleViewerModeAction`, `ToggleLayeringModeAction`, `ToggleMuteStaffAction`: Toolbar toggle actions.
   - `PlayPauseScoreAction`, `StopScoreAction`: Score playback control.
   - Frame actions: `NewFileAction`, `OpenFileAction`, `SaveFileAction`, `SaveFileAsAction`, `SaveAllFilesAction`, `QuitAction`, `ShowFileInfoAction`, `ShowFileHistoryAction`, `ShowOptionsAction`, `ShowAboutAction`.
6. **`ActionRegistry`**:
   - Central registry for action lookup (`get(id)`).
   - Manages editor focus lifecycle: dispatches `setActiveEditor(ScoreEditor)` to all registered `EditorAction`s.
   - Installs keyboard shortcuts: binds all primary and secondary keystrokes into Swing `InputMap` and `ActionMap` automatically from the registered actions.
7. **Streamlined Menus**:
   - `FileMenu`, `EditMenu`, `ViewMenu`, `StaffMenu`, `InsertMenu`, `NotesMenu`, `ToolsMenu`, `HelpMenu` refactored to clean declarative lists directly adding registered actions (`add(reg.get(...))`).
8. **Decoupling and Cleanup**:
   - Replaced `NoopGuiActions` with minimal `DefaultToolBarActions` (25 lines) to keep toolbar state queries (`isViewerMode()`) functional across `Cursor`, `ScoreEditor`, `StaffEditor`, and `MultiBarRestStartElement` without invasive changes.
   - Deleted all 10 obsolete monolithic action interfaces (`FileActions`, `EditActions`, `ViewActions`, `StaffActions`, `InsertActions`, `NotesActions`, `ToolsActions`, `HelpActions`, `KeyActions`, `NoopGuiActions`).

### Verification
- Added comprehensive unit tests in `net.cadrian.macchiatogui.gui.action.TestActionRegistry`: testing registration, lookup, missing action exceptions, stub disabled state, initializer completeness, `EditorAction` lifecycle enable/disable, and keybinding installation.
- Ran full test suite via `./compile.sh` and targeted maven runs with `-DargLine="-Djava.io.tmpdir=..."`:
  - 219 tests executed across `Macchiato` and `Macchiato-gui`, 0 failures, 0 errors.
  - Backward compatibility verified with existing keyboard and cursor tests (`TestCursorBar`, `TestNoteInsert`, `TestNoteRemove`, `TestChordNote`).

### Follow-up (same day): F11/F5/F6/ESC key bindings lost

After the refactor, the `F11` (toggle Viewer Mode), `F5` (play/pause) and
`F6`/`Esc` (stop) shortcuts silently stopped working.

**Root cause**: those actions (`ToggleViewerModeAction`, `ToggleLayeringModeAction`,
`ToggleMuteStaffAction`, `PlayPauseScoreAction`, `StopScoreAction`) were implemented
as plain `BaseAction` and each called `setEnabled(false)` in its constructor, but
*nothing ever re-enabled them*. Swing key bindings do not fire a disabled
`AbstractAction` (`SwingUtilities.notifyAction` checks `isEnabled()`), so the
accelerators were looked up but discarded. By contrast, the cursor/staff/undo/…
actions already worked because they extend `EditorAction`, whose enabled state is
driven by `ActionRegistry.setActiveEditor(editor)` (dispatched from both the
`MainFrame` tab-change listener and `ScoreEditor.focusGained`).

In the pre-refactor code these four shortcuts were not gated by the action's
enabled state at all: they were always-enabled anonymous `AbstractAction`s that
checked the *toolbar button*'s enabled state inside `actionPerformed`
(`viewerMode.isEnabled()`, `playPauseButton.isEnabled()`, `stopButton.isEnabled()`).

The Runnables supplied by `MainFrame.initActions()` already reproduce those guards
(`if (playPauseButton.isEnabled()) …`, `if (stopButton.isEnabled()) …`), so the only
missing piece was the action-level enablement.

**Fix**: the five actions now extend `EditorAction` (the `BaseAction` subclass the
refactor built precisely for score-scoped, editor-presence-gated actions) instead
of `BaseAction`, and override `actionPerformed(ActionEvent, ScoreEditor)` instead
of `actionPerformed(ActionEvent)`. The `setEnabled(false)` constructors are gone —
`EditorAction` already starts disabled and re-enables itself via `setActiveEditor`.
This restores the exact pre-refactor semantics (bindings active while a tab/editor
is open; the toolbar non-open guards still live in the Runnables) and additionally
makes the corresponding `View`/`Staff` menu items enable/disable correctly, which
they never did even before the refactor.

Verification: `mvn -pl Macchiato-gui -am test` — 219 tests, 0 failures, 0 errors.
