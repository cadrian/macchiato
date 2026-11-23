---
type: Log
title: "2026-11-22 — Repo AGENTS.md clean-up"
description: "The repo-root AGENTS.md had drifted after the knowledge base was reorganized into Macchiato-gui/knowledge/. "
---


# Context

The repo-root `AGENTS.md` had drifted after the knowledge base was reorganized
into `Macchiato-gui/knowledge/`. It still referenced the pre-migration files
(`design.md`, `ARCHITECTURE.md`, `gap_analysis.md`, `peon-plan/`), carried
harness-specific wording, and pinned volatile hard facts (test counts, JDK patch
paths, line counts).

# Change

- Rewrote root `AGENTS.md` to be a durable, harness-agnostic repo-orientation
  file: AIDD as a mandatory top-level discipline, two-subproject distinction,
  current packages, build/run commands, and pointers into
  `Macchiato-gui/knowledge/`.
- Removed stale/volatile facts and the duplicated task reading map (now owned by
  `knowledge/rules/task-guides/`).
- Fixed `knowledge/reference/file-locations.md`, which still pointed Design Notes
  at the deleted `Macchiato-gui/design.md`; now points at `knowledge/log/` and
  `knowledge/architecture/`.

# Not fixed (flagged)

- `knowledge/_index.md` "Investigation Log" section has a few filename references
  that drift from actual log files. Left for a follow-up pass.