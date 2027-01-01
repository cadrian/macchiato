---
type: Architecture
title: "Macchiato-gui — Layout Engine"
description: "How ScoreLayout turns musical events into time slices and uses constraint relaxation to compute horizontal positions and staff geometry."
---

# Layout problem

The layout engine must position musical events so that:

1. Events at the same time on different staves align horizontally.
2. Events on the same staff keep minimum horizontal separation, including
   wider gaps between consecutive barlines.
3. Time slices are spaced left to right according to their content widths and
   lyric overhangs.
4. Brace, bracket, and connected-bar staff groups reserve left-hand columns.
5. Staff heights accommodate declared boundaries and lyrics, and layered staves
   share vertical space.
6. The result fits the `ScoreEditor` preferred size and the header components.

# Pipeline

```mermaid
flowchart TD
    BUILD["ScoreLayout constructor"] --> TIMEMAP["Build TimeSlice map by start time + next edges"]
    BUILD --> GROUPING["StaffGrouping.compute"]
    TIMEMAP --> SOLVE["ScoreLayout.solve(startx, starty)"]
    SOLVE --> INIT["Set initial slice positions from min widths"]
    INIT --> OUTER["Outer relaxation loop"]
    OUTER --> INTRA["Reverse intra-slice passes"]
    INTRA --> INTER["Forward inter-slice passes"]
    INTER --> CHECK{"Changed?"}
    CHECK -->|yes| OUTER
    CHECK -->|no| DONE["Solved TimeSlice positions"]
    DONE --> APPLY["layout.apply + setSizes on EDT"]
    APPLY --> GEOMETRY["Staff heights, Y positions, layered reconciliation, headers"]
```

`ScoreLayout` is constructed with the `ScoreEditor`, both headers, the staff
list, viewer mode, and zoom. The constructor builds a `TreeMap` of `TimeSlice`
objects keyed by start tick: every drawable event is added to its time slice,
and adjacent model elements on a staff create `next` edges between slices.
`StaffGrouping.compute` derives brace/bracket/connect-bar groups from staff
"with next" flags and assigns non-overlapping symbol columns.

`solve(startx, starty)` initializes each slice position cumulatively from the
left margin, group indent, and each slice's minimum width, then relaxes
constraints. The solved positions are applied on the EDT by
`layout.apply(timeSlices)` and `layout.setSizes(...)`.

`ScoreEditorLayoutScheduler` coalesces editor layout requests and exposes a
package-private request counter used by tests; `TestSelectionEditBenchmark`
(skipped when `tmp/sol-score.nwctxt` is absent) prints EDT/settle timings and
layout-request counts for selection duration/accidental/step edits. Its
wall-clock output is diagnostic only, not a correctness assertion. During bulk
editor rebuild/initial fill, `ScoreEditor.isRebuilding()` suppresses the
per-element `StaffEditor.refresh()` relayout queue; the bulk pass schedules one
final layout request instead of hundreds/thousands of redundant EDT runnables.
`ScoreEditor.rebuildStaff(index)` / `NoteEditorBuider.fillStaff` rebuild only
one staff view tree for edits that affect a single staff (such as selection
duration changes), while the subsequent layout solve still aligns all staves.

# Constraint relaxation

```mermaid
flowchart TD
    A["ScoreLayout.solve()"] --> PRE["Build per-slice MusicalEvents + TimeSlices solver graphs once"]
    PRE --> B["changedIndex = 0, outerIteration = 0"]
    B --> C["Intra-slice: t from end down to changedIndex"]
    C --> D["reset() then solve loop, shared iteration cap"]
    D --> E["Track width change -> changedIndex"]
    E --> F["Inter-slice: t from changedIndex forward"]
    F --> G["reset() then solve loop, shared iteration cap"]
    G --> H{"Any change and changedIndex < nt?"}
    H -->|yes, under outer cap| C
    H -->|no or outer cap nt+1| I["Return time slices"]
```

## Intra-slice constraints

`MusicalEventsConstraintsSolver` builds a `ConstraintNode` per event in one
time slice. It creates:

- **Group position** constraints across staves for comparable event types
  (`Bar`, `Clef`, `Keysig`, `Timesig`, `PositionedMusical`, `Tempo`,
  `Dynamic`, `Ending`, `InstrumentChange`, `Mpc`, `Text`, `SustainPedal`, and
  others). Only the last same-type event per staff represents that staff, and
  representatives broadcast through `MusicalEventsConstraintGroupPosition` to
  a shared group maximum instead of pairwise comparisons. Before adding these
  groups, the solver builds a per-staff representative type-order graph and
  accepts an acyclic priority-ordered subset: structural anchors (`Bar`,
  `Timesig`, `Keysig`, `Clef`) win over lower-priority types when staves order
  the same types differently, preventing a positive MinDistance/GroupPosition
  cycle.
- **Minimum distance** constraints between events on the same staff
  (`MusicalEventsConstraintMinDistance`), including the next element's left
  overhang (accidentals drawn left of the anchor or left-shifted seconds).
- **Bar minimum distance** constraints between consecutive barlines on the same
  staff (`MusicalEventsConstraintBarMinDistance`), giving a wider gap than the
  generic rule.

Solver graphs are built once per `ScoreLayout.solve` call (one
`MusicalEventsConstraintsSolver` and one `TimeSlicesConstraintsSolver` per
slice) and reused across outer relaxation passes. Before each pass,
`reset()` restores node positions from the current event/slice positions and
clears shared group maxima; there is no constraint-graph reallocation per
outer iteration. The solver iterates `ConstraintNode.solve()` until no node
moves or until the shared `SLICE_SOLVER_MAX_ITERATIONS` (200) guard logs a
bailout warning.

## Inter-slice constraints

`TimeSlicesConstraintsSolver` / `TimeSlicesConstraintLayout` enforce spacing
between a slice and its `next` slices:

- Same-staff overlap is a **hard** constraint.
- Cross-staff overlap is a **soft** constraint.
- Event right extents include preferred width and lyric overhang; next-slice
  left extents include lyric left overhang and the positioned element's
  accidental/notehead left overhang (`getLeftOverhang`).
- Slice positions are **monotonic**: a constraint may grow a position, never
  shrink it. Growth below `MONOTONIC_SPACING_EPSILON` (0.5) is ignored to
  avoid rounding noise. This prevents soft/hard constraint oscillation on
  uneven multi-staff scores.

## Positioned-element layout

`PositionedMusicalElementConstraintsSolver` is a deterministic, compute-only
layout helper: its constructor takes a `Config` (items, zoom, extra note and
accidental spacing) and `Sinks` (grouped `SideSinks` for up/down/rest item and
duration assignments), resolves stem direction, splits noteheads into up/down
sides, and runs `ChordLayout` to compute stem X positions, accidental columns,
and extra note spacing. There is no iterative solve pass or iteration cap; the
helper runs when a positioned element refreshes its internal layout before
drawing. `PositionedMusicalElement.getLeftOverhang(viewerMode, zoom)`
exposes how far accidentals or left-shifted noteheads extend left of the
anchor so spacing constraints reserve that space without moving the anchor
column.

# Staff geometry

`setSizes(...)` computes heights, Y positions, and preferred sizes:

- Staff height comes from `StaffProperties.BoundaryTop` / `BoundaryBottom`
  when declared; otherwise a fixed fallback based on zoom is used.
- Lyrics add extra top/bottom height when present.
- Layered staves share a vertical band and are reconciled so their contents
  align without clipping.
- Staff labels are normally centered on their own staff; when a brace/bracket
  group has exactly one label, it is centered across the whole group.
- The staves header and the editor itself receive their preferred sizes; the
  bars header receives its width/height while its bar positions and numbers are
  derived from the focused staff's elements and refreshed on focus changes and
  after layout apply.

# Known failure modes and guards

- **Contradictory constraints**: duplicate closing barlines once required both
  same-position alignment and minimum separation. `NoteEditorBuider` now adds a
  closing bar only from the model's explicit closing bar/bar elements.
- **Conflicting cross-staff type order**: a single-staff edit can shift its
  slices relative to other staves, so one staff orders `Dynamic -> Bar` while
  another orders `Bar -> Dynamic` in the same slice. Aligning both types across
  staves while enforcing both per-staff MinDistances creates a positive cycle
  that grows positions until the bailout guard. The solver now drops
  conflicting lower-priority group alignment (structural anchors win) so the
  remaining constraint graph is acyclic.
- **Non-monotone oscillation**: soft inter-slice constraints previously allowed
  shrinking, letting them fight hard constraints. The solver now only grows
  positions.
- **Runaway loops**: all three loops have explicit caps with warning logs via
  the shared `solveSlice` helper and named constants
  (`SLICE_SOLVER_MAX_ITERATIONS = 200`, `OUTER_SOLVER_MARGIN = 1`, outer cap
  `nt + 1`).

Relevant investigations: `log/2026-07-02-beam-rendering-investigation-hang-discovered.md`,
`log/2026-07-06-real-world-multi-staff-file-hits-the-flagged-soft-constraint-bug.md`,
`log/2026-07-05-ending-bar-real-fix-replacing-the-earlier-band-aid.md`, and
`log/2026-12-29-architecture-refactoring-step-5a-cross-staff-conflict.md`.
