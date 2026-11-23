---
type: Log
title: "2026-09-03 — Grace notes: layout (zero written time) + rendering (small notes) + NWC-like playback"
description: "Dur:8th,Grace parsed into the (then dead) GRACE articulation; nothing consumed it. "
---


# Problem
`Dur:8th,Grace` parsed into the (then dead) `GRACE` articulation; nothing consumed it. The grace kept its full written duration in the builder (`time +=`) and in the player, so the staff drifted and bars desynced across staves (user-observed on halloween2023-d01, staff durations diverging).

# NWC semantics (measured on the user's NWC MIDI export, halloween2023-d01.mid, 192 ticks/quarter)
Around `|Note|Dur:8th,Grace,Slur|Pos:6` before a Half:
- Grace ON exactly at the main note's written beat, sounds **1/4 of its written value** (8th → 24 ticks = a 32nd)
- Main note ON delayed by exactly the grace length; grace OFF == main ON (contiguous: the slur's full-value effect comes free)
- Grace takes **zero written time**: the main note's written end and everything after are unshifted (next event at beat+384+96 exactly), so staves stay in sync
- Grace velocity = normal (no boost)

# Layout (mechanism A, user-specified)
- `NoteEditorBuider`: a grace note/chord does not advance `time` — it gets the same `startTime` as the element that follows it, lands in the same `TimeSlice`, and the events solver's MinDistance pushes the main note right by the grace's width. Cross-staff group alignment (last same-type event per staff = the main note) makes the main notes move together in all staves. Graces are excluded from beam and tuplet groups and from the main slur/tie chains.
- Verified headlessly on halloween2023-d01: grace at 141120 (= bar + main Half start), following elements at written times, staff 0 total end 171360 == staffs 1-3.

# Rendering
- `NoteHeadItem`: new `grace` flag (`GRACE_SCALE` 0.65, user-approved); notehead/accidental glyphs, widths and stem-position X computed at 65% zoom; staff-relative Y unchanged.
- `PositionedMusicalElement`: `setGrace` scales the stem length and thickness and the flag glyph.
- **Grace slurs are separate from main slurs** (user-specified): a slurred grace gets its own small arc (`SlurTieArc` with `grace=true`) to the element that follows it; main slur chains skip grace notes entirely. The grace slur is always drawn **below** unless `Opts:Slur` forces up (NWC behaviour); its geometry (clearance, height, thickness) is scaled by `GRACE_SCALE`. Pending grace slurs are flushed to the next note/chord element (grace→grace chains link each grace to the next), dropped on rests/multi-rests/staff end.

# MIDI playback (`ScorePlayerVisitor`)
- Grace branch in `visitNote`/`visitChord`: sounds `soundingLength(element, max(1, written/4))` (so a slurred grace plays its full short value, staccato even shorter), starts at `timestamp + graceDelay`, does not advance `timestamp`; `graceDelay` accumulates the stolen time.
- The next real note/chord starts at `timestamp + graceDelay` (head stolen), its written end unchanged (`timestamp + duration`), then `graceDelay` resets. Grace chains split the stolen window in order. Rests drop a pending delay. `resetTimestamp` also resets `graceDelay`.

# Known limitations / future work
- Unslurred graces get the 3/4 rule on their (already short) sounding length → tiny gap before the main note; NWC's exact behavior for unslurred graces unmeasured — fine-tune later.
- Play-highlight window of a grace uses its full written duration (element metadata), slightly long; harmless v1.
- A pending grace delay is dropped (not shifted) if a rest/bar follows the grace.
- Grace slur vs main slur collision is free in the default case (main slur opposite the stem, grace slur below); a forced-up grace slur can still collide — accepted v1.
- Grace chords with Dur2 play both stem sets at the same grace length (degenerate case, not in real files).

# Verification
`mvn -pl Macchiato-gui test`: 160 tests, 0 failures (new: grace steals time from the following note, grace chain window split, zero written time; grace slur direction rules; grace notehead 65% scaling).

# Follow-up (same day): beamed grace notes
The user's file now beams its two graces together (`Dur:8th,Grace,Slur ... Beam=First` / `Beam=End`). Playback needed no change: the re-exported NWC MIDI shows exactly our chain model — each grace gets its own 24-tick slot back-to-back (5376, 5400) and the main Half starts at 5424 (sum of the stolen window), everything later unshifted. User confirmed Macchiato already sounded right.

Rendering: grace notes now beam **with their own group, never mixed with main notes** (user-specified). `NoteEditorBuider` keeps a separate `currentGraceBeamGroup` behind a shared `attachBeamGroup` helper (the old note/chord beam switch duplication is factored into it, with a null-guard on `Beam=End` without an open group). `analyzeBeamGroups` already computed per-group stem directions for grace groups (all-grace groups resolve their own "furthest note wins" direction). The beam thickness is scaled by `GRACE_SCALE` for grace groups (`drawStem`); grace slur arcs stay per-pair (grace→grace, grace→main) under the beam, matching the file's `Grace,Slur` markers.

Verified headlessly on the updated file: both graces share one beam group, distinct from all main-note groups, at the same time slice as the main Half; staff 0 end unchanged (171360). `mvn -pl Macchiato-gui test`: 160 tests, 0 failures.

# Follow-up 2 (same day): grace slur chains — one arc beyond the beam
User correction: consecutive slurred graces share ONE slur (not per-pair arcs), drawn **beyond the grace beam** — above it if the beam goes up, below it if it goes down.

- `NoteEditorBuider.flushGraceSlurs` now emits a single chain arc from the first slurred grace to the element that follows the last one (`chainElements` = all graces + target); the `GraceSlur` record carries the first grace's effective stem direction and extreme position. A mid-chain unslurred grace closes the arc at the next element (same chain semantics as main slurs).
- `SlurTieArc.isAbove` for grace arcs: forced direction wins; otherwise the arc is on the beam's own side (`sourceStemUp` → above, stems-down → below); stemless graces default to below. This refines the earlier "always below" rule recorded above.
- `PositionedMusicalElement.computeChainConstraints`: for grace elements whose stem is on the arc side, the clearance allowance grows from ~0.75 space to the full stem+beam extent (`graceBeamClearanceSpaces`: scaled stem length + beam thickness + margin), so the arc is lifted beyond the beam instead of cutting through it.

`mvn -pl Macchiato-gui test`: 160 tests, 0 failures (grace slur direction test updated to the beyond-the-beam rule).

# Follow-up 3 (same day): grace slur chain bug — flush fired too early
User reported still seeing one slur per grace. Root cause: `flushGraceSlurs` was called unconditionally at the start of every note/chord visit, so the first slurred grace flushed an arc to the *next grace* before that grace could extend the chain (grace1→grace2, then grace2→main: two arcs).

Fix: the flush is skipped when the new element is itself a slurred grace (`targetExtendsChain`), so the chain keeps growing; it is only emitted when a non-slurred-grace element (the main note, an unslurred grace, or nothing via the rest/multi-rest resets) ends it. Verified headlessly on the updated file: grace1 out=1, grace2 out=0, main Half in=2 (the single grace-chain arc + the pre-existing main slur from the preceding 16th group, which correctly skips the graces). `mvn -pl Macchiato-gui test`: 160 tests, 0 failures.

# Follow-up 4 (same day): beamed grace slur starts at the beam
User refinement: when the source grace is beamed, the slur's starting point is the beam (the stem's other extremity), not the notehead. `computeSlurTieAnchors` now returns a `graceBeamAnchor` (stem-tip position and stem X, mirroring `drawStem`'s tip geometry, zero-width so the arc starts exactly at the stem) for grace SLUR arcs when the source grace has a beam group and a stem on the arc side. Unbeamed graces keep the notehead anchor; the target anchor is unchanged. `mvn -pl Macchiato-gui test`: 160 tests, 0 failures.
