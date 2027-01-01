---
type: Log
title: "2027-01-01 — Bars header focused-staff docs and closeout"
description: "Updated architecture docs for focused-staff bars header derivation, moved the plan to completed, and exported the knowledge HTML."
---

**Status: DONE — 2027-01-01**

Plan: `plans/completed/2027-01-01-bars-header-follows-focused-staff.md` (Phase 3).

# Changes

- `architecture/rendering-pipeline.md`: documented that the bars header derives
  bar lines/numbers from the focused staff's `StaffEditor.getBars()` via
  `MeasureCounter`, refreshing on focus changes and after layout apply before
  viewport anchor restore.
- `architecture/layout-engine.md`: clarified that the bars header receives
  sizing while its bar data comes from the focused staff.
- `architecture/package-map.md`: updated the header component description.
- Added an Outcome section to the plan and moved
  `plans/active/2027-01-01-bars-header-follows-focused-staff.md` to
  `plans/completed/`.

# Verification

- `./bin/export_doc.sh` succeeded and regenerated `docs/html`.
- Full `Macchiato-gui` test suite from Phase 2: 740 tests, 0 failures,
  0 errors.
