---
type: Log
title: "2026-11-01 - Ctrl+Left bar-side cursor placement"
description: "The insertion slot after a bar uses the position of the next element, which can be visibly far from the bar. "
---


The insertion slot after a bar uses the position of the next element, which can be visibly far from the bar. Ctrl+Left now retains that logical slot while drawing the cursor directly after the bar. A subsequent Ctrl+Left moves to the preceding bar; ordinary horizontal movement and explicit cursor positioning clear the visual anchor. The anchor follows the bar and its successor after layout changes. `TestCursorBar` checks repeated jumps, insertion slots, boundary behavior, and actual cursor rendering. `mvn -pl Macchiato-gui -am -Dtest=TestCursorBar -Dsurefire.failIfNoSpecifiedTests=false test` passes.
