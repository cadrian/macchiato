---
type: Log
title: "2026-12-31 — Selection view-to-model index mapping"
description: "Selection commands now map view-staff element indices via each view element's model reference instead of assuming viewIndex-1, fixing plugins/other items after multi-rest bars."
---

**Status: DONE — 2026-12-31**

- Root cause of Ctrl+Shift+Up/Down moving the NEXT element after selecting a
  plugin: selection helpers converted view indices with `modelIndex = viewIndex - 1`.
  That only holds without extra view-only elements. The Nocturne score contains
  many `RestMultiBar` entries, each producing two view elements
  (`MultiBarRestStartElement` + `MultiBarRestEndElement`) for one model element,
  so the mapping shifted by the number of multi-rests and moved a later element.
- Added `StaffEditor.modelElementAt` / `modelInsertionIndexForViewIndex` and a
  `ScoreEditor` mapping helper; selection operations (move, duration, sounding
  elements, rest-chords, rhythmic elements, visible elements) now use the view
  element's actual `getModelElement()` reference.
- Also fixed view/model index conversions for element insertion/removal,
  articulation-note edits, special endings, sustain pedals, chord note edits,
  and cursor placement after insertion when multi-rests shift view indices.
- Added regression test with a multi-rest before a plugin user object: selecting
  the plugin and moving it changes the plugin's `Pos` while the following note
  stays unchanged. Full suite: 706 tests pass.

Verification: `mvn -pl Macchiato-gui test` — 706 tests, 0 failures/errors.
