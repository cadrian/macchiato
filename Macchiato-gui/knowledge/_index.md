---
type: Index
okf_version: "0.3"
title: "Macchiato-gui Knowledge Index"
description: "This folder contains all project knowledge organized by topic. "
---


This folder contains all project knowledge organized by topic. **Read this file first** when starting work on Macchiato-gui.

---

# Startup Reading Order

## 1. Project Context
- `context/vision.md` — Why this project exists, NWC spirit, goals
- `context/roadmap.md` — WIP checklist, improvement ideas, backlog
- `context/gap-analysis.md` — NWC vs Macchiato element compatibility matrix

## 2. NWC Reference (What We Emulate)
- `nwc/overview.md` — What NWC is, versions, pricing, capabilities
- `nwc/features.md` — Feature inventory by category (compatibility checklist)
- `nwc/file-formats.md` — *.nwc, *.nwctxt, *.mid formats
- `nwc/objects.md` — Score object types and their properties
- `nwc/keyboard-shortcuts.md` — NWC keyboard-centric interaction patterns
- `nwc/note-toolbar.md` — NWC notes toolbar button ordering and Macchiato-gui availability
- `nwc/user-community.md` — Forum, plugins, ecosystem
- `nwc/macchiato-gap.md` — **Honest NWC vs Macchiato-gui feature comparison** (the full gap matrix)

## 3. Architecture
- `architecture/overview.md` — Technology stack, dependencies, data flow
- `architecture/package-map.md` — Package tree and key classes
- `architecture/layout-engine.md` — Constraint-solving layout engine
- `architecture/rendering-pipeline.md` — ScoreLayout → paint path
- `architecture/action-system.md` — Swing action architecture (2026-11-21 refactor)
- `architecture/selection-model.md` — range selection, boundary anchor/end, per-element `isSelected()`
- `architecture/parsing-pipeline.md` — nwctxt → parser → model → editor builder

## 4. Rules & Constraints
- `rules/working-agreement.md` — Design first, then implement
- `rules/coding-style.md` — Java 21, imports, KISS, GPL headers
- `rules/build-gotchas.md` — exec:java chaining, fonts, PMD
- `rules/solver-safety.md` — Iteration caps, monotonicity
- `rules/knowledge-maintenance.md` — OKF frontmatter, headings, links, Mermaid, export

## 5. Task-Specific Guides
- `rules/task-guides/layout-hang.md`
- `rules/task-guides/beam-rendering.md`
- `rules/task-guides/staff-clipping.md`
- `rules/task-guides/file-parsing.md`
- `rules/task-guides/drawing-perf.md`

---

# Investigation Log

All past and future design investigations live in the [`log/`](log/index.html) directory, as individually loadable files sorted by ISO date prefix.

---

# Plans

- [`plans/active/`](plans/active/index.html) — Currently active plans awaiting implementation
- [`plans/completed/`](plans/completed/index.html) — Finished plans with full design rationale

---

# Reference

- `reference/file-locations.md` — Quick lookup table
- `reference/known-issues.md` — Known limitations, debugging tips, future work
