---
type: Log
title: "2026-12-30 — Printing: default element color fallback (PDF annotations missing, unexplained gap)"
description: "Fixed PDF export dropping default-colored elements (dynamic/text staff signatures, etc.): AbstractMusicalElement.visibleColor now falls back to staff color instead of null, which PdfBoxGraphics2D treated as no paint. Explains the large measure-1 gap after the time signature."
---

**Status: DONE — 2026-12-30**

- User question: why a large gap in measure 1 between the time signature and the first note in PDF export?
- Cause:
  - The gap is reserved in the score layout for the wide `AsStaffSignature` elements at tick 0: `Dynamic` (`pppp`) and `Text` (`1. Prélude`, `laisser vibrer`), all `Wide:Y` (same as NWC reference page 1, where those annotations occupy that gap).
  - In PDF export those annotations were invisible: `TextElement`/`DynamicElement` call `g2.setColor(getColor())`, and `AbstractMusicalElement.visibleColor()` returned `null` for default-colored elements. Java2D's `setColor(null)` left the previous color in place, but `PdfBoxGraphics2D.setColor(null)` clears the paint; `drawString`/`drawGlyphVector` then returned without drawing.
  - So the space was reserved by the layout solver but the elements that explain it were missing from the PDF.
- Fix: `AbstractMusicalElement.visibleColor()` now resolves default/unknown colors to the staff's color (`staff.getColor()`, editor theme/print ink as appropriate) and falls back to `Color.BLACK` only when there is no staff. Palette colors still resolve through `resolveElementColor` / `ThemeColor.highlight`.
- Verified regenerated page 1: `pppp`, `1. Prélude`, and `laisser vibrer` are now drawn in the PDF and fill the reserved measure-1 area, matching NWC reference positions.

Verification: `mvn -o -pl Macchiato-gui -am test -Dsurefire.rerunFailingTestsCount=3` -> `Tests run: 614, Failures: 0, Errors: 0, Skipped: 0`; regenerated `~/PDF/Symphoman-0.pdf`.
