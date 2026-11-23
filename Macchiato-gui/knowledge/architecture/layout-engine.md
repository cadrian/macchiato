---
type: Architecture
title: "Macchiato-gui — Layout Engine"
description: "The layout engine must position musical elements such that:"
---

# Constraint Solving Architecture

## Problem Space

The layout engine must position musical elements such that:
1. Elements at the same time position across staves are aligned
2. Elements maintain minimum distances from each other
3. Bars, clefs, and other symbols are properly spaced
4. Beams connect notes correctly
5. Staff height accommodates all content

## Solution Approach

**Constraint Relaxation**: Iteratively apply constraints until convergence

```java
// In ScoreLayout.solve()
do {
    // Intra-slice: position elements within each time slice
    for each timeSlice:
        while (musicalEventsSolver.solve()) { ... }
    
    // Inter-slice: position time slices relative to each other
    for each timeSlice:
        while (timeSlicesSolver.solve()) { ... }
} while (anyChange)
```

```mermaid
flowchart TD
    A["ScoreLayout.solve()"] --> B{"changedIndex < nt?"}
    B -->|yes| C["for each timeSlice"]
    C --> D["while musicalEventsSolver.solve()"]
    D --> E["while timeSlicesSolver.solve()"]
    E --> F["positioned-element solvers"]
    F --> B
    B -->|no| G[layout complete]
```

## Constraint Types

1. **SamePositionConstraint**: Elements of same type across staves must align
2. **MinDistanceConstraint**: Elements on same staff must maintain minimum distance
3. **BarMinDistanceConstraint**: Bar lines need extra spacing
4. **GroupPositionConstraint**: Cross-staff alignment for groups

## Known Issues and Fixes

1. **Contradictory Constraints**
   - Two BarElements at same time position
   - SamePosition + MinDistance cannot both be satisfied
   - **Fix**: Don't add duplicate closing bar when staff already ends with bar

2. **Non-Monotone Constraints**
   - Soft constraints in multi-staff scenarios can decrease positions
   - Can cause oscillation and infinite loops
   - **Status**: Theoretical issue, not yet observed in practice

3. **No Iteration Caps**
   - Original code had unbounded while loops
   - **Fix**: Added 200-iteration caps with logging (lines 85-94, 115-124 in ScoreLayout.java)

---

# Staff Height Calculation

## Current Implementation

In `ScoreLayout.computeStaffHeight()`:
```java
int boundaryTop = staff.getBoundaryTop();
int boundaryBottom = staff.getBoundaryBottom();
int fallback = (int) (2 * zoom + .5);
if (boundaryTop == 0 && boundaryBottom == 0) {
    return fallback;
}
double declaredHeight = EditorUtils.getPosition(
    boundaryTop + boundaryBottom, 
    staff.getMusicFont(), 
    zoom);
return (int) Math.max(fallback, declaredHeight + .5);
```

## Source of Boundary Values

From NWC file format:
```
|StaffProperties|...|BoundaryTop:18|BoundaryBottom:10|...
```

Parsed by `NwcModelBuilder.parseStaffPropertiesElement()` into `StaffProperties`

---

