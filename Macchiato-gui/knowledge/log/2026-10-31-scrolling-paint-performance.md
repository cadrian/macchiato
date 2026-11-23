---
type: Log
title: "2026-10-31 - Scrolling paint performance"
description: "A Java Flight Recorder profile of repeated 1000-by-600 offscreen viewport paints on the five-staff Sol score showed substantial EDT time drawing connected barlines, including bars outside the clip. "
---


A Java Flight Recorder profile of repeated 1000-by-600 offscreen viewport paints on the five-staff Sol score showed substantial EDT time drawing connected barlines, including bars outside the clip. In this headless benchmark, 300 warmed paints had a median of 1.86-2.04 ms and 95th percentile of 2.43-2.65 ms before the change; a subsequent run measured 1.68 ms median and 2.30 ms at the 95th percentile. These are indicative measurements, not interactive GUI latency, and layout width varied slightly between runs.

Connected barlines now skip broken-glyph tiles and solid stroke columns whose actual clipping spans are outside the horizontal paint clip. The existing rendering and sticky-reminder scroll mode are otherwise unchanged. `TestConnectedBarClipping` compares single-pixel clipped renders against a full render for solid, broken, and repeat bars. `mvn -pl Macchiato-gui clean test`: 183 tests passed. Interactive scrolling still needs user verification.
