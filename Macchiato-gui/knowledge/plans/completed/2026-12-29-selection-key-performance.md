---
type: Plan
title: "Selection numeric-key performance improvements"
description: "Status: COMPLETED — reduced selection 0-9/step duration and accidental edit latency by removing rebuild storms, using staff-scoped duration rebuilds, and updating accidentals incrementally."
---

# Status

**COMPLETED** — all five steps implemented and verified; see Outcome below.

# Problem

With a selection active, numeric keys `0`–`9` (and `+/-`, which share the same
duration/step paths) are noticeably slow. Each keypress currently does a full
`ScoreEditor.rebuild()` from `EditDuration`/`EditAccidentals`, rebuilding every
staff view and every element on the EDT, then scheduling background layout.

Likely hotspots found in the current code:

1. **Relayout scheduling storm during rebuilds.** `ScoreEditor.rebuild()` and
   the constructor run `NoteEditorBuider.fillEditor(...)` with `rebuilding`
   only on `ScoreEditor`, but `StaffEditor.addElement`, `setProperties`,
   `removeElement`, etc. call `refresh()`, which queues
   `SwingUtilities.invokeLater(() -> scoreEditor.computePreferredSize(...))` for
   every element/staff property. A multi-staff score rebuild queues many
   redundant EDT runnables before the single final layout request; the layout
   scheduler only coalesces after those runnables execute.
2. **Whole-editor view rebuild for each keypress.** `EditDuration` and
   `EditAccidentals` extend `AbstractRebuildEdit` and call
   `ScoreEditor.rebuild()`, clearing and rebuilding all `StaffEditor` trees via
   `NoteEditorBuider.fillEditor` on the EDT, even when the selection affects one
   staff.
3. **Accidental edits do not need a full builder pass.** They only change
   notehead accidental glyphs/widths and accidental columns; the same effect can
   be applied in place to the existing `PositionedMusicalElement`/`NoteHeadItem`
   views followed by coalesced staff relayout.
4. **Duration edits are heavier.** They change written timing/layout and may
   affect beam/flag geometry across the staff; a scoped staff rebuild is the
   low-risk optimization before considering a fully targeted in-place duration
   update.

# Plan

## Step 1: measure and pin the regression

- Commit message: `Add selection edit performance benchmark`
- Add a diagnostic benchmark (built on `TestLayoutBenchmark`/`sol-score.nwctxt`,
  skipped if the sample is absent) that measures:
  - selection duration change (`changeDurationOnSelection`);
  - selection accidental toggle (`toggleAccidentalOnSelection`);
  - selection duration step (`stepSelectedDuration`);
  - repeated keypresses on a selection.
- Print builder time, layout worker/apply time (existing scheduler timing log),
  and number of scheduled relayout requests. Do not use hard wall-clock
  assertions that can be flaky in CI; add structural assertions where possible
  (for example, no per-element relayout scheduling during bulk rebuild).
- Keep benchmark output out of normal correctness assertions.
- Verify existing tests remain green.

## Step 2: suppress relayout scheduling during bulk rebuild

- Commit message: `Avoid relayout scheduling during bulk rebuild`
- Make `StaffEditor.refresh()` skip queuing `computePreferredSize` while its
  `ScoreEditor` is in a bulk rebuild/initial-fill pass; the rebuild already
  schedules exactly one layout at the end (`rebuild()`'s
  `computePreferredSize(afterLayout)` and constructor's single call).
- Expose a package-private `ScoreEditor.isRebuilding()` (or a scoped bulk flag
  around `fillEditor`) and check it in `StaffEditor.refresh()`.
- Preserve `StaffEditor.refresh()` behavior for normal edits outside bulk
  rebuilds (incremental edits must continue to coalesce/relayout as before).
- Add a structural test that a multi-element/multi-staff rebuild schedules one
  final layout request, not one per element; verify model/view/selection
  behavior and existing editor tests.
- Expected impact: immediate large win for every `0-9` keypress because the
  current rebuild storm of EDT runnables disappears before changing edit
  granularity.

## Step 3: update accidental edits in place

- Commit message: `Update accidental selection edits incrementally`
- Add targeted view update support for accidental changes:
  - `NoteHeadItem` exposes an accidental update path (rebuilds its accidental
    glyph/parenthesized glyph and invalidates its accidental width/offset data)
    without reconstructing the whole view tree.
  - `PositionedMusicalElement` updates the matching notehead items for primary
    and chord secondary positions, invalidates `mustRefreshLayout`/chord layout,
    and preserves stem/tie/lyric/articulation state.
  - `EditAccidentals` switches from full `AbstractRebuildEdit` rebuild to
    targeted model + view update (and undo/redo restores the previous
    accidental/courtesy with the same targeted update), calling
    `StaffEditor.refresh()` for one coalesced relayout.
  - Ensure `ChordLayout`/accidental overhang (`getLeftOverhang`) and selection
    restore stay correct.
- Add focused tests comparing in-place accidental edits against rebuild results
  (glyph widths/positions, primary+secondary chord voices, undo/redo, selection
  preserved, mixed accidental no-op).
- Verify no playback/layout change other than the expected accidental spacing.
- Expected impact: `7`–`9` no longer run `NoteEditorBuider.fillEditor` at all.

## Step 4: scope duration edits to the affected staff

- Commit message: `Rebuild only the affected staff for duration edits`
- Add a staff-scoped rebuild hook on `ScoreEditor` (for example
  `rebuildStaff(int staffIndex)` / `fillStaff(...)` in `NoteEditorBuider`) that
  replaces only the selected/focused staff's `StaffEditor` view tree while
  preserving other staves, focus, cursor, selection, and existing model
  references.
- Make `EditDuration` (and duration step edits) use the staff-scoped rebuild,
  with a single coalesced `computePreferredSize` at the end.
- Keep full `rebuild()` for structural edits that can affect multiple staves
  (staff add/remove/move, page setup, zoom, slur/tie armed inserts).
- Tests:
  - duration edits on note/rest/chord (including `duration2`) across a
    multi-staff score update only the affected staff view while cross-staff
    timing/layout stays aligned;
  - undo/redo restores selection/cursor and both staff views;
  - `TestEditModelSync` and `TestAttributeMidiRendering` stay green.
- Re-measure Step 1 benchmark before considering a more invasive fully
  in-place duration update (updating item durations, start times, beam/flag
  geometry); only proceed with that if profiling still shows the builder as the
  dominant cost.

## Step 5: remove remaining redundant per-key overhead (only if measured)

- Commit message: `Coalesce selection edit layout work`
- Inspect the remaining per-key cost after Steps 2–4 (EDT/button refresh,
  selection restoration, layout solve). Apply only measured fixes:
  - avoid duplicate `refreshNoteEntryButtonState` / selection listener work
    during a rebuild;
  - avoid unnecessary header revalidate/repaint when only model data changed;
  - consider coalescing rapid key-repeat layout/paint requests while preserving
    one undo entry per keypress.
- Do not change undo granularity or shortcut semantics without explicit user
  approval.

# Guardrails

- Preserve all selection-edit semantics: uniform-duration/uniform-accidental
  guards, mixed-selection no-ops, chord second voices, dots/tuplets, courtesy
  flags, undo/redo, and insertion-default independence.
- Do not make Swing model/view mutations off the EDT; background work remains
  layout solve only.
- Prefer structural/benchmark evidence over flaky microbenchmark thresholds.
- Keep each optimization independently reviewable and stop when measured latency
  is acceptable.
- Update relevant architecture docs (`layout-engine.md`, `parsing-pipeline.md`,
  `rendering-pipeline.md`, `package-map.md` as affected) and append dated log
  entries after each step; run focused tests, full module suite, and
  `./bin/export_doc.sh`.

# Outcome

All five steps completed:

1. Diagnostic `TestSelectionEditBenchmark` with layout request counting
   (`ScoreEditorLayoutScheduler` request counter).
2. Bulk rebuild suppression via `ScoreEditor.rebuilding` /
   `isRebuilding()` and `StaffEditor.refresh(Runnable)` short-circuit.
3. Incremental accidental edits via `NoteHeadItem.updateAccidental`,
   `PositionedMusicalElement.invalidateLayout`, and `EditAccidentals`
   model/view targeted updates without rebuilding.
4. Staff-scoped duration rebuilds via `NoteEditorBuider.fillStaff`,
   `ScoreEditor.rebuildStaff`, and `AbstractRebuildEdit.rebuildStaff`,
   preserving other staff views, focus, cursor, and selection.
5. Duplicate per-key selection/toolbar refresh removed
   (`StaffEditor.restoreSelectionSilently`, single selection notification per
   duration rebuild, no duplicate MainFrame note-entry refresh).

Final measured results on the 5-staff `sol-score` sample:

- duration-change: avgAction ~4.4ms, avgTotal ~15.4ms, ~0.6 layout requests/edit
- duration-step: avgAction ~5.0ms, avgTotal ~17.1ms, ~1.0 layout requests/edit
- accidental-toggle: avgAction ~0.43ms, avgTotal ~16.5ms, ~1.0 layout requests/edit
- repeated-key-burst: avgAction ~0.75ms, avgTotal ~1.30ms, ~0.2 layout requests/edit

Compared with Step 1 baseline (duration-change ~34ms/1076 requests,
accidental-toggle ~42ms/1793 requests), rebuild storms are gone and accidental
edits avoid the builder. Residual duration action cost is the single-staff view
rebuild plus coalesced background layout solve; no risky debounce or undo
granularity change was introduced. Full suite: 456 tests, 0 failures, 0 errors,
including focused tests for single layout request, retained accidental view
identities, staff-scoped duration rebuilds, and single selection notification.
