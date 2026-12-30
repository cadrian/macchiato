---
type: Log
title: "2026-12-30 — Ties Step 4: rendering and playback consistency"
description: "Enforced same-pitch tie arc validity in linking/rendering and added mismatched-tie and explicit-accidental playback coverage."
---

**Status: DONE — 2026-12-30**

- `SlurTieLinker` now only creates tie arcs when at least one source notehead position matches the target notehead; whole-element and partial ties both use target pitch matching.
- `PositionedMusicalElement` all-position tie shortcut now requires identical source/target anchor positions before drawing a single arc.
- Added tests: mismatched all-position tie draws no arc; mismatched tie does not extend playback chain; explicit accidental on tied continuation overrides carried pitch.
- Verification: 71 focused tests pass (`TestSlurTieDraw`, `TestScorePlayerVisitor`, `TestTieStepZero`, `TestScoreEditorEditing`, `TestEditModelSync`).
