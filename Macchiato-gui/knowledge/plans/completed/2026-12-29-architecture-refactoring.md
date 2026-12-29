---
type: Plan
title: "Architecture Design Refactoring"
description: "Completed architecture refactoring plan: edit-sync consistency, layout and playback pipelines, god-class seams, narrowed context dependencies, small hygiene, and parameter-list legibility without feature changes."
---

# Status

**COMPLETED** (2026-12-29, user-approved) — Steps 1–21 complete. All
behavior-preserving refactoring steps have been implemented, tested, and
documented in the architecture pages and dated log entries.

# Goal

Improve architecture seams found while rewriting `architecture/`, in small
independent steps. Every step preserves current user-visible behavior, includes
focused tests, and updates the relevant architecture documentation.

# Priority order

1. **Edit synchronization consistency** — highest correctness risk; model and
   view can drift because some edits update view incrementally and many others
   call full `ScoreEditor.rebuild()`.
2. **Layout solver lifecycle and convergence policy** — repeated solver graph
   allocation inside the relaxation loop, magic iteration/spacing thresholds,
   and a dead iterative positioned-element solver path.
3. **Playback single staff timeline** — three automation planners and the
   score visitor each walk the staff and recompute ticks independently.
4. **God-class decomposition** — `ScoreEditor`, `StaffEditor`, and `MainFrame`
   mix too many responsibilities; extract seams after the safer phases.
5. **Narrow `ApplicationContext` coupling** — elements receive the whole
   application context for fonts/colors/options; reduce only where it enables
   tests or removes hidden dependencies.
6. **Small hygiene** — `ActionRegistry` silent duplicate overwrite and
   `DocExporter` monolithic export pipeline; lower user-visible risk.
7. **API legibility follow-up** — long positional parameter lists (numeric/
   geometry clusters, repeated primitives, boolean flags, and mixed metadata)
   in element construction, drawing helpers, action metadata, and solver
   constructors; improve readability without widening collaborator lists or
   changing behavior.

# Step discipline

- The user manages git commits. Complete one step, stop for review, and let the
  user commit it before proceeding.
- One step per review handoff; do not mix phases in one step.
- Every step is behavior-preserving unless explicitly called out. Do not change
  features, UI behavior, persisted formats, or public contracts.
- Known behavior bugs are out of scope. In particular, the existing bar
  accidental approximation in `ScorePlayerVisitor` stays unchanged; fixing it
  requires a separate bugfix decision and test expectations.
- Every step must update the relevant architecture page(s) so the docs stay
  aligned with the refactor.
- Prefer behavior-preserving extraction before behavior changes.
- After each step: run focused tests, then the relevant Maven module test suite,
  verify `./bin/export_doc.sh` if knowledge docs changed, and append a dated log
  entry. Stage only files changed by that step.

# Phase 1 — Edit synchronization consistency

## Step 1 (small, test-only): edit-sync characterization tests

- Commit message: `Add edit-sync tests and document sync contract`

- Add focused tests covering model/view synchronization and undo/redo for one
  representative of each current strategy:
  - incremental path: `EditAddNote` / `EditRemoveElement`
  - full-rebuild path: `EditArticulation` / `EditDots`
  - structural path: `EditElement` / `EditStaff`
- Assert both the model mutation and the visible editor state after execute,
  undo, and redo.
- No production behavior change and no feature change.
- Docs: refine the edit synchronization section in
  `architecture/parsing-pipeline.md` to state the protected contract and the
  current incremental versus full-rebuild boundaries.
- Verification: `mvn -pl Macchiato-gui test`; export docs.

## Step 2: make rebuild-only edits explicit and non-duplicated

- Commit message: `Consolidate rebuild-only edit classes`

- Introduce one small shared package-private base/helper for edit classes that
  intentionally mutate the model and call `ScoreEditor.rebuild()` in execute,
  undo, and redo.
- Migrate only existing rebuild-only `Edit*` classes; preserve exact behavior,
  callbacks, and existing user-visible effects.
- Docs: update `architecture/parsing-pipeline.md` edit synchronization section
  and `architecture/package-map.md` key-class inventory.
- Verification: Step 1 tests plus `TestElementInsertEdit`,
  `TestScoreEditorEditing`, `TestStaffPropertiesEdit`,
  `TestTextAndPageSetupEditing`.

## Step 3: convert one property-edit family to incremental view sync

- Commit message: `Update articulation edits incrementally in the view`

- Pick one safe family whose view objects already expose update methods
  (start with articulations, then stem direction, dots, or hairpins after
  checking the view API).
- Add a model-element-to-view-element lookup in the staff if needed, update
  only affected view elements, and keep full rebuild as fallback where needed.
- Preserve visible behavior and selection/relayout behavior exactly.
- Each family is its own step.
- Docs: update `architecture/parsing-pipeline.md` with the updated
  incremental-edit boundary; update `architecture/package-map.md` if a helper
  is added.
- Verification: model/view assertions for execute/undo/redo, selection
  preservation, and relayout.

## Step 4: document remaining rebuild boundaries

- Commit message: `Document edit rebuild boundaries`

- Produce a short matrix in the architecture doc classifying every `Edit*`
  class as incremental, targeted update, or intentional full rebuild.
- No need to eliminate every rebuild; structural changes (staff add/remove/move,
  slur/tie relinking, page setup, zoom, typeface) stay full rebuilds.
- Docs: update `architecture/parsing-pipeline.md` with this boundary matrix.
- Verification: docs export only; existing test suite unchanged.

## Step 4b (extra phase 1 extension): convert more property edits to targeted updates

- Commit message: `Update stem, hairpin, slur/tie, bar-style, and lyric edits incrementally`

- Convert `EditStemDirection`, `EditBarStyle`, `EditHairPin`, `EditSlurTie`,
  `EditTieSelection`, and `EditLyrics` from full rebuild to targeted in-place
  view updates while preserving selection and existing behavior.
- Extract shared `HairpinPlanner` and `SlurTieLinker` passes from
  `NoteEditorBuider` so the builder and incremental edits use identical rules.
- Add view-identity/state/undo-redo tests for each converted edit in
  `TestEditModelSync`.
- Docs: update `architecture/parsing-pipeline.md` edit sync lists/matrix and
  `architecture/package-map.md` key-class inventory.
- Verification: targeted tests, then `mvn -pl Macchiato-gui test`.

# Phase 2 — Layout solver lifecycle and convergence

## Step 5a (bugfix): break conflicting cross-staff alignment cycles

- Commit message: `Break conflicting cross-staff alignment cycles`

- Root cause found in the latest `log.txt`: at a single time slice, one staff
  can order `Dynamic -> Bar` while another orders `Bar -> Dynamic`. Per-staff
  `MusicalEventsConstraintMinDistance` enforces both directions while
  `MusicalEventsConstraintGroupPosition` aligns both types across staves to
  shared maxima. This positive cycle grows positions until the 200-iteration
  bailout, then repeats for every outer iteration (observed 839 outer loops,
  `5,003,197 px` preferred width, ~717 ms layout). Editing one staff shifts its
  time slices relative to others and produces the opposing order.
- Fix: detect ordering conflicts among cross-staff aligned event types per
  slice before adding `MusicalEventsConstraintGroupPosition` constraints. Keep
  structural alignment where possible (bar, clef, key/time signature) and skip
  conflicting non-structural group alignment so the remaining constraint graph
  is monotone and acyclic.
- Preserve correct alignment for non-conflicting slices.
- Add a regression test reproducing the edited-staff shifted-slice scenario
  (e.g. `342720` / `1542240` conflict) and assert no bailout and reasonable
  positions/preferred width.
- Docs: update `architecture/layout-engine.md` constraint-conflict handling and
  failure modes.
- Verification: new regression test, layout tests, then
  `mvn -pl Macchiato-gui test`; verify no `BAILING OUT` warnings on the repro.

## Step 5 (small): remove dead positioned-element solver loop

- Commit message: `Remove dead positioned-element solver loop`

- `PositionedMusicalElementConstraintsSolver.solve()` always returns `false`;
  remove the legacy `while (solver.solve() && i > 0)` loop and cap in
  `PositionedMusicalElement.refreshLayout`, and turn the solver API into a
  deterministic compute-only class (or fold it into `ChordLayout` if cleaner).
- Preserve current rendered output exactly.
- Docs: update `architecture/layout-engine.md` (positioned-element layout) and
  `architecture/rendering-pipeline.md` (positioned element pipeline).
- Verification: `TestChordLayout`, `TestNoteHeadItem`, `TestBeamStraighter`,
  layout tests, `TestLayoutBenchmark`.

## Step 6: reuse constraint solver graphs across outer passes

- Commit message: `Reuse layout solver graphs across passes`

- Build intra-slice and inter-slice solver/node graphs once per
  `ScoreLayout.solve` instead of inside every outer relaxation iteration; reset
  positions between passes.
- Extract convergence limits and bailout logging into named constants/helper.
- Preserve solver results and layout geometry.
- Docs: update `architecture/layout-engine.md` solver lifecycle and guards.
- Verification: full `Macchiato-gui` tests plus `TestLayoutBenchmark`; check no
  hang regression.

## Step 6a (bugfix): reserve accidental left overhang in layout spacing

- Commit message: `Reserve accidental left overhang in layout spacing`

- Root cause found from the rendered `Symphoman-0-TEST.nwctxt` bar 27/28
  right-hand area: `ChordLayout` draws accidentals left of the element anchor,
  but neither `MusicalEventsConstraintMinDistance` nor
  `TimeSlicesConstraintLayout.leftOverhang` accounts for that left overhang.
  Example: a chord at `x=12761.92` had accidentals starting at `x=12717.27`,
  overlapping the previous chord; rests before accidental chords were also
  intruded on.
- Fix: expose `PositionedMusicalElement.getLeftOverhang(zoom)` derived from the
  laid-out items (`solverExtraNoteSpace + min(positionX, accidentalOffset)`),
  include it in same-slice `MinDistance` right-overhang and inter-slice
  `leftOverhang`, and keep the element anchor at the notehead column so
  cross-staff notehead alignment is unchanged.
- Add geometry regression tests: rest followed by accidental chord reserves the
  left overhang; chord with stacked accidentals clears the previous chord.
- Docs: update `architecture/layout-engine.md` (constraint/spacing overhang) and
  `architecture/rendering-pipeline.md` (positioned element geometry).
- Verification: new geometry tests, layout tests, then
  `mvn -pl Macchiato-gui -Dmacchiato.test=true test`.

## Step 7: name inter-slice spacing threshold

- Commit message: `Name inter-slice spacing threshold`

- Replace the raw `> 0.5` in `TimeSlicesConstraintLayout` with a named
  monotonic-spacing epsilon constant and add a regression test for multi-staff
  monotonic spacing.
- Preserve existing behavior.
- Docs: update `architecture/layout-engine.md` inter-slice constraints section.
- Verification: layout tests, `TestStaffGrouping`.

# Phase 3 — Playback single staff timeline

## Step 8: add shared playback staff timeline

- Commit message: `Add shared playback staff timeline`

- Introduce a small model projection that walks a staff once and exposes
  per-element start/end ticks plus current clef/key/bar-accidental context.
- Keep planners and visitor unchanged initially; tests cover timing parity with
  `PlaybackTiming.writtenDuration`.
- Preserve all current MIDI output as-is.
- Docs: update `architecture/playback-pipeline.md` message-generation overview
  and `architecture/package-map.md` if a class is added.
- Verification: playback timing and MIDI rendering tests.

## Step 9: move dynamic automation onto the timeline

- Commit message: `Use shared timeline in dynamic automation`

- Update `DynamicAutomationPlanner` to use the shared timeline; no behavior
  change.
- Docs: update `architecture/playback-pipeline.md` score conversion and
  automation planners.
- Verification: `TestDynamicMidiRendering`, `TestAutomationTimeline`.

## Step 10: move tempo and MPC planners onto the timeline

- Commit message: `Use shared timeline in tempo and MPC planners`

- Update `TempoAutomationPlanner` and `MpcAutomationPlanner`; one step each if
  diffs stay clearer.
- No behavior change.
- Docs: update `architecture/playback-pipeline.md` automation planners.
- Verification: `TestTempoVarianceMidi`, `TestMpcMidi`.

## Step 11: move score visitor onto the shared timeline

- Commit message: `Use shared timeline in score player visitor`

- Update `ScorePlayerVisitor` to consume shared timeline state while keeping
  current behavior, including the existing bar accidental approximation
  unchanged.
- Do not fix the bar accidental bug in this plan.
- Docs: update `architecture/playback-pipeline.md` score conversion and add a
  pointer that bar accidental correctness remains a separate known issue.
- Verification: `TestScorePlayerVisitor`, `TestAttributeMidiRendering`,
  `TestPlaybackStartSetup`.

# Phase 4 — God-class decomposition

## Step 12: extract layout scheduler from `ScoreEditor`

- Commit message: `Extract ScoreEditor layout scheduler`

- Move layout executor, coalescing flags, `computePreferredSize`, warm-up and
  lock/unlock coordination into a package-private collaborator.
- Preserve EDT/background behavior and timing logs.
- Docs: update `architecture/overview.md` threading section,
  `architecture/rendering-pipeline.md` layout/paint handoff, and
  `architecture/package-map.md`.
- Verification: editor/layout tests, `TestZoomLevels`, `TestDirtyScore`.

## Step 13: extract viewport anchor/restore controller

- Commit message: `Extract viewport anchor controller`

- Move `ViewportAnchor`, snapshot/restore logic, pinned-bar restoration and
  cursor-visibility scrolling out of `ScoreEditor`.
- Preserve scrolling behavior exactly.
- Docs: update `architecture/rendering-pipeline.md` repaint/scrolling section
  and `architecture/package-map.md`.
- Verification: cursor scrolling, zoom, playback start, and dirty repaint tests.

## Step 14: extract playback highlight controller

- Commit message: `Extract playback highlight controller`

- Move `playingAt`, `flushPlaying`, pending timestamp queue, and stop-playing
  dirty-union logic out of `ScoreEditor`.
- Preserve highlight timing and scrolling behavior.
- Docs: update `architecture/rendering-pipeline.md` dirty repaint/playback
  highlight, `architecture/playback-pipeline.md` highlight lifecycle, and
  `architecture/package-map.md`.
- Verification: `TestPlayHighlight` and playback UI tests.

## Step 15: extract staff rendering helpers

- Commit message: `Extract staff rendering helpers`

- Move staff geometry/staff-line drawing and clef/key cache helpers out of
  `StaffEditor`, one helper per step if needed.
- Preserve paint output exactly.
- Docs: update `architecture/rendering-pipeline.md` staff content/overlays and
  `architecture/package-map.md`.
- Verification: `TestStaffClipCulling`, `TestStaffReminder`,
  `TestBackgroundPainting`, `TestStaffLabels`.

## Step 16: extract main-frame tab/file controller

- Commit message: `Extract MainFrame file and tab controller`

- Move open/save/save-as/save-all/history/tab lifecycle out of `MainFrame` into
  a cohesive collaborator, one step if needed.
- Preserve file/tab behavior and persistence exactly.
- Docs: update `architecture/overview.md` runtime model, and
  `architecture/package-map.md`.
- Verification: frame-related tests and file history tests.

# Phase 5 — Narrow `ApplicationContext` coupling

## Step 17: narrow view-element render dependencies

- Commit message: `Narrow view element render dependencies`

- Start with one element family: replace whole-context constructor dependency
  with the specific collaborators it actually uses (music font, score fonts,
  theme/colors).
- Keep `ApplicationContext` as composition root.
- Preserve rendering output exactly.
- Docs: update `architecture/rendering-pipeline.md` fonts/glyphs and
  `architecture/package-map.md` context/view dependencies.
- Verification: element rendering tests and `TestMusicFont`/`TestScoreFonts`.

## Step 18: repeat per element family only where tests or coupling improve

- Commit message: `Narrow remaining element context dependencies`

- Do not mechanically churn every constructor; stop when remaining uses are
  genuinely app-scoped.
- Docs: update `architecture/package-map.md` package dependency notes with each
  converted family.
- Verification: affected rendering tests.

# Phase 6 — Small hygiene

## Step 19: make `ActionRegistry` duplicate handling explicit

- Commit message: `Make ActionRegistry duplicate handling explicit`

- Preserve current effective action registration map while making intentional
  stub-to-real overrides explicit instead of implicit insertion order.
- No change to shortcuts, menus, or action availability.
- Docs: update `architecture/action-system.md` registration and binding section.
- Verification: `TestActionRegistry`, `TestEnterNoteAction`.

## Step 20: split `DocExporter` into pipeline stages

- Commit message: `Split DocExporter into pipeline stages`

- Separate frontmatter parsing, link resolution, Mermaid transform, TOC/id
  generation, and page template into small helpers; add focused tests for
  Mermaid block conversion and link rewriting.
- Preserve generated HTML behavior, except no intentional visual/feature
  changes.
- Docs: update `rules/knowledge-maintenance.md` export contract. No GUI
  architecture page change required for this tooling step.
- Verification: `./bin/export_doc.sh` plus exporter tests.


# Phase 7 — API legibility follow-up

## Step 21: make long and primitive-heavy parameter lists legible

- Status: DONE (all four increments implemented and reviewed):
  1. Element metadata + construction specs (`ElementStyle`, `NoteHeadSpec`,
     `AccidentalMark`, `GraceKind`, `ArcPlacement`, `LayoutSpec`).
  2. Drawing geometry/flag records (`ViewportBounds`, `StaffGroupGraphics`,
     `PreviewFrame`, `StemGeometry`/`StemFlags`, `ArcDrawRequest`, record
     `BeamPosition`, `StemSide`, `StemPresence`).
  3. Range/event/action metadata (`RampSpec`, `NoteSpan`, `ActionMetadata`,
     `ToggleBinding`, `IntBinding`).
  4. Solver configuration (`PositionedMusicalElementConstraintsSolver.Config`,
     `Sinks`, `SideSinks`).
- Commit message: `Make long parameter lists legible`

- Goal: reduce long positional parameter lists and make call sites
  self-documenting by grouping related values into named domain types, enums,
  or specs. Booleans are only one case: the same problem applies to coordinate
  clusters, repeated numbers, ranges, primitive tuples, and mixed metadata.
  Preserve behavior, rendering output, layout, action IDs, menus, and shortcuts.
- Parameter smells to target (prefer the named shape over positional order):

  | Smell | Examples | Preferred shape |
  |---|---|---|
  | Consecutive or paired booleans | `NoteHeadItem` (`isCourtesyAccidental`, `grace`); `PositionedMusicalElement.drawArc` (`above`, `isTie`); `drawArticulations` (`hasStemUp`, `hasStemDown`); `StaffEditor.drawBackground(g, boolean fill)` | Enum/named mode (`AccidentalDisplay`, `ArcPlacement`, stem presence, background mode) or separate named methods |
  | Same-type numeric/coordinate runs | `PlayHighlight.clampView(x, y, prefW, prefH, visW, visH)` (6 ints); `PositionedMusicalElement.BeamPosition` (7 numeric/boolean fields); `drawStem` (10 mixed params); `ScoreEditor.drawBrace`/`drawBracket` (7 params); `InsertChoices.paintClef` (8 params) / `paintKeySignature` / `paintTimeSignature` | Existing AWT value types (`Point`, `Dimension`, `Rectangle`) where they fit, or focused geometry records (`ViewportBounds`, `GroupHeaderGeometry`, `BeamGeometry`, `PreviewBox`) |
  | Repeated ranges/ticks/lengths | `DynamicAutomationPlanner.addRamp(timeline, sampleTicks, start, end, previous, next)`; `MidiMessages.addShortMessage(...)`; `ScorePlayerVisitor.playNote(midiNote, start, soundingEnd, chainEnd, tie, velocityFactor)` | Small event/segment records (`RampSpec`, `NoteEvent`/`NoteSpan`) or named factories; leave low-level stable APIs alone if a record adds no clarity |
  | Mixed construction configuration | `PositionedMusicalElement` constructors (7 and 9 params); `NoteHeadItem` constructors (7, 8, 9 params); `SlurTieArc` constructors (7–9 params) | Immutable family specs/config records (`ElementStyle`, `NoteHeadSpec`, `PositionedMusicalElement.LayoutSpec`, `SlurTieSpec`) |
  | Long registration metadata | `SlurTieAction`, `StemDirectionAction`, `NoteAttributeAction`, `NoteDotAction`, `HairPinAction` (7–8 params mixing IDs, labels, mnemonics, key strokes, callbacks) | `ActionMetadata` record plus a small typed toggle binding |
  | Positional solver configuration | `PositionedMusicalElementConstraintsSolver` constructors (9–10 params) | `Config`/`LayoutSpec` record with named fields |

- Proposed solution patterns:
  1. **Value records for geometry and ranges.** Replace clusters of
     same-typed numbers with records carrying named fields and units
     (`ViewportBounds`, `GroupHeaderGeometry`, `BeamGeometry`, `ArcGeometry`,
     `RampSpec`, `NoteSpan`, `PreviewBox`). Use existing AWT types when the
     grouping is already standard (`Point`, `Dimension`, `Rectangle`).
  2. **Family specs for repeated construction metadata.** Introduce
     `ElementStyle` (`color`, `visibility`, `wide`) for the repeated element
     superclass/constructor triple, plus `NoteHeadSpec`,
     `PositionedMusicalElement.LayoutSpec`, and `SlurTieSpec` where they reduce
     call-site ambiguity; keep fields immutable and named.
  3. **Named enums/modes instead of boolean flags.** Use `AccidentalDisplay`
     (none/normal/courtesy), `ArcPlacement` (`ABOVE`/`BELOW`) + arc kind,
     stem-presence/placement types, and a background fill mode or explicit
     overloads. Avoid two consecutive boolean arguments anywhere.
  4. **Action metadata + toggle bindings.** Introduce `ActionMetadata` (`id`,
     `name`, `mnemonic`, `accelerator`, secondary key strokes) and a typed
     getter/setter toggle binding; action constructors take metadata plus
     behavior.
  5. **Solver configuration record.** Group solver construction inputs into a
     small `Config`/`LayoutSpec` record with named fields.
  6. **Named factories/builders only where they pay off.** Use concise named
     factories for two or three discriminated modes and builders only when
     there are many optional/defaulted fields; avoid generic option bags,
     `Map<String,Object>`, or mechanically wrapping every signature.
- Guardrails:
  - Do not turn one context parameter into a long list of collaborators or a
    generic service bag (see Steps 17–18); parameter grouping must stay within
    a family or domain concept.
  - Do not change stable interface signatures mechanically, such as
    `draw(Graphics2D, x, y, viewerMode, zoom, sdc)` or low-level MIDI command
    encoding, unless call sites and tests clearly improve.
  - Keep records small and single-purpose; do not introduce over-abstraction or
    double object allocation on hot rendering paths if it is avoidable.
  - Split into independently reviewable increments; stop when remaining
    parameter lists are already self-evident or a record adds indirection
    without removing ambiguity.
- Recommended implementation order (one reviewable increment per handoff):
  1. Element metadata + `NoteHeadItem`/`PositionedMusicalElement` construction
     specs and accidental/grace/arc flag enums.
  2. Geometry records for private draw/helper methods (`PlayHighlight.clampView`,
     `BeamPosition`/`drawStem`, `drawArc`, `drawArticulations`,
     `ScoreEditor.drawBrace`/`drawBracket`, `InsertChoices` preview helpers).
  3. Range/event records (`RampSpec`, `NoteSpan`) where MIDI/playback call sites
     improve, and action metadata/toggle bindings.
  4. Solver constructor configuration record if it still improves call sites.
- Docs: update `architecture/rendering-pipeline.md` element construction and
  drawing-helper notes, `architecture/action-system.md` action metadata if
  converted, `architecture/playback-pipeline.md` if event/ramp types change,
  and `architecture/layout-engine.md` if solver configuration changes; update
  `architecture/package-map.md` class inventory when new records/helpers are
  added.
- Verification per increment: focused rendering/action/layout tests
  (`TestNoteHeadItem`, `TestChordLayout`, `TestSlurTieDraw`,
  `TestNonWideAnchor`, `TestActionRegistry`, `TestEnterNoteAction`, playback
  automation tests, layout tests) then the full module suite; export docs.

# Outcome

- Edit synchronization: rebuild-only edits share `AbstractRebuildEdit`;
  targeted edit sync covers articulation, stem, bar style, hairpins, slur/tie,
  and lyrics; `TestEditModelSync` protects incremental/undo/redo contracts.
- Layout: positioned-element solver is compute-only, slice solver graphs are
  reused, cross-staff cycle conflicts are structurally resolved, accidental
  overhang is reserved, and monotonic spacing uses an explicit epsilon.
- Playback: `StaffPlaybackTimeline` is shared by all automation planners and
  `ScorePlayerVisitor`; MIDI output and the known bar-accidental approximation
  remain unchanged.
- God-class seams: `ScoreEditorLayoutScheduler`, `ViewportAnchorController`,
  `PlaybackHighlightController`, `StaffGeometry`, `StaffClefKeyCache`, and
  `MainFrameFileController` extracted with focused tests.
- Context coupling: view element families take `MusicFont`/metadata records
  directly; `ApplicationContext` remains the composition root, with
  `MultiBarRestStartElement` intentionally left app-scoped.
- Small hygiene: `ActionRegistry.register` rejects duplicates and
  `overrideStub` replaces initializer stubs explicitly; `DocExporter` is split
  into tested pipeline helpers.
- API legibility: long primitive/boolean/geometry/metadata/solver parameter
  lists replaced by named records, enums, specs, and bindings in Steps 21.1–21.4.
