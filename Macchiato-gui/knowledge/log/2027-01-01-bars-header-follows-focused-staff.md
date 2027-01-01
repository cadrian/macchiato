---
type: Log
title: "2027-01-01 — Bars header follows the focused staff"
description: "Header bar count, bar lines, and measure numbers now derive from the focused staff's elements and refresh on focus changes and layout apply."
---

**Status: Phase 1 DONE — 2027-01-01**

Plan: `plans/active/2027-01-01-bars-header-follows-focused-staff.md`.

# Changes

- `ScoreEditorBarsHeader.setTimeSlices(List<TimeSlice>)` replaced by
  `updateForStaff(StaffEditor)`, which reads `StaffEditor.getBars()` directly
  and keeps the existing leading dummy entry, dedup rule, and
  `MeasureCounter` numbering (starting bar and excluded bars).
- `ScoreLayout.apply` no longer pushes solved time slices to the header.
- `ScoreEditor.applyLayoutResult` refreshes the header from the focused staff
  after `layout.setSizes` and before viewport anchor restore.
- `ScoreEditor.focusStaff` refreshes the header, covering keyboard staff
  navigation, `setFocusedStaff`, initial focus, and mouse click focus (which
  bypasses `setFocusedStaff`).
- Removed the now-unused `timeSlices` parameter from
  `ScoreEditor.applyLayoutResult` and its scheduler call site.

# Verification

- `mvn -q -pl Macchiato-gui -am compile -DskipTests` -> pass.
- `mvn -q -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestMeasureCounter,TestGotoBar,TestPointerVisibility test` -> pass.
- `mvn -q -pl Macchiato-gui -Dmacchiato.test=true test` -> 737 tests, 0 failures, 0 errors.
- Docs regenerated with `bin/export_doc.sh`.
