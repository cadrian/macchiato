---
type: Log
title: "Architecture refactoring step 20: split DocExporter into pipeline stages"
description: "Status: DONE — 2026-12-29 (DocExporter split into frontmatter, link, Mermaid, TOC, page-template and HTML helpers with focused tests)"
---

**Status: DONE — 2026-12-29**

# What changed

- Split `DocExporter` into package-private pipeline helpers under
  `Macchiato-doc`:
  - `FrontmatterParser`: OKF frontmatter parsing/unquoting.
  - `LinkResolver`: target maps, href/src rewriting, bare wiki names, and
    Markdown reference linkification with titles.
  - `MermaidTransformer`: fenced Mermaid block to `.mermaid` container.
  - `TocBuilder`: heading ids, slug uniqueness, hierarchical TOC injection.
  - `PageTemplate`: CSS, page wrapper, breadcrumbs, OKF header, and Mermaid
    bootstrap script.
  - `HtmlSupport`: shared escaping, plain-text, and entity decoding helpers.
- `DocExporter` now orchestrates only file walking, target building, rendering,
  stage calls, and writes.
- Added focused exporter tests:
  - `TestMermaidTransformer` for single/multiple block conversion and
    non-Mermaid code preservation.
  - `TestLinkResolver` for knowledge/bare href rewriting and title linkification
    outside `<pre>` blocks.
- Verified generated HTML is byte-identical to the pre-refactor export before
  the knowledge documentation update.
- Updated `rules/knowledge-maintenance.md` export contract.

# Verification

- `mvn -pl Macchiato-doc -Dmacchiato.test=true test` -> 4 tests, 0 failures.
- `./bin/export_doc.sh` succeeded; exported HTML matched the pre-refactor
  baseline before the knowledge update.
- `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 432 tests, 0 failures,
  0 errors on rerun (initial run hit the existing transient EDT/layout focus
  race in `TestSustainPedalInsert.downPedalInsertedBeforeFirstElement`).
