---
type: Rule
title: "Knowledge Maintenance"
description: "How to keep the Macchiato knowledge base OKF-conformant and export-clean: frontmatter, headings, links, diagrams, logs, and regeneration."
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
  | `log/` | `Log` |
  | `reference/` | `Reference` |
  | `log/README.md` | `Reference` |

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
- Use a full relative path when the base name is ambiguous.
- Directory links in `_index.md` are explicit Markdown links to `index.html`.

# Diagrams (Mermaid)

- Use ` ```mermaid` fenced code blocks for diagrams and schemas.
- Keep each diagram next to the section it illustrates.
- Replace hand-drawn ASCII diagrams with Mermaid when moving or editing them.
- Do not hand-write HTML or asset references for rendering; the exporter embeds
  and renders Mermaid offline.

# Logs

- Log entries live at `log/YYYY-MM-DD-<description>.md` with `type: Log`.
- `log/README.md` explains the convention; keep it in sync when the convention
  changes.
- When adding, removing, or renaming a file, update `_index.md`.

# Export

- Never edit `docs/html` directly; it is generated.
- After any knowledge change, run `bin/export_doc.sh`.
- Sanity checks: no raw frontmatter in HTML, no raw `.md` link labels, and no
  broken internal links or duplicate heading ids.
