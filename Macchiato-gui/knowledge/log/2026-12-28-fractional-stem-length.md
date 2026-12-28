---
type: Investigation Log
title: "Fractional Stem Length Parsing"
description: "Fixing nwctxt import failure on StemLength=11.5."
---

# Issue

Loading a real nwctxt score failed on:

`|Note|Dur:8th|Pos:-1|Opts:Stem=Down,StemLength=11.5,Beam=End`

`StemLength` was parsed with `getInteger` and stored as `Integer`, rejecting
NWC's fractional staff-position stem lengths.

# Fix

- `SoundingElement.stemLength` is now nullable `Float`.
- Parser uses `getFloat` for `Opts:StemLength`.
- `.mgz` reads/writes it as a float.
- `NoteDialog` uses a 0.5-step double spinner and stores a `Float`.
- `PositionedMusicalElement` computes stem lengths as `double`, preserving
  fractional lengths during drawing and slur/tie anchoring.

Verified with `TestStemLengthParsing`; full suite **371 tests, 0 failures, 0 errors**.
