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
- `context/gap-analysis.md` — **Honest NWC vs Macchiato-gui feature gap analysis** (full matrix + element compatibility)

## 2. NWC Reference (What We Emulate)
- `nwc/overview.md` — What NWC is, versions, pricing, capabilities
- `nwc/features.md` — Feature inventory by category (compatibility checklist)
- `nwc/file-formats.md` — *.nwc, *.nwctxt, *.mid formats
- `nwc/objects.md` — Score object types and their properties
- `nwc/keyboard-shortcuts.md` — NWC keyboard-centric interaction patterns
- `nwc/note-toolbar.md` — NWC notes toolbar button ordering and Macchiato-gui availability
- `nwc/user-community.md` — Forum, plugins, ecosystem
- `nwc/scripting.md` — Lua scripting, Object Plugin API, `nwcut` user tools, console tools, discovery, and differences

## 3. Architecture (general → detailed)
- `architecture/overview.md` — System context, layers, runtime model, threading, main flows
- `architecture/parsing-pipeline.md` — nwctxt import, mgz load/save, model source of truth, editor build, edit sync
- `architecture/layout-engine.md` — Time slices, constraint relaxation, staff geometry, solver guards
- `architecture/rendering-pipeline.md` — Paint path, element drawing, headers, overlays, dirty repaint
- `architecture/printing-and-page-layout.md` — Paged print/PDF projection, Print Preview, direct printing and PDF export
- `architecture/playback-pipeline.md` — MIDI messages, automation planners, sequencers, play highlight
- `architecture/action-system.md` — Registry actions, menus, keyboard bindings, dialogs, toolbar state
- `architecture/selection-model.md` — Per-staff range state, boundary semantics, painting, cross-staff preservation
- `architecture/package-map.md` — Package dependency map, responsibilities, and key-class reference (most detailed)

## 4. Rules & Constraints
- `rules/working-agreement.md` — Design first, then implement
- `rules/coding-style.md` — Java 21, imports, KISS, GPL headers
- `rules/build-gotchas.md` — exec:java chaining, fonts, PMD
- `rules/ci.md` — GitHub/Gitea CI workflows, runner packages, PMD job, test timing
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
