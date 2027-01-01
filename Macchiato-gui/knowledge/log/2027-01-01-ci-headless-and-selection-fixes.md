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

# CI log size

- Added `Macchiato-gui/src/test/resources/logback-test.xml` (root `warn`, same
  as `Macchiato/src/test/resources/logback-test.xml`). Without it, test logs
  were ~11 MB / 54k DEBUG lines per Gitea run; with it, a full `./ci.sh` log
  is ~63 KB. Large logs stress Gitea's SQLite log storage (`SQLITE_BUSY` seen
  earlier) and the task UI.

# PMD workflow

- `pmd.yml` failed on Gitea before the SARIF step: `pmd-github-action@v2`
  internally uses `upload-artifact@v4`, which act rejects with
  `GHESNotSupportedError`. The scan itself succeeded.
- Replaced the action-based workflow with a portable Maven run:
  `mvn -B -ntp -pl Macchiato,Macchiato-gui pmd:pmd` (report-only, same
  `resources/ruleset.xml` via the parent POM). Drops GitHub-only SARIF upload.
  Local run: BUILD SUCCESS, reports in each module's `target/pmd.xml`.
- Runner images lack Maven, so `pmd.yml` also installs `maven` when missing
  (same conditional apt step as `ci.yml`).
- Bare `pmd:pmd` on `Macchiato-gui` needs the sibling `Macchiato` artifact,
  absent from the runner's Maven repo; the workflow now runs
  `mvn -B -ntp -pl Macchiato,Macchiato-gui -am -DskipTests package pmd:pmd`
  (verified with `~/.m2/repository/net/cadrian/macchiato` hidden).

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
- Gitea CI run #66: Maven `BUILD SUCCESS` in 35.6 s, Macchiato 4,
  Macchiato-gui 716 (9 environment-dependent skips), Macchiato-doc 4; its
  downloaded log ended abruptly in `Post actions/checkout` after 96 s while
  the Gitea UI showed red at ~18 min. Cause not proven yet; the 11 MB log is
  the main suspect with Gitea's SQLite backend.
