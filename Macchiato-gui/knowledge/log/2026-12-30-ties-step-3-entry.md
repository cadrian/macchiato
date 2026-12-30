---
type: Log
title: "2026-12-30 — Ties Step 3: armed entry and chord-member ties"
description: "Aligned armed tie note entry and dialog insertion with canonical per-notehead tie flags while preserving chord-member tie behavior."
---

**Status: DONE — 2026-12-30**

- `EditAddArticulatedNote` now uses `SoundingElement.setAllTies` (per-notehead flags) instead of the legacy whole-element `tie` boolean.
- `ScoreEditor.insertNote` dialog path uses `setAllTies(true)` when tie is armed.
- `EditAddArticulatedChordNote` already wrote only the new member's per-notehead tie; preserved.
- Updated armed-entry test to assert canonical `isTie(0)` and legacy flag remains false.
- Verification: `TestScoreEditorEditing`, `TestTieStepZero`, `TestChordNote`, `TestEditModelSync` (47 tests) pass.
