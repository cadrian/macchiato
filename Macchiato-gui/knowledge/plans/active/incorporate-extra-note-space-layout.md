---
type: Plan
title: "Plan Request: Incorporate extraNoteSpace into PositionedMusicalElement Layout"
description: "Update PositionedMusicalElement to correctly incorporate the extraNoteSpace field (representing note widths) into its layout computation, particularly within the PositionedMusicalElementConstraintsSolver."
---


# Goal
Update `PositionedMusicalElement` to correctly incorporate the `extraNoteSpace` field (representing note widths) into its layout computation, particularly within the `PositionedMusicalElementConstraintsSolver`.

# Context
1.  **New Field:** `PositionedMusicalElement` constructor now accepts and stores `extraNoteSpace: float`. This value represents additional width space available for notes/elements.
2.  **Location of Issue:** The layout logic resides in `PositionedMusicalElementConstraintsSolver`, which calculates stem positions (`stemUpX`, `stemDownX`) based on the noteheads' widths.
3.  **Impact:** The solver must use this `extraNoteSpace` to adjust the effective width used during chord/beam layout calculations, ensuring that the overall space allocated matches the intended visual spacing defined by `extraNoteSpace`.

# Affected Files
1.  `/Macchiato-gui/src/main/java/net/cadrian/macchiato/gui/editor/element/PositionedMusicalElement.java` (Requires passing `extraNoteSpace` to the solver).
2.  `/Macchiato-gui/src/main/java/net/cadrian/macchiato/gui/editor/constraint/PositionedMusicalElementConstraintsSolver.java` (Requires accepting and using `extraNoteSpace`).

# Step-by-step Plan

## 1. Update `PositionedMusicalElementConstraintsSolver`
*   Modify the constructor to accept a new parameter: `float extraNoteSpace`.
*   Store this value as a field in `PositionedMusicalElementConstraintsSolver`.
*   Update the logic that calculates notehead widths (e.g., `noteheadWidthOf`) or uses width information (`ChordLayout` calls) to incorporate `extraNoteSpace`. Since `extraNoteSpace` is described as "note widths," it should influence how individual element widths are calculated when determining the overall span for staves/beams.

## 2. Update `PositionedMusicalElement`
*   Modify `refreshLayout(double zoom)` method:
    *   Pass `this.extraNoteSpace` to the constructor of `PositionedMusicalElementConstraintsSolver`.

# Verification (BDD Tests)
Since this is a core layout change, I will need to ensure that:
1.  The calculated `stemUpX` and `stemDownX` are correctly adjusted when `extraNoteSpace` is non-zero.
2.  If `extraNoteSpace` is zero, the solver behaves identically to its current implementation (regression test).

I will start by implementing these changes.