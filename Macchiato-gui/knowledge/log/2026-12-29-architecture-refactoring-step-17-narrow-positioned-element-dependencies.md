---
type: Log
title: "Architecture refactoring step 17: narrow positioned view element dependencies"
description: "Status: DONE — 2026-12-29 (positioned note/rest element family takes MusicFont directly instead of ApplicationContext)"
---

**Status: DONE — 2026-12-29**

# What changed

- Narrowed the positioned note/rest element family from `ApplicationContext`
  to the only collaborator they used, `MusicFont`:
  - `AbstractPositionedMusicalItem`, `NoteHeadItem` (all constructors),
    `RestItem`, and `PositionedMusicalElement` (both constructors).
- Updated composition points (`NoteEditorBuider`, `StaffEditor`, and
  `MultiBarRestStartElement` child construction) to pass the music font.
- Updated positioned-element tests to construct with the music font.
- Kept `ApplicationContext` as the application composition root.
- Preserved glyph lookup, sizing, layout, and rendering output exactly.
- Updated `architecture/rendering-pipeline.md` fonts/glyphs and
  `architecture/package-map.md` element/context dependency notes.

# Verification

- `mvn -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestNoteHeadItem,TestChordLayout,TestSlurTieDraw,TestCursorMouse,TestBarElementStrokes,TestNonWideAnchor,TestMusicFont,TestScoreFonts test` -> 41 tests, 0 failures.
- `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 428 tests, 0 failures, 0 errors.
- `./bin/export_doc.sh` succeeded.
