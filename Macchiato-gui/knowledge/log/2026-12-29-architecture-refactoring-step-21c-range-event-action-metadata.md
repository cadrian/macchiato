---
type: Log
title: "Architecture refactoring step 21 increment 3: range/event records and action metadata"
description: "Status: DONE — 2026-12-29 (RampSpec/NoteSpan plus ActionMetadata, ToggleBinding and IntBinding replace long playback and action constructor parameter lists)"
---

**Status: DONE — 2026-12-29**

# What changed

- Added `DynamicAutomationPlanner.RampSpec` grouping ramp start/end and
  previous/next dynamic marks; `addRamp` now takes the record.
- Added `ScorePlayerVisitor.NoteSpan` grouping pitch, start, sounding end, chain
  end, tie continuation, and velocity factor; `playNote` now takes the record.
- Added action metadata/binding records:
  - `ActionMetadata(id, name, mnemonic, accelerator)` with an `EditorAction`
    constructor that applies mnemonic/accelerator/description.
  - `ToggleBinding(BooleanSupplier, Consumer<Boolean>)` and
    `IntBinding(IntSupplier, IntConsumer)` with null-safe state helpers.
- Migrated `SlurTieAction`, `StemDirectionAction`, `NoteAttributeAction`,
  `NoteDotAction`, and `HairPinAction` constructors to metadata + bindings;
  updated `MainFrame` construction sites.
- Added registry test coverage for metadata application and bindings.
- Preserved all playback, action enablement, shortcut, menu, and toggle behavior.
- Updated `architecture/playback-pipeline.md`, `architecture/action-system.md`,
  and `architecture/package-map.md`.

# Verification

- `mvn -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestDynamicMidiRendering,TestScorePlayerVisitor,TestStaffPlaybackTimeline,TestAutomationTimeline test` -> 31 tests, 0 failures.
- `mvn -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestActionRegistry,TestEnterNoteAction test` -> 15 tests, 0 failures.
- `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 434 tests, 0 failures, 0 errors.
- `./bin/export_doc.sh` succeeded.
