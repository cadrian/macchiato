---
type: Log
title: "2026-12-30 — Printing review: measure numbers, right-edge clipping, balanced system placement"
description: "Moved printed measure numbers to measure starts above the staff, inset printer content so right barlines stay visible, and balanced vertical justification outer margins."
---

**Status: DONE — 2026-12-30**

Follow-up after reviewing the CUPS PDF output.

- Measure numbers:
  - moved from measure center to the start barline of each measure;
  - use `PageSmallText` instead of `StaffBold`;
  - baseline now clears the top staff line by `0.25 * zoom` plus font descent.
- Right-edge barlines:
  - `PrintablePageFormat.computePageTransform` insets the imageable area by 1pt when printer hardware margins exist, keeping closing barlines/strokes away from the Java print clip boundary.
- System vertical placement:
  - vertical justification now distributes leftover vertical space across `count + 1` gaps (above first, between systems, below last) instead of only inter-system gaps, so pages with two systems are vertically balanced instead of pinning one to the top and one to the bottom;
  - last page remains top-packed.
- Verification:
  - `mvn -pl Macchiato-gui -am test` -> `Tests run: 606, Failures: 0, Errors: 0, Skipped: 0`;
  - reprinted `test/Symphoman-0.nwctxt` via the Java `PDF` service to `~/PDF/MacchiatoPrintCheck.pdf` and inspected pages 1-2.
