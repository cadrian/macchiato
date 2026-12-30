---
type: Log
title: "2026-12-30 — Articulations Step 4: expression anchor options"
description: "Added persisted custom expression anchor, anchor size, and object anchor size options and applied them to anchor drawing/layout."
---

**Status: DONE — 2026-12-30**

- Added `ApplicationOptions` keys/defaults/accessors for `CustomExpressionAnchor`, `ExpressionAnchorSize`, and `ObjectAnchorSize` with clamping.
- Added Editor options UI controls: My Expression Anchor checkbox, Size spinner, Object Anchor Size spinner.
- `AbstractMusicalElement` anchor width/drawing now reads options; text expressions use expression anchor settings and render the custom right-arrow pointer when enabled; other non-wide anchors use object anchor size.
- Added option default/round-trip/clamp tests; `TestApplicationOptions` and `TestNonWideAnchor` pass (8 tests).

## Follow-up: anchor color

- `AbstractMusicalElement.drawAnchor` now uses the hidden/invisible notation color (`invisibleColor()`), preserving its prior color afterward; viewer mode continues to hide anchors entirely.
