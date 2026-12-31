---
type: Log
title: "2026-12-31 — Marker position uses staff position rules"
description: "MarkerElement now uses StaffEditor.getStaffPositionY, matching notes for 1-6 line staves."
---

**Status: DONE — 2026-12-31**

- `MarkerElement.draw` calls `staff.getStaffPositionY(pos)` so marker
  positions follow the same staff-line-zero rules as notes on all staff types.
