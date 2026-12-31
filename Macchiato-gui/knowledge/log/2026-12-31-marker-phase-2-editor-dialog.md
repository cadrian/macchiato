---
type: Log
title: "2026-12-31 — Marker Phase 2: editor marker and editing UI"
description: "Added MarkerElement editor marker, MarkerDialog, and insert/edit action wiring."
---

**Status: PHASE 2 DONE — 2026-12-31**

- `MarkerElement`: edit-only hidden-color marker with small editor width,
  hidden in viewer/print, non-layout in print mode.
- `MarkerDialog`: Articulation/Slur/Triplet target checkboxes, position
  spinner, visibility/color panel.
- `InsertMarkerAction` replaces the insert stub; existing markers edit through
  Properties using the same dialog.
- Tests `TestMarkerElement` and marker dialog coverage in `TestDialogPanels`.
- Full suite passes: 648 tests.
