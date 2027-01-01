---
type: Log
title: "2027-01-01 — CI fixes: X11/fontTools packages and selection lookup"
description: "Fixed the CI runner environment for headless GUI and PDF tests, and removed layout-position races from StaffEditor.isSelected, the initial cursor, and TestRestEntry."
---

**Status: DONE — 2027-01-01**

Follow-up to `log/2027-01-01-ci-automatic-tests.md`.

# CI environment

- `.github/workflows/ci.yml` installs `maven xvfb libxext6 libxi6
  libxrandr2 libxrender1 libxtst6 fontconfig fonts-dejavu-core
  python3-fonttools` before running `./ci.sh`. The Gitea runner job image
  (`node:20-bookworm`) had neither the X11 AWT client libs/fonts nor the
  `fontTools` module used by `PythonFontToolsConverter` for PDF export.
- Verified on Gitea: 715/716 GUI tests passed; the remaining error was the
  flaky `TestScoreEditorEditing.moveSelectionShiftsNotesAndChordsAndRestoresSelection`.

# Test races

- `StaffEditor.isSelected(MusicalElement)` mapped the element to its view index
  with `Collections.binarySearch` on `getPosition()`. After `rebuild()`, new
  view elements have position 0 until the async layout applies, so the search
  result is undefined and the test failed only when layout lost the race.
  Selection is index-based; use `elements.indexOf(element)` instead.
- `ScoreEditor` constructor called `computePreferredSize()` (starts the async
  layout worker mutating element positions) before initializing the cursor with
  `cursor.setPosition(...)`, which snaps to element positions and anchors the
  cursor. Race could anchor the cursor past the clef (wrong insertion index in
  `TestSustainPedalInsert`, wrong view element in `TestScoreEditorEditing`).
  Initialize the cursor with `cursor.restorePosition(..., 0, ...)` before
  starting layout.
- `TestRestEntry` asserted post-layout cursor positions inside the same EDT
  event that triggered the edit, before the layout callback could run; split
  into EDT actions with `editor.awaitLayout()` between them.
- Local `./ci.sh`: 4 + 716 + 4 tests, BUILD SUCCESS. 8 repeated full
  `Macchiato-gui` JUnitCore runs clean.
