---
type: Log
title: "2026-12-30 — Articulations Step 5: title page and lyricist rendering"
description: "Added score title-page header rendering for title, author, lyricist, and copyright fields with reserved layout height."
---

**Status: DONE — 2026-12-30**

- Added `ScoreEditor.titleLines`, `getTitleHeaderHeight`, and `drawTitleHeader` using Page Setup font styles (`PageTitleText`, `PageText`, `PageSmallText`).
- `ScoreLayout` now offsets staff Y positions and total height by the title header height, so staves start below the header.
- Added `TestTitlePage` verifying title/author/lyricist lines reserve layout height and staff placement; focused tests pass.

## Correction

- User clarified NWC does not render title-page/SongInfo metadata in the score editor; these belong in the Ctrl-I File Info dialog.
- Reverted the in-score title header rendering, layout offset, and `TestTitlePage`; updated the plan Step 5 to implement the File Info dialog instead.

## Corrected implementation

- Replaced the in-score approach with `FileInfoDialog` (`File ▸ Info`, `Ctrl-I`) editing `SongInfo` title/author/lyricist/copyright fields.
- Added `SongInfo.copy`/`copyFrom`, `EditSongInfo` undoable edit, and `ScoreEditor.editFileInfo()`; wired `ShowFileInfoAction` to open the dialog.
- Added `TestFileInfoEdit`; `TestFileInfoEdit` and `TestMgzScore` pass (8 tests).

## Follow-up: Comments field

- Added `SongInfo.comments`, nwctxt `Comments` parsing, `.mgz` DTO/codec round-trip, and a Comments text area in `FileInfoDialog`.
- Extended `TestFileInfoEdit` / `TestMgzScore`; focused tests pass.
