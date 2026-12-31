---
type: Log
title: "2026-12-31 — Flow Phase 3: printing and PDF rendering"
description: "Flow elements are included in print views and rendered with SMuFL symbols and NWC-style labels."
---

**Status: PHASE 3 DONE — 2026-12-31**

- Verified `FlowElement` is built into the detached print view and painted in
  viewer/print mode.
- Coda glyph/label block remains left-aligned internally; justification applies
  to the whole block.
- Added print-view coverage in `TestFlowElement`; full suite passes.
