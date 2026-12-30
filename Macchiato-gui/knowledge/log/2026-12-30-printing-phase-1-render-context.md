---
type: Log
title: "2026-12-30 — Printing Phase 1: render context and reader-mode print view"
description: "Extracted the rendering context from the live editor and added a detached reader-mode print view builder, fixed print color palette, and tests."
---

**Status: DONE — 2026-12-30**

Commit message: `Refactor rendering context for reader-mode print snapshots`

- Added `ScoreViewContext` in `gui.editor`: render-time contract for music/text fonts, page setup, options, render zoom, viewer/print mode, printed staff count, color resolution, selection/playback colors, and font metrics.
- `ScoreEditor` implements `ScoreViewContext` with live editor state: theme colors, viewer mode, score staff count, and inherited font metrics. Editing APIs remain on `ScoreEditor`.
- `StaffEditor` now takes a `ScoreViewContext` (live editor or detached print context); rendering reads zoom, page setup, fonts, colors, and viewer mode from the context. Live `refresh()` is skipped when there is no live editor.
- Added `gui.print`:
  - `PrintColorPalette`: fixed print ink and highlight 1-7 colors, independent of the light/dark editor theme.
  - `PrintViewContext`: fixed print zoom, print mode, print palette, visible staff count, and cached font metrics.
  - `PrintView` / `PrintViewBuilder`: builds a detached view of the visible staves only, reindexes printed staves, copies the `PageSetup` snapshot, applies the score notation typeface during construction, and restores the previously active typeface afterward.
- `NoteEditorBuider` exposes a public score-based construction path for detached print views while preserving the live editor builder.
- Element rendering now resolves through the view context:
  - `AbstractMusicalElement`: options, visibility staff count, text fonts, colors, hidden color, with edit anchors suppressed in print mode.
  - `PositionedMusicalElement`: lyric metrics, notehead color context propagation, play-highlight color.
  - `NoteHeadItem`: resolves notehead colors through the view context when attached.
  - `MultiBarRestStartElement`: determines viewer/print mode from the staff view context instead of global toolbar state.
- Tests: new `TestPrintView` covers visible-staff filtering, printed-staff visibility variants (`TOP_STAFF`, `SINGLE_STAFF_PRINTS`, `MULTI_STAFF_PRINTS`), reader-mode layering versus edit mode, fixed print colors and hidden-element omission, multi-bar-rest context behavior, typeface apply/restore, and `PageSetup` snapshot isolation.

Verification: `mvn -pl Macchiato-gui -am test` -> `Tests run: 554, Failures: 0, Errors: 0, Skipped: 0`.
