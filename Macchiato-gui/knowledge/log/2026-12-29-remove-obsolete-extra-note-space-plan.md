---
type: Log
title: "Remove obsolete extraNoteSpace plan"
description: "Status: DONE — 2026-12-29 (removed the stale active extraNoteSpace plan; the feature was already implemented and wired through LayoutSpec/solver Config)"
---

**Status: DONE — 2026-12-29**

# What changed

- Removed `plans/active/incorporate-extra-note-space-layout.md` and the now-empty
  `plans/active/` directory.
- Updated `_index.md` Plans section to keep the active link marked “(none
  currently)” and list `plans/completed/`.
- `DocExporter` now synthesizes an empty `plans/active/index.html` and includes
  the `active/` link in the plans index when no active plan directory exists.
- Re-exported documentation.

# Why

`extraNoteSpace` was already implemented: `SoundingElement` stores/parses it,
`PositionedMusicalElement.LayoutSpec` passes it into
`PositionedMusicalElementConstraintsSolver.Config`, the solver computes
`solverExtraNoteSpace`, and `PositionedMusicalElement` applies it to drawing,
width, overhang, cursor edge and slur/tie anchors. See
`log/2026-08-10-better-accidental-computation-avoid-noteheads.md`; earlier
completed plans also explicitly identified this active plan as leftover work to
ignore.

# Verification

- `bin/export_doc.sh` succeeded; generated plans index now lists only completed
  plans, and no active-plan link remains in the knowledge index.
