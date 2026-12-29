---
type: Log
title: "Architecture refactoring step 21 increment 4: solver configuration record"
description: "Status: DONE — 2026-12-29 (PositionedMusicalElementConstraintsSolver takes Config and Sinks/SideSinks records instead of 9-10 positional parameters)"
---

**Status: DONE — 2026-12-29**

# What changed

- Replaced the two 9/10-parameter
  `PositionedMusicalElementConstraintsSolver` constructors with one constructor
  taking:
  - `Config(items, zoom, extraNoteSpace, extraAccidentalSpace)` (with a 3-arg
    convenience constructor defaulting extra accidental spacing to 0);
  - `Sinks(up, down, rest)` using nested `SideSinks(items, durations)` records
    and a `SideSinks.NOOP`/`Sinks.NOOP` fixture.
- Updated `PositionedMusicalElement.refreshLayout` and `TestChordLayout` calls.
- Preserved deterministic layout ordering, spacing, and stem/flip calculations.
- Updated `architecture/layout-engine.md` and `architecture/package-map.md`.

# Verification

- `mvn -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestChordLayout test` -> 17 tests, 0 failures.
- `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 434 tests, 0 failures, 0 errors.
- `./bin/export_doc.sh` succeeded.
