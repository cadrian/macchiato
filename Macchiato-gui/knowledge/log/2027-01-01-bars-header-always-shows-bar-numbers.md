---
type: Log
title: "2027-01-01 — Editor bars header always shows bar numbers"
description: "Editor bars header no longer hides measure numbers when PageSetup.BarNumbers is NONE; the setting now only controls decoration and printing."
---

**Status: DONE — 2027-01-01**

# Cause

`ScoreEditorBarsHeader.drawContent` returned early when
`PageSetup.BarNumbers == NONE` (the model default), so the editor header drew
only bar lines and no measure numbers.

# Changes

- Removed the early return when `BarNumbers.NONE`; the editor header always
  draws measure numbers. `BarNumbers.PLAIN`/`CIRCLED`/`BOXED` still control the
  optional decoration, and printing continues to honor `NONE`.
- Extended `TestBarsHeaderCurrentStaff` with a rendering check that a header
  under `BarNumbers.NONE` matches the `PLAIN` render and contains dark text
  pixels inside the first measure interval.
- Updated `architecture/rendering-pipeline.md` to document this behavior.

# Verification

- `mvn -q -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestBarsHeaderCurrentStaff test` -> pass (4 tests).
- `mvn -q -pl Macchiato-gui -Dmacchiato.test=true test` -> 741 tests, 0 failures, 0 errors.
- Docs regenerated with `bin/export_doc.sh`.
