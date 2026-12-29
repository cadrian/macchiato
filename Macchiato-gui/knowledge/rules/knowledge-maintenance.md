---
type: Rule
title: "Knowledge Maintenance"
description: "How to keep the Macchiato-gui knowledge base OKF-conformant and export-clean: frontmatter, headings, links, diagrams, logs, and regeneration."
---

# Frontmatter (OKF)

Every `.md` knowledge file starts with an OKF frontmatter block delimited by
`---` lines:

```yaml
---
type: Architecture
title: "File Title"
description: "One-sentence summary."
---
```

- Required keys are `type`, `title`, and `description`.
- The bundle-root `_index.md` additionally declares `okf_version: "0.3"`.
- `title` is the human-readable page title, with inline Markdown removed.
- `description` is a genuine one-sentence summary; never just a copy of `title`.
- `type` follows the directory:

  | Directory | type |
  |---|---|
  | `_index.md` | `Index` |
  | `context/` | `Context` |
  | `architecture/` | `Architecture` |
  | `rules/` | `Rule` |
  | `rules/task-guides/` | `Task Guide` |
  | `log/` | `Log` |
  | `reference/` | `Reference` |
  | `nwc/` | `NWC Reference` |
  | `plans/` | `Plan` |

- Do not duplicate the title as a body heading; the exporter renders the
  frontmatter title and description as the OKF header before the TOC.

# Headings and structure

- Top-level body sections start at `#`; subsections use `##`, then `###`, and
  so on.
- Do not hand-write a table of contents. `bin/export_doc.sh` generates it from
  the headings.
- Prefer structural Markdown: headings, lists, tables, and fenced code blocks.

# Links

- Reference other knowledge files with bare backtick paths relative to the
  knowledge root, e.g. `` `architecture/overview.md` ``. The exporter turns
  these into links labeled with the target file's frontmatter title.
- Use a full relative path when the base name is ambiguous, e.g.
  `` `log/scroll-blit-scrolling.md` `` vs
  `` `plans/completed/scroll-blit-scrolling.md` ``.
- Directory links in `_index.md` are explicit Markdown links to `index.html`,
  e.g. `[plans/active/](plans/active/index.html)`.

# Diagrams (Mermaid)

- Use ` ```mermaid` fenced code blocks for diagrams and schemas.
- Keep each diagram next to the section it illustrates.
- Replace hand-drawn ASCII diagrams with Mermaid when moving or editing them.
- Do not hand-write HTML or asset references for rendering; the exporter embeds
  and renders Mermaid offline.

# Logs and plans

- Log entries live at `log/YYYY-MM-DD-<description>.md` with `type: Log`.
- Plans live under `plans/active/` or `plans/completed/` with `type: Plan`.
- Generated `plans/active/` and `plans/completed/` listings order dated plans
  newest-first by their `YYYY-MM-DD` filename prefix; undated plans follow
  alphabetically. The listing notes that order and shows each dated plan's ISO
  date; dates are generated from filenames in the listing page only, not added
  to plan files. When `plans/active/` has no plan directory, the exporter still
  generates an empty active listing and links it from the plans index.
- When adding, removing, or renaming a file, update the relevant `_index.md`.

# Export

- Never edit `docs/html` directly; it is generated.
- After any knowledge change, run `bin/export_doc.sh`.
- `DocExporter` runs a staged pipeline: `FrontmatterParser` parses OKF
  frontmatter, `LinkResolver` resolves/rewrites internal links and titles,
  `MermaidTransformer` converts fenced Mermaid blocks, `TocBuilder` injects
  heading ids/tables of contents, and `PageTemplate` supplies page CSS,
  breadcrumbs, OKF headers, and Mermaid bootstrap; `HtmlSupport` holds shared
  escaping/entity helpers.
- Exporter tests cover Mermaid block conversion and link rewriting; keep the
  generated HTML unchanged when refactoring these stages.
- Sanity checks: no raw frontmatter in HTML, no raw `.md` link labels, and no
  broken internal links or duplicate heading ids.

## Documentation conventions

- Do not put dates in gap-analysis titles; git history records when changes happened.

- Maintain a single honest feature gap analysis at `context/gap-analysis.md`; do not duplicate it under `nwc/`.
