---
type: Log
title: "Architecture refactoring step 9: dynamic automation uses shared timeline"
description: "Status: DONE — 2026-12-29 (DynamicAutomationPlanner consumes StaffPlaybackTimeline entries, no MIDI behavior change)"
---

**Status: DONE — 2026-12-29**

# What changed

- Updated `DynamicAutomationPlanner.plan(Staff)` to obtain element index,
  model element, and written start/end ticks from `StaffPlaybackTimeline`
  entries instead of walking `staff.getElementsCount()` itself.
- Preserved dynamic/hairpin run detection, sample ticks, and automation curves
  exactly.
- Updated `architecture/playback-pipeline.md` score conversion/automation
  overview.
- No MIDI output or feature behavior changed.

# Verification

- `mvn -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestDynamicMidiRendering,TestAutomationTimeline,TestStaffPlaybackTimeline test` -> 13 tests, 0 failures.
- `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 422 tests, 0 failures,
  0 errors on rerun (initial run hit the existing transient EDT/layout focus
  race in `TestEditModelSync`).
- `./bin/export_doc.sh` succeeded.
