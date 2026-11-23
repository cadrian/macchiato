---
type: Task Guide
title: "Task Guide: Layout or Positioning Issues"
description: "Task guide for diagnosing layout hangs: reading order and key things to check."
---


# Read in this order

1. `knowledge/log/` - Search for "layout", "constraint", "hang"
2. `gui/editor/layout/ScoreLayout.java`
3. `gui/editor/constraint/MusicalEventsConstraintsSolver.java`
4. `gui/editor/constraint/TimeSlicesConstraintsSolver.java`
5. `gui/editor/constraint/ConstraintNode.java`
6. `gui/editor/layout/TimeSlice.java`

# Key things to check

- Iteration caps on `while` loops
- Contradictory constraints
- Monotonicity of constraints

# Related log entries

- `2026-07-02-layout-hang-duplicate-bar.md` — root cause of the infinite loop
- `2026-07-06-multi-staff-soft-constraint.md` — non-monotone cross-staff constraints
- `2026-07-03-staff-height-properties.md` — height computation
