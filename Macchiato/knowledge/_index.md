---
type: Index
okf_version: "0.3"
title: "Macchiato Knowledge Index"
description: "This folder contains all knowledge for the Macchiato sub-project (the MIDI filter/processor), organized by topic. "
---


This folder contains all knowledge for the **Macchiato** sub-project (the MIDI
filter/processor), organized by topic. **Read this file first** when starting
work on `Macchiato/`.

The public **wiki** (`../macchiato.wiki/`, a separate git repo) contains user
guides for both tools plus the canonical language reference. Start users at
`Home.md`; Macchiato user pages are `Macchiato-Installation.md`,
`Macchiato-Usage.md`, `Macchiato-Tutorial.md`, `Macchiato-Examples.md`, and
`Macchiato-FAQ.md`. The canonical language reference remains
`{Syntax,Semantics,Design}.md`. This knowledge base summarizes and orients;
the wiki is authoritative for user documentation and the DSL itself.

---

# Startup Reading Order

## 1. Context
- `context/overview.md` — What Macchiato is, purpose, users, status

## 2. Architecture
- `architecture/overview.md` — Two-stage interpreter, data flow, dependencies
- `architecture/pipeline.md` — Parse → Simplify → Run in detail
- `architecture/package-map.md` — Package tree and key classes
- `architecture/language.md` — DSL summary (defer to wiki for full spec)

## 3. Rules
- `rules/working-agreement.md` — Design first, log discipline, coding style
- `rules/knowledge-maintenance.md` — OKF frontmatter, headings, links, Mermaid, export

## 4. Reference
- `reference/file-locations.md` — Quick lookup table

---

# Investigation Log (`log/`)

All past and future design investigations live here as individually loadable
files, sorted by ISO date prefix (`YYYY-MM-DD-<description>.md`). Append after
each fix; never rewrite. See `log/README.md` for the convention.

---

# Suggestions? Add here

When you document a discovery not covered above, update this index.