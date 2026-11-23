---
type: Log
title: "2026-07-03 — Build note (not a code bug): font failed to load via bare exec:java"
description: "User hit IOException: Problem reading font data running the CLI Maven command from earlier. "
---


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

# Root cause confirmed via diagnostic output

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

# Proposed fix — awaiting confirmation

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

# Implemented (user confirmed convention #1, "furthest note wins")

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

# "Nothing changed" after applying the fix — likely stale build, not a logic bug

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

# Stem-direction fix confirmed correct, but a separate bug remains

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

# Re-added diagnostics (more complete this time, user confirmed "proceed")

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

# Correction — earlier stem-direction fix was dead code; found the real mechanism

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

# Corrected fix — awaiting confirmation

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

# Implemented (user confirmed)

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

# Implemented (user confirmed both)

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

# Implemented (user confirmed)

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
