---
type: Log
title: "2026-12-31 — Marker position follows vertical selection move"
description: "MarkerElement now renders model position and Ctrl+Shift+Up/Down changes it."
---

**Status: DONE — 2026-12-31**

- `MarkerElement.draw` now computes its vertical position from the model's
  `Pos` value using `EditorUtils.getPosition`.
- Added selection-move coverage in `TestMarkerElement`.
