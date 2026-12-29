---
type: Log
title: "Architecture refactoring step 10: tempo and MPC automation use shared timeline"
description: "Status: DONE — 2026-12-29 (TempoAutomationPlanner and MpcAutomationPlanner consume StaffPlaybackTimeline entries)"
---

**Status: DONE — 2026-12-29**

# What changed

- Updated `TempoAutomationPlanner.plan(Staff)` to iterate
  `StaffPlaybackTimeline` entries for element index, model element, and tick.
- Updated `MpcAutomationPlanner.plan(Staff)` to use
  `StaffPlaybackTimeline` entries for element and start tick.
- Preserved sample ticks, tempo-variance ramps, MPC curves, and all MIDI output
  behavior.
- Updated `architecture/playback-pipeline.md` automation overview.
- Only `ScorePlayerVisitor` still walks staff elements directly.

# Verification

- `mvn -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestTempoVarianceMidi,TestMpcMidi,TestStaffPlaybackTimeline,TestDynamicMidiRendering test` -> 19 tests, 0 failures.
- `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 422 tests, 0 failures, 0 errors.
- `./bin/export_doc.sh` succeeded.
