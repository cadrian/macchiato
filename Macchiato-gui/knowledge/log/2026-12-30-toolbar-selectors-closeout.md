---
type: Log
title: "2026-12-30 — Notes toolbar selectors Step 3: docs and gap closeout"
description: "Closed out the Notes toolbar selectors plan by updating toolbar, rendering, action, package, and gap-analysis docs and re-exporting the HTML knowledge base."
---

**Status: DONE — 2026-12-30**

- Updated `nwc/note-toolbar.md` with implemented item-color and notehead selector status plus the three-section notehead menu and mnemonics.
- Updated `architecture/rendering-pipeline.md`/`action-system.md`/`package-map.md` for `NoteGlyph`/`NoteheadIcon`/`NoteheadMenu`, `ItemColorButton`/`NoteheadButton`, selector edit paths, always-visible mnemonics, and `NoteheadShape` glyph mapping.
- Closed `context/gap-analysis.md` Notehead shapes, Color highlighting, and Notes toolbar rows.
- Moved the plan to `plans/completed/2026-12-30-notes-toolbar-selectors.md`.
- Verification: focused selector/notehead tests -> 17 tests, 0 failures; `mvn -q -pl Macchiato-gui -am test` -> 550 tests, 0 failures; re-exported docs with `bin/export_doc.sh`.
