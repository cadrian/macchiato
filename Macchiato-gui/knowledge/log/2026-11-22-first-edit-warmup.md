---
type: Log
title: "First-edit warm-up: layout pre-pass + SMuFL glyph rasterization"
description: "Status: DONE — 2026-11-22"
---


**Status: DONE — 2026-11-22**

# Problem

Profiling `test/sol-score.nwctxt` showed steady-state edit/paint cost was fine
but the **first interactive edit** paid a one-time warm-up: the background
layout pass built its working set and the first visible paint rasterized SMuFL
glyphs.

# Changes

- `MusicFont.warmUp()` pre-renders every known SMuFL glyph into an offscreen
  image and creates its `GlyphVector` at the four sizes the editor uses
  (`14`, `18`, `20`, `35`). Called once from `MacchiatoGui.main` after LAF
  setup and context creation.
- `ScoreEditor.awaitLayout()` became public and `ScoreEditor.warmUpLayout()`
  was added: from a worker thread it forces one `computePreferredSize` on the
  EDT, then blocks until the layout chain settles.
- `MainFrame.createEditor` starts a daemon `macchiato-layout-warmup` thread for
  each opened/new editor so the first edit does not race the initial layout.

# Verification

- `mvn -pl Macchiato-gui clean test` → `Tests run: 232, Failures: 0, Errors: 0`.