---
type: Log
title: "2026-12-30 — Accidental completion (double, courtesy, tied carryover)"
description: "Completed double-accidental actions, courtesy toolbar/hotkey/entry state, and tie-aware pitch carryover across barlines."
---

**Status: DONE — 2026-12-30**

- Double sharps/flats: `NOTE_ACCIDENTAL_DOUBLE_FLAT` and `NOTE_ACCIDENTAL_DOUBLE_SHARP` now use `SelectAccidentalAction` instead of stubs; existing model/parser (`x`/`v`)/rendering/toolbar/selection/`.mgz` support verified with tests.
- Courtesy accidentals: added toolbar parentheses button, `(` shortcut via `SelectCourtesyAction`, next-entry courtesy state, and `EditCourtesyAccidentals`. With a selection, a missing accidental becomes parenthesized natural; toggling an existing courtesy keeps the accidental and removes parentheses. Entry paths (`EditAddNote`, articulated/chord edits, dialog insert) carry courtesy through.
- Tied notes across barlines: added `TiePitchTracker` shared by `StaffPlaybackTimeline` and `ScorePlayerVisitor`. A tied continuation with no stored accidental carries the source alteration across bar/key changes; explicit continuation accidentals still display and override; carried alterations do not leak to later notes.
- Docs: updated `architecture/{rendering-pipeline,parsing-pipeline,playback-pipeline,action-system,package-map}.md`, `context/gap-analysis.md`, `nwc/features.md`; moved plan to `plans/completed/`.
- Tests added/updated: `TestAccidentalParsing`, `TestNoteEntryShortcuts`, `TestNoteEntryButtons`, `TestScorePlayerVisitor`, `TestStaffPlaybackTimeline`, `TestMgzScore`.

Verification: `mvn -q -pl Macchiato-gui test` -> `Tests run: 524, Failures: 0, Errors: 0, Skipped: 0`.
