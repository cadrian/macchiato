---
type: Plan
title: "Editor bars header follows the focused staff"
description: "Make the editor bars header bar count, bar lines, and measure numbers derive from the focused staff and refresh immediately on staff focus changes, including when staves have misaligned measures."
---

# Goal

The editor's bars header must show the bar lines and measure numbers of the
current (focused) staff, and must update as soon as the focused staff changes.
Staves with aligned measures hide errors because positions coincide; staves with
different time signatures / misaligned measures must each get their own header
layout independent of the other staves.

# Current-state findings

- `ScoreEditorBarsHeader.setTimeSlices(List<TimeSlice>)`
  (`gui/editor/ScoreEditorBarsHeader.java:85`) builds a single global
  `barPositions` / `barNumbers` list by walking all solved `TimeSlice`s and
  accepting only events whose staff satisfies
  `event.getStaff().isFocused()` (`:192`).
- The only caller is `ScoreLayout.apply(...)`
  (`gui/editor/layout/ScoreLayout.java:84`), invoked from
  `ScoreEditor.applyLayoutResult(...)` on the EDT after a background solve.
  Header data is therefore recomputed only when a layout solve completes.
- Focus changes only repaint the header; they do not rebuild its data:
  - keyboard / restore / initial focus goes through
    `ScoreEditor.setFocusedStaff(int)` -> `repaintFocus(...)`, which calls
    `barsHeader.repaint()` (`ScoreEditor.java:3236`) only;
  - mouse click goes through `positionCursorFromClick(...)` ->
    `focusStaff(index)` (`ScoreEditor.java:3358`), bypassing
    `setFocusedStaff` and only calling `repaint()` (`:3373`), which also just
    repaints the header (`:3376`).
- Result: after a layout with staff A focused, switching to staff B keeps
  staff A's bar count, bar lines, and measure numbers. With aligned measures
  the positions match so the bug is invisible; with misaligned measures the
  header is wrong for the current staff.
- The same stale list is consumed by `gotoBar(...)`
  (`ScoreEditor.java:2150-2170`) and `ViewportAnchorController`
  (`ViewportAnchorController.java:61`, `:118`), so both must see the
  current-staff list.
- The header data does not actually require `TimeSlice`s: `StaffEditor`
  already exposes its `BarElement`s in drawing order via `getBars()`
  (`StaffEditor.java:396`), and element positions are final after
  `layout.apply(timeSlices)`.

# Design

## 1. Derive header data from one staff

Replace the `TimeSlice` + `isFocused()` walk in
`ScoreEditorBarsHeader.setTimeSlices(...)` with a focused-staff refresh:

- `void updateForStaff(StaffEditor staff)` (or `setStaff(StaffEditor)`):
  - clear `barPositions`, `barNumbers`, and internal `barModels`;
  - if `staff == null`, keep the lists empty and repaint;
  - iterate `staff.getBars()` in drawing order;
  - keep the existing dedup rule (`position > lastPosition`) and the existing
    leading dummy entry (`barPositions[0] = 0.0`, bars start at index 1);
  - record each visited `BarElement`'s model via `getModelElement()`;
  - allocate measure numbers with `MeasureCounter` exactly as today
    (starting bar from `PageSetup`, excluded bars skipped without consuming a
    number, same `barModels`/index mapping);
  - repaint the header.
- Keep the package-private accessors `getBarCount()`, `getBarPosition(int)`,
  `getBarNumbers()` so existing tests keep their contract.
- Keep `barPositions` package-visible for `ViewportAnchorController`.
- Remove `ScoreLayout.apply`'s `barsHeader.setTimeSlices(timeSlices)` call
  (or replace it with updating for the focused staff after positions are
  applied); `ScoreLayout` should no longer push time-slice data into the
  header.
- Complexity becomes O(bars on one staff) per update instead of walking every
  time slice and event on the EDT.

## 2. Refresh on every focus / layout path

- `ScoreEditor.applyLayoutResult(...)`: after `layout.apply(timeSlices)` and
  before `viewportAnchorController.restore(...)`, call
  `barsHeader.updateForStaff(focused staff)` so anchor restore and repaint use
  the refreshed current-staff bar list. Handle `focusedStaff == -1` / empty
  staves with an empty header.
- `ScoreEditor.setFocusedStaff(int)`: update the header for the new staff
  before `repaintFocus(...)`.
- `ScoreEditor.positionCursorFromClick(...)`: route the focus change through
  `setFocusedStaff(index)` (or move the header refresh into the single
  `focusStaff(int)` helper) so mouse focus changes update the header data, not
  just its pixels. Prefer one shared refresh point in `focusStaff` /
  `setFocusedStaff` to avoid missed call sites; check no double work in
  `rebuild`/initial focus paths.
- Edits that move bars already schedule a layout solve, so the apply hook
  refreshes the header; verify bar-style / exclude-from-count / bar insert /
  delete edits all reach that path.
- Viewer mode / unfocused state: header stays empty or follows the focused
  staff consistently; no NPE on an empty editor.

## 3. Keep numbering, gotoBar, and viewport anchoring correct

- Preserve the existing `MeasureCounter` numbering semantics and verify
  `TestMeasureCounter` still passes (excluded bars, starting bar `0`, starting
  bar `1`).
- Confirm `gotoBar(number)` searches the current staff's header numbers and
  targets the matching bar on the focused staff.
- Confirm `ViewportAnchorController` snapshots/restores using the same staff's
  bar list: on relayout, header refresh must happen before `restore(...)`;
  plain focus switches do not restore the viewport.

# Implementation phases

The agent must NEVER commit. Each phase leaves its changes in the working tree
and ends with verification, a report, and the phase's suggested one-line commit
message reiterated for the human owner. Before starting a new phase, check that
the owner committed the previous phase's files correctly (git status shows no
leftover changes from that phase, the commit contains the expected files, and
nothing unrelated was staged). If not, stop and report before continuing.

## Phase 1: Focused-staff header derivation and refresh wiring

- Replace `setTimeSlices` with `updateForStaff(StaffEditor)` built from
  `StaffEditor.getBars()` + `MeasureCounter`; keep header accessors and bar
  numbering semantics.
- Remove the `ScoreLayout.apply` time-slice push and refresh the header from
  `ScoreEditor` after layout apply (before viewport anchor restore) and on every
  focus path, including mouse click via the shared focus helper.
- Regenerate the exported docs only if knowledge files changed in this phase.
- Verification: `mvn -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestMeasureCounter,TestGotoBar,TestPointerVisibility test` and
  `mvn -pl Macchiato-gui -Dmacchiato.test=true test`.
- Suggested one-line commit message:
  `Drive bars header from the focused staff`

## Phase 2: Regression tests for misaligned focus switches

- Add `TestBarsHeaderCurrentStaff` using two staves with different time
  signatures (4/4 and 3/4) so internal bar positions differ:
  - after initial layout, header count/positions match staff 0;
  - `nextStaff()` / `setFocusedStaff` updates header count, positions, and
    numbers without a new layout solve;
  - switching back restores staff 0's data;
  - mouse-click focus path updates header data;
  - `gotoBar` targets a measure on the newly focused staff.
- Verification: run the new test, existing header/anchor tests, and the full
  Macchiato-gui test suite.
- Suggested one-line commit message:
  `Test bars header updates on staff focus changes`

## Phase 3: Documentation, log, and closeout

- Update `architecture/rendering-pipeline.md`, `architecture/layout-engine.md`,
  and `architecture/package-map.md` as needed to describe focused-staff header
  derivation and refresh paths.
- Append dated `log/2027-01-01-<description>.md` with verification evidence,
  update `knowledge/_index.md` if required, move this plan to
  `plans/completed/`, and run `bin/export_doc.sh`.
- Verification: `bin/export_doc.sh` succeeds; generated HTML has no raw
  frontmatter or broken links.
- Suggested one-line commit message:
  `Document focused-staff bars header behavior`

# Documentation updates after implementation

- `knowledge/architecture/rendering-pipeline.md`: bars header derives bar
  lines/numbers from the focused staff and refreshes on layout apply and focus
  changes.
- `knowledge/architecture/layout-engine.md`: remove the claim that the bars
  header receives solved time slices; describe the focused-staff refresh.
- `knowledge/architecture/package-map.md`: update `ScoreEditorBarsHeader`
  description if needed.
- Append a dated `knowledge/log/2027-01-01-<description>.md` entry and update
  `knowledge/_index.md` if the plan/log index requires it.

# Outcome

Completed 2027-01-01.

- `ScoreEditorBarsHeader.updateForStaff(StaffEditor)` builds bar positions,
  bar models, and measure numbers from the focused staff's `StaffEditor.getBars()`
  using `MeasureCounter`.
- `ScoreEditor.focusStaff` refreshes the header for keyboard, mouse, initial,
  and restored focus; `applyLayoutResult` refreshes it after layout apply and
  before viewport anchor restore.
- `ScoreLayout.apply` no longer pushes solved time slices to the header.
- `TestBarsHeaderCurrentStaff` covers keyboard/mouse focus updates without
  relayout and `gotoBar` with misaligned 4/4 and 3/4 staves.
- Verification: full `Macchiato-gui` test suite -> 740 tests, 0 failures,
  0 errors; `bin/export_doc.sh` succeeded.

# Out of scope

- Changing cross-staff bar alignment rules or layout solver constraints.
- Synthesizing header bars for multi-measure-rest internal bars (current
  behavior is preserved).
- Printing/measure-index numbering (`MeasureIndex` already builds from printed
  staves and is separate).
