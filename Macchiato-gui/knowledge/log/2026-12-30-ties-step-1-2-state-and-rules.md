---
type: Log
title: "2026-12-30 — Ties Steps 1-2: tie state normalization and editing rules"
description: "Normalized legacy/per-notehead tie state and made tie editing require matching target positions with no-op behavior on unmatched selections."
---

**Status: DONE — 2026-12-30**

- Step 1: normalized legacy whole-element ties with per-notehead state (`isTieEffective`, effective `hasAnyTie`/`isFullyTied`, `setAllTies` clearing legacy flag, Chord secondary helper); `EditTieSelection` and `EditSlurTie` snapshot/restore legacy tie and clear legacy before applying per-notehead targets.
- Step 2: single selection now ties only noteheads matching the next tieable sounding element; rests/multi-rests stop the search and grace notes are skipped. Multi-selection keeps pairwise matching and existing clear-all toggle semantics. Unmatched ties are no-ops (no model mutation, no undo/dirty).
- Verification: targeted tie/editor suites pass (`TestTieStepZero`, `TestScoreEditorEditing`, `TestEditModelSync`, `TestChordNote`, `TestSlurTieDraw`). Full suite saw one unrelated layout NPE race in `TestScoreEditorEditing`; that class passes alone.
