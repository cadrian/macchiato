---
type: Plan
title: "Complete muted notes and hidden notes/items"
description: "Status: COMPLETED — corrected muted note/chord playback timing without adding visuals (NWC parity) and completed Visibility/Hidden behavior for notes, rests, and other items in editor and viewer modes."
---

# Status

**COMPLETED** — both steps implemented and verified; see Outcome below.

# Goal

Finish the two remaining Notes & Rests gaps honestly reported by the gap
analysis:

- **Muted notes** — parsed/saved/editable in `NoteDialog`, but playback has a
  timestamp bug (`visitNote`/`visitChord` return before advancing time). NWC
  shows no special visual indication for muted notes, so we keep the same
  behavior: muted notes are silent in playback but look like normal notes in the
  editor.
- **Hidden notes/items** — parsed/saved/editable through `VisibilityPanel`, and
  hidden elements are partly drawn with the hidden-notation theme color, but
  `Visibility` print variants have TODOs, custom notehead colors can override
  the hidden color, viewer-mode hiding/layout needs verification, and the
  behavior lacks comprehensive tests.

This plan does not change staff-level Mute List behavior (`Mute staves` remains
its own gap) unless a shared mechanism is explicitly needed.

# Current state

- `SoundingElement.muted`, `NoteDialog` “Muted” checkbox, `Opts:Muted` parser,
  and `.mgz` round-trip already exist. `ScorePlayerVisitor.visitNote` and
  `visitChord` return immediately when muted, before computing duration,
  clearing grace delay, emitting UI trigger messages, or advancing timestamp;
  muted notes therefore shift later playback earlier. A prior log explicitly
  documented this as pre-existing.
- `StaffPlaybackTimeline.updateBarKeySignature` skips muted notes when updating
  bar accidentals (preserve this behavior unless tests show otherwise).
- `Visibility` already has `DEFAULT`, `ALWAYS`, `TOP_STAFF`,
  `SINGLE_STAFF_PRINTS`, `MULTI_STAFF_PRINTS`, `NEVER`; parser, `.mgz`, all
  element dialogs, and `VisibilityPanel` support it. `AbstractMusicalElement`
  implements `NEVER`/`TOP_STAFF`/`ALWAYS`/`DEFAULT` partially:
  `SINGLE_STAFF_PRINTS` and `MULTI_STAFF_PRINTS` return `true` with a TODO.
  `getColor()` selects active/inactive hidden-notation colors in edit mode, while
  many draw paths already use it; however `NoteHeadItem`'s per-notehead color can
  override hidden styling, and viewer-mode hidden layout/width checks are
  inconsistent across element classes.
- `ScoreEditorBarsHeader` currently draws bar markers/numbers only. The
  gap-analysis row still mentions a bar-number-panel muted indicator, but NWC
  has no such visual distinction and the desired behavior is to keep notes
  visually unchanged when muted; Step 1 will correct the gap-analysis note.

# Design

## Muted notes and chords

### Playback semantics

- Muted notes and chords must be **silent while occupying their full written
  duration on the playback timeline**:
  - normal muted note/chord: no note-on/note-off events, but timestamp advances
    by the same written duration as an unmuted element (chord uses its existing
    `duration2` min-duration rule); UI-only trigger messages are still emitted so
    playback highlighting/auto-scroll advances through silent spans;
  - muted note/chord with pending grace delay: consume/clear the grace delay at
    the main note's start without sounding the main note (the grace itself still
    sounds normally unless also muted); advance to the written end;
  - muted grace note/chord: produce no sound and contribute no grace delay
    (matches current early-return behavior without corrupting the next note);
  - ties/slurs: muted members do not emit notes or extend/continue tie chains;
    finalize/break orphan ties at the muted event boundary consistently with
    unmuted event handling;
  - muted elements still advance the bar/timeline exactly as unmuted elements,
    and muted notes do not update bar accidental state (preserve existing
    `StaffPlaybackTimeline` rule).
- Hidden elements are **not** muted: `Visibility.NEVER`/hidden items still play
  normally; verify this explicitly in playback tests.
- Do not alter `PlaybackTimeline` written durations or start/highlight semantics
  for unmuted scores.

### Editor appearance

- Keep muted notes visually identical to unmuted notes, matching NWC: no bar
  number badge, no color/alpha change, no overlay marker, and no layout change.
  Mute is an audible-playback property only; the existing `NoteDialog` “Muted”
  checkbox remains the editing path.
- Ensure mute state is preserved across duration, stem, beam, tuplet, and other
  property edits (existing copy/edit paths); test that muted and unmuted views
  paint identically (unless selected/play-highlighted).

### Tests

- `TestScorePlayerVisitor`/`TestStaffPlaybackTimeline`:
  - muted note between unmuted notes keeps subsequent note timestamps aligned
    (no early shift), emits no MIDI note events for the muted note, and still
    emits UI triggers at its written boundaries;
  - muted chord including `duration2` advances by the correct min duration and
    emits no note events;
  - muted grace contributes no delay; muted main after unmuted grace clears the
    delay and keeps subsequent timing;
  - muted tied member breaks/does not extend tie chains;
  - hidden (`Visibility.NEVER`) notes still sound normally.
- Visual regression test: a muted note/chord renders identically to the same
  unmuted element in the editor (no indicator or hidden-style tint), while its
  model/playback behavior remains muted.

## Hidden notes/items / Visibility completion

### Visibility semantics

Centralize visibility evaluation in a small pure helper
(`VisibilityResolver` or `VisibilityContext`) rather than scattered switches:

| Visibility | Editor mode | Viewer/print mode |
|---|---|---|
| `DEFAULT` / `ALWAYS` | visible normally | visible normally |
| `NEVER` | visible but styled with active/inactive hidden-notation color so it remains selectable/editable | hidden, zero layout width |
| `TOP_STAFF` | visible normally on top staff; on other staves visible dimmed (since not visible on printed page there) | visible only on top staff; hidden elsewhere |
| `SINGLE_STAFF_PRINTS` | visible dimmed in editor (not printed in current multi-staff context) | visible only in a single-staff print/viewer context (currently `staffCount == 1`), otherwise hidden |
| `MULTI_STAFF_PRINTS` | visible dimmed in editor | visible in multi-staff viewer/print context (`staffCount > 1`), hidden in single-staff context |

- The viewer currently approximates print rendering; document that single-staff
  print selection is not implemented, so the staff-count/context rule is the
  explicit approximation for now.
- Hidden items remain selectable/editable in editor mode; they are hidden only
  in viewer mode (drawing and preferred-width checks apply only when
  `viewerMode`).
- `AbstractMusicalElement` should expose `isVisible()`/`isVisible(VisibilityContext)`
  and consistent `getColor()`; `PositionedMusicalElement` and all timeless view
  elements must:
  - use hidden-notation color for any non-visible element in editor mode;
  - honour explicit hidden color over per-notehead `noteheadColor` (hidden
    style wins in editor; viewer omits it);
  - omit drawing and reserve zero width in viewer mode for hidden elements;
  - preserve normal rendering for visible elements.
- Check hidden behavior across noteheads, accidentals, stems, beams, tuplets,
  rests, clefs, key/time signatures, bars, dynamics, tempo, text, endings,
  pedals, MPC, lyrics/articulations/slurs: hidden state should consistently
  dim/omit the whole element rather than only its base glyph; beam/tuplet/slur
  auxiliary drawing should follow the owning element's visibility and color.
- Layout: viewer-mode hidden elements contribute zero preferred width so
  spacing collapses consistently; edit-mode hidden elements keep their layout
  width and position so users can select/edit them.
- Editing path remains `VisibilityPanel` in all element dialogs; ensure
  `VisibilityPanel` labels/values round-trip correctly and preserve hidden state
  through all copy/edit dialogs (including `TempoDialog`, `NoteDialog`,
  `RestDialog`, etc.).

### Tests

- `TestVisibility` / `TestHiddenItems`:
  - pure resolver table tests for all six visibility values across editor,
    viewer, top/non-top staff, single/multi staff;
  - editor paint test: hidden note/rest/item drawn in active/inactive hidden
    color, notehead color override does not defeat hidden styling, selection
    still works;
  - viewer paint/width tests: hidden elements produce no pixels and zero layout
    width; visible elements unchanged; hidden notes are not omitted from
    playback;
  - round-trip/edit tests: Visibility changes through `NoteDialog`/`RestDialog`
    and `VisibilityPanel` preserve model and view, undo/redo, and all other
    element dialogs;
  - add/update existing rendering tests for note/rest/clef/bar/text/beam/tuplet
    hidden combinations.

# Steps

## Step 1: Correct muted playback

- Commit message: `Fix muted note playback timing`
- Refactor `ScorePlayerVisitor.visitNote`/`visitChord` to advance written
  time, clear grace delay, finalize/break ties, and emit UI-only triggers for
  muted elements while suppressing all note MIDI events; keep hidden elements
  audible.
- Keep muted notes visually unchanged (no bar-number-panel or note-drawing
  indicator, matching NWC).
- Add focused playback tests (muted note/chord/grace/tie/timing/UI, hidden
  still audible, muted/unmuted visual parity), plus a check that mute is
  preserved across property edits.
- Update `architecture/playback-pipeline.md`, gap-analysis (correct the stale
  muted-indicator claim), and add log.

## Step 2: Complete Visibility/Hidden behavior

- Commit message: `Complete hidden item visibility handling`
- Add pure `VisibilityResolver`/context and wire `AbstractMusicalElement`,
  `PositionedMusicalElement`, timeless elements, and all draw/width paths to
  consistent viewer/edit hidden behavior and hidden-color styling; fix
  notehead-color override and beam/tuplet/slur/articulation auxiliary drawing.
- Verify viewer layout collapses hidden elements; editor keeps selection/edit
  geometry.
- Add focused resolver/paint/layout/edit tests across element types and
  visibility modes; verify hidden items still play.
- Update architecture/rendering and parsing docs, gap-analysis, and add log.

# Guardrails

- Preserve parsed/saved model fields and formats: no new persisted fields are
  needed for muted/hidden; `.nwctxt` and `.mgz` round-trip must remain valid.
- Do not change audible playback, timing, highlight, or viewer appearance for
  unmuted/visible elements.
- Muted means silent but time-consuming, highlight-advancing, and visually
  identical to unmuted notes (NWC parity); hidden means omitted from
  viewer/print but still audible and editable in editor.
- Keep all Swing mutations/paints on the EDT; no visual mute indicator or layout
  change is introduced.
- Add focused tests, then run
  `mvn -q -pl Macchiato-gui -Dmacchiato.test=true test`; run
  `./bin/export_doc.sh` after knowledge updates.

# Outcome

Both steps completed:

1. **Muted playback**: `ScorePlayerVisitor` now keeps muted notes/chords on
   the written timeline (advance by duration / chord min duration, clear grace
   delay, break/finalize ties, emit UI-only triggers) while preventing MIDI note
   events; muted graces add no delay; hidden notes remain audible. No visual
   muted indicator was added (NWC parity). Tests in `TestScorePlayerVisitor` and
   `TestMutedNoteDisplay` cover timing, UI triggers, grace/tie/chord behavior,
   hidden audibility, visual parity, and mute preservation across edits.
2. **Visibility/Hidden**: added pure `VisibilityResolver` covering all six
   visibility modes in editor vs viewer contexts; `AbstractMusicalElement`
   exposes context-aware visibility/color and active/inactive hidden styling;
   viewer mode omits hidden items and collapses preferred width; editor keeps
   them selectable/editable; notehead color overrides yield to hidden styling;
   viewer beam/tuplet group rendering counts only visible members; all element
   draw/width paths use explicit viewer-mode visibility. Tests in
   `TestVisibility` cover resolver modes, editor hidden color vs notehead color,
   viewer omission/zero width, print-mode variants, and mixed visible/hidden
   beam/tuplet rendering.

Final verification: full suite 520 tests, 0 failures, 0 errors; gap-analysis
Notes & Rests updated to 12/15 full (80%); docs re-exported.
