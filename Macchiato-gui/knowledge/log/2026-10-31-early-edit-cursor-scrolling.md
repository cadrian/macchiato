---
type: Log
title: "2026-10-31 - Early edit cursor scrolling"
description: "The direction check compared the new cursor bounds with themselves after updating currentBounds, so horizontal jumps never occurred. "
---


The direction check compared the new cursor bounds with themselves after updating `currentBounds`, so horizontal jumps never occurred. The viewport code also failed to scroll vertically to the cursor.

The cursor now compares the previous and new bounds, jumps from the outer third to the opposite third, and clamps horizontal movement to the actual view size. Swing's original `scrollRectToVisible` still handles vertical visibility and off-screen cursors. Headless `JViewport` tests cover both directions, thresholds, score edges, initial positioning, and vertical scrolling. `mvn -pl Macchiato-gui -Dtest=TestCursorScrolling test`: 5 tests passed.

# Follow-up: integer viewport thirds
The viewport third is calculated once with integer division and reused for both thresholds and jump destinations. For widths not divisible by three, this rounds the third down to a whole pixel. The cursor scrolling tests pass.
