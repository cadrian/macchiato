---
type: Log
title: "2027-01-01 — Bars header focused-staff regression tests"
description: "Added regression coverage for bars header updates across keyboard and mouse focus changes and gotoBar with misaligned measures."
---

**Status: Phase 2 DONE — 2027-01-01**

Plan: `plans/active/2027-01-01-bars-header-follows-focused-staff.md`.

# Changes

- Added `TestBarsHeaderCurrentStaff` with a 4/4 upper staff and 3/4 lower
  staff whose internal bar positions differ:
  - initial header matches the focused staff;
  - `nextStaff` / `previousStaff` update header bar count, positions, and
    numbers without a new layout request;
  - mouse-click focus updates the header data through the shared focus path;
  - `gotoBar` resolves the measure against the newly focused staff's bars.

# Verification

- `mvn -q -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestBarsHeaderCurrentStaff test` -> 3 tests, 0 failures.
- `mvn -q -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestBarsHeaderCurrentStaff,TestMeasureCounter,TestGotoBar,TestPointerVisibility,TestViewportAnchorController,TestPlayHighlight test` -> pass.
- `mvn -q -pl Macchiato-gui -Dmacchiato.test=true test` -> 740 tests, 0 failures, 0 errors.
- Docs regenerated with `bin/export_doc.sh`.
