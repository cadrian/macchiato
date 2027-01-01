---
type: Log
title: "2027-01-01 — Wiki restructure phase 5: exporter compatibility and repo links"
description: "Updated the wiki HTML exporter to skip GitHub wiki special pages, added exporter tests, and aligned README and knowledge references with the restructured wiki."
---

**Status: DONE — 2027-01-01**

Plan: `plans/active/2027-01-01-wiki-user-guides.md` (Phase 5).

# Changes

- `Macchiato-doc` `DocExporter`:
  - skips `_Sidebar.md` and `_Footer.md` in target collection and export
    traversal so GitHub wiki navigation files are not exported as pages or
    listed in the generated wiki page listing;
  - updated the root export label to "Wiki — User guides and Macchiato DSL
    reference".
- Added `TestDocExporter`: builds a temporary `macchiato` + sibling
  `macchiato.wiki`, exports, and verifies:
  - wiki pages and links are exported (`Home`, `Page`,
    `Macchiato-Usage`);
  - `_Sidebar.md`/`_Footer.md` are neither exported nor listed;
  - cross-repository wiki links from knowledge pages resolve;
  - the root page carries the updated wiki label.
- Updated `README.md` with links to the project wiki, per-tool user guides,
  installation pages, release downloads, and development overview.
- Updated repository knowledge/doc references to the restructured sibling wiki
  (`../macchiato.wiki/`):
  - `Macchiato/knowledge/_index.md`, `context/overview.md`,
    `architecture/language.md`, `reference/file-locations.md`,
    `rules/working-agreement.md`, `Macchiato/AGENTS.md`;
  - `Macchiato-gui/knowledge/reference/file-locations.md`;
  - root `AGENTS.md`.
- Corrected the language summary's `NOTE_ON` argument order to
  `NOTE_ON(channel, pitch, velocity)` and noted case-sensitive `Event` fields.

# Verification

- `mvn -B -ntp -pl Macchiato-doc test`: 5 tests, 0 failures
  (`TestDocExporter` added; existing tests green).
- Full `./ci.sh`: 4 (Macchiato) + 716 (Macchiato-gui) + 5 (Macchiato-doc),
  BUILD SUCCESS.
- Re-exported `docs/html` via `bin/export_doc.sh`; verified generated wiki
  listing excludes `_Sidebar`/`_Footer`, all guide pages are exported, and the
  updated root label/links appear.
