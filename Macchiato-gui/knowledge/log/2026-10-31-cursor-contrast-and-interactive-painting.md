---
type: Log
title: "2026-10-31 - Cursor contrast and interactive painting"
description: "An interactive JFR recording of Sol scrolling showed EDT samples in XRender background fills and XOR cursor drawing. "
---


An interactive JFR recording of Sol scrolling showed EDT samples in XRender background fills and XOR cursor drawing. The cursor now uses a black and white bordered marker instead of XOR, includes its entire marker in repaint and visibility bounds, and remains visible for one second after movement before resuming its half-second blink.

Opaque, pixel-aligned background and cursor rectangles use non-antialiased fills, while fractional transforms, transparency, other composites and the focused staff outline retain the original rendering path. A display-backed microbenchmark of five 1000-by-100 fills with a toolkit sync measured median 79.569 ms before and 0.025 ms after; these are isolated fill timings, not end-to-end scroll latency. Pixel comparison tests cover opaque and translucent fills, clipping, and fractional and integer transforms. The existing simple viewport scroll mode remains unchanged. `mvn -pl Macchiato-gui clean test`: 186 tests passed. Interactive validation remains necessary.

# Follow-up: jump highlight and scroll responsiveness

The user preferred the original small XOR cursor. Its original dimensions and blinking are restored, with a 600 ms golden glow following the cursor after an effective early horizontal jump. Dirty rectangles include the glow while it moves and when it expires; ordinary movement and clamped jumps do not trigger it.

Interactive samples also implicated the focused staff outline and header backgrounds. The header fills use the existing guarded non-antialiased rectangle path. For integer-aligned transforms, the focused outline is drawn without antialiasing; other transforms retain the original path. Pixel comparisons cover clipped outlines at several scales. On the display-backed XRender microbenchmark, five 23000-pixel-wide outlines with toolkit sync measured median 19.031 ms with antialiasing and 0.098 ms without; this is not an end-to-end scroll measurement. An alternative that clipped the outline geometry was discarded after measuring a regression. `mvn -pl Macchiato-gui clean test`: 188 tests passed. Interactive verification remains necessary.

# Follow-up: smaller scroll jumps

Early horizontal scrolling retains the outer-third triggers but moves the viewport by one sixth of its width in either direction, clamped at the score edges. Normal visibility scrolling still handles cursor positions beyond the viewport. `TestCursorScrolling` covers both directions and widths not divisible by six.

# Follow-up: sixth-width trigger zones

The trigger zones are now the outer sixth on each side. Entering one while moving toward that edge scrolls the viewport by one third of its width, subject to score-edge clamping. The jump highlight and normal vertical visibility scrolling remain unchanged. `TestCursorScrolling` verifies both thresholds, directions, clamping, and integer rounding.
