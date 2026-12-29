---
type: Log
title: "Architecture refactoring step 21 increment 1: element metadata and construction specs"
description: "Status: DONE — 2026-12-29 (ElementStyle, NoteHeadSpec/AccidentalMark/GraceKind, LayoutSpec and ArcPlacement replace long element constructors and boolean flags)"
---

**Status: DONE — 2026-12-29**

# What changed

- Added named element metadata types:
  - `ElementStyle(color, visibility, wide)` with `ElementStyle.of(VisibleElement)`
    replaces repeated element superclass triples.
  - `NoteHeadSpec` immutable record + fluent builder replaces the three
    7/8/9-parameter `NoteHeadItem` constructors.
  - `AccidentalMark` (NONE, NORMAL, COURTESY) replaces nullable accidental +
    courtesy boolean pairs.
  - `GraceKind` (NONE, GRACE) replaces normal/grace booleans for noteheads and
    slur/tie arcs.
  - `PositionedMusicalElement.LayoutSpec` groups stem/layout extras and
    replaces the two long positioned-element constructors.
  - `ArcPlacement` (ABOVE, BELOW) replaces forced-direction `Boolean` values on
    `SlurTieArc` and `SlurTieLinker`.
- Updated element subclasses, `NoteEditorBuider`, `StaffEditor`,
  `MultiBarRestStartElement`, and focused rendering tests to use the named
  metadata/specs; no behavior or rendering output changed.
- Added courtesy-accidental metadata coverage in `TestNoteHeadItem`.
- Updated `architecture/rendering-pipeline.md` and
  `architecture/package-map.md` for the new metadata types.

# Verification

- `mvn -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestNoteHeadItem,TestChordLayout,TestSlurTieDraw,TestSlurTieArc,TestCursorMouse,TestNonWideAnchor test` -> 34 tests, 0 failures.
- `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 433 tests, 0 failures, 0 errors.
- `./bin/export_doc.sh` succeeded.
