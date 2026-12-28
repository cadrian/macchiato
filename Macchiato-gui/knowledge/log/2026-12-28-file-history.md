---
type: Log
title: "2026-12-28 — File history dialog"
description: "Implemented the File > History dialog backed by a persisted recent-file list, updated on open/save and supporting open, clear selected, and clear all."
---


**Status: DONE — 2026-12-28**

# Behavior implemented

- `File > History…` opens a modal `File History` dialog listing recent files, most recent first.
- Table columns match NWC: `Filename` (without extension), `Type` (extension, lower-case), `Location` (parent directory).
- `Open` (also double-click or Enter) opens the selected file through the normal `mgz`/`nwctxt` open path; missing files show an error without closing the dialog workflow.
- `Clear Selected` removes the selected row(s); `Clear All` clears the list. Both persist immediately.
- `Cancel` and Escape close without opening anything.
- The dialog is independent of an open editor, so history can be used from an empty workspace.
- History stores up to 20 absolute normalized paths in `ApplicationOptions` under `FileHistory`.
- Files are remembered after successful open and successful save/save-as; re-opening an existing entry moves it to the top and deduplicates it.

# Implementation

- New `context/FileHistory.java`: ordered, deduplicated, capped history entries plus `ApplicationOptions` load/save.
- New `gui/dialog/FileHistoryDialog.java`: modal dialog with `Filename`/`Type`/`Location` table, Open/Cancel/Clear Selected/Clear All, Escape binding, and testable column formatting helpers.
- New `TestFileHistory` and `TestFileHistoryDialog`.
- `ApplicationOptions`: added `FILE_HISTORY` key.
- `ShowFileHistoryAction`: now a `BaseAction` (always available) with label `History…`.
- `MainFrame`: extracted `openFile(File)`, added history open/remember/persist wiring, and records saves from `writeMgz`.

# Follow-up: Left-aligned column headers

- `FileHistoryDialog` now uses a left-aligned default header renderer for `Filename`, `Type`, and `Location`.

# Follow-up: Unified dialog button bars

- Added `DialogSupport.createButtonBar(...)`: non-floatable `JToolBar` with a horizontal glue pushing all buttons to the right.
- `OptionsDialog`, `ElementDialog` (all element dialogs), and `FileHistoryDialog` now use the same toolbar button bar.
- `FileHistoryDialog` buttons are all right-aligned in the toolbar: `Clear Selected`, `Clear All`, `Open`, `Cancel`.
- Added a `TestDialogPanels` check for the toolbar alignment structure.

# Follow-up: History button separator and Enter-to-open

- `FileHistoryDialog` toolbar now separates `Clear Selected`/`Clear All` from `Open`/`Cancel` with a toolbar separator.
- Enter on the history table opens the selected file (in addition to double-click and the default `Open` button).

# Tests

`mvn -pl Macchiato-gui test`: 273 tests, 0 failures, 0 errors.
