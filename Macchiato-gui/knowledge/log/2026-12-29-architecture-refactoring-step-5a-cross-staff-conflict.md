---
type: Log
title: "Architecture refactoring step 5a: break conflicting cross-staff alignment cycles"
description: "Status: DONE — 2026-12-29 (prevent positive MinDistance/GroupPosition cycles when staves order aligned types differently)"
---

**Status: DONE — 2026-12-29**

# Root cause

Latest `log.txt` showed repeated `musicalEventsSolver` bailouts at slices
`342720` and `1542240`, then the outer `ScoreLayout.solve` cap (839 outer
iterations) and a `5,003,197 px` preferred width.

A single-staff edit shifts that staff's later time slices relative to the other
staves. At `342720` this produced:

- Staff 0 order: `SustainPedal, Dynamic, Bar, SustainPedal, Chord`
- Staff 1 order: `Bar, Dynamic, DynamicVariance, Chord`

`MusicalEventsConstraintMinDistance` enforced `Dynamic < Bar` on one staff and
`Bar < Dynamic` on the other, while `MusicalEventsConstraintGroupPosition`
aligned both `Bar` and `Dynamic` across staves to shared maxima. This is a
positive cycle with no fixed point; positions grew every pass until the guard.

# What changed

- `MusicalEventsConstraintsSolver` now builds a representative type-order graph
  per slice and selects an acyclic, priority-ordered subset of cross-staff
  alignment groups before adding `MusicalEventsConstraintGroupPosition`.
- Structural anchors (`Bar`, `Timesig`, `Keysig`, `Clef`, multi-rest bars) win
  over lower-priority types when staves order the same types differently; the
  conflicting lower-priority group is skipped with a debug log.
- Non-conflicting slices keep identical cross-staff alignment behavior.
- Added `TestLayoutConstraintConflict`:
  - conflicting reversed `Dynamic`/`Bar` order terminates with compact layout and
    preserves bar alignment;
  - consistent order preserves alignment of both Bar and Dynamic.
- Verified the actual `Symphoman-0-TEST.nwctxt` 4-insert repro: 0 bailouts;
  layout returned to ~19 ms after edits with normal positions (~6.6k px).
- Updated `architecture/layout-engine.md` constraint-conflict section.

# Verification

- `mvn -pl Macchiato-gui -Dtest=TestLayoutConstraintConflict test` -> 2 tests, 0 failures.
- `mvn -pl Macchiato-gui test` -> 416 tests, 0 failures, 0 errors
  (one transient `TestSustainPedalInsert` failure on the first run; immediate
  rerun passed).
- `./bin/export_doc.sh` succeeded.
