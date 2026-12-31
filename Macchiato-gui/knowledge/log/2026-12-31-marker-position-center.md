---
type: Log
title: "2026-12-31 — Marker position 0 anchored at staff center"
description: "MarkerElement vertical placement now uses the staff center as position zero."
---

**Status: DONE — 2026-12-31**

- `MarkerElement.draw` anchors `Pos:0` at the vertical center of the staff
  and offsets from there with `EditorUtils.getPosition`.
