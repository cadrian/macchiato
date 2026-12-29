---
type: Log
title: "Architecture refactoring step 16: extract MainFrame file and tab controller"
description: "Status: DONE — 2026-12-29 (open/save/history, per-editor paths/import flags and tab lifecycle moved into MainFrameFileController)"
---

**Status: DONE — 2026-12-29**

# What changed

- Added package-private `MainFrameFileController` in `gui.main`.
- Moved new/open/open-history/import, save/save-as/save-all, `MgzScoreWriter`
  persistence, file history remember/save, per-editor paths and nwctxt-import
  flags, active editor reference, editor/tab creation panel wiring, tab titles,
  close prompts, and window-menu tab items out of `MainFrame`.
- `MainFrame` keeps window/toolbar/menu construction, action registration,
  tab-change toolbar coordination, and window focus policy; its file actions
  delegate to the controller and `closeApplication` uses
  `discardAllEditors()`.
- Added package-private hook `MainFrame.refreshEditorControls(editor)` for
  selection listener callbacks.
- Preserved file formats, UI state restore, history persistence, save-path
  extension behavior, tab close behavior, and dialogs exactly.
- Added `TestMainFrameFileController` for save-path normalization.
- Updated `architecture/overview.md` runtime model and
  `architecture/package-map.md`.

# Verification

- `mvn -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestMainFrameFileController,TestFileHistory,TestFileHistoryDialog test` -> 8 tests, 0 failures.
- `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 428 tests, 0 failures,
  0 errors on rerun (initial run hit the existing transient EDT/layout focus
  race in `TestZoomLevels.noteLayoutIsRecomputedAfterZoomChange`).
- `./bin/export_doc.sh` succeeded.
