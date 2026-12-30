---
type: Plan
title: "Complete Articulations & Expressions gaps"
description: "Plan for completing staccatissimo/marcato editing, pause playback for tempo variances, rfz/sfz dynamic variance behavior, expression anchor symbols, and lyricist/title-page rendering."
---

# Status

**COMPLETED** (2026-12-30) — implementation, tests, architecture/gap docs, and log completed.

# Current state (verified in code)

- **Staccatissimo / Marcato**: parsed (`NwcModelBuilder`), rendered (`ArticulationItem`), and played (`ScorePlayerVisitor`; staccatissimo quarter value, marcato velocity 3/2). Actions remain `StubAction` entries in `ActionInitializer` and are not wired into `MainFrame`/`NoteAttributeAction`; no toolbar buttons or selection-aware edit path.
- **Fermata / breath mark / caesura**: modeled as `TempoVariance` with `TempoVarianceStyle` pause modes and `Pause` in 16th-note units; parsed, saved, rendered, and editable through `TempoVarianceDialog`. Playback currently ignores pause styles: `TempoAutomationPlanner` only processes `isMidiRamp()` styles (accelerando/rallentando/ritardando/etc.).
- **Tempo variance pause playback**: same missing pause-delay behavior for fermata, breath mark, and caesura; `StaffPlaybackTimeline` currently advances only written element durations.
- **Dynamic variance rfz/sfz**: `DynamicVarianceStyle.RINFORZANDO` and `SFORZANDO` have `midiRamp=false`; parsed/rendered/editable via `DynamicVarianceDialog` (`Y`) but ignored by `DynamicAutomationPlanner` and `ScorePlayerVisitor`.
- **Expression anchor symbols**: partially implemented. Non-preserve-width elements already reserve a small cursor-sized slot and draw an anchor glyph in edit mode (`AbstractMusicalElement.drawAnchor`); the NWC editor options for custom "My expression anchor" glyph, anchor size, and object anchor size are not implemented or configurable.
- **Lyricist / title page**: `SongInfo` stores `lyricist` (and title, author, copyright), parsed/saved in `.mgz` and nwctxt, but no title-page or score-header rendering exists for these fields.

# Design and steps

## Step 1 — Wire staccatissimo and marcato actions/toolbar state

- Replace the stubs for `NOTE_ARTICULATION_MARCATO` and `NOTE_ARTICULATION_STACCATISSIMO` with real `NoteAttributeAction` instances in `MainFrame.initActions()`.
- Add toolbar toggle buttons and selection-aware state matching staccato/tenuto/accent; use the existing articulation shortcut keys (`VK_CIRCUMFLEX` for marcato, `VK_QUOTE` for staccatissimo) with the layout-independent character dispatcher covering shifted punctuation as needed.
- Ensure selection edit uses `EditArticulation`/targeted view update; entry state carries into note/chord insertion through existing articulation paths.
- Tests: action registration/selection toggle/entry state, rendered glyph/playback unchanged, undo/redo, toolbar state sync.

**Commit message:** `Wire staccatissimo and marcato note actions`

## Step 2 — Implement pause playback for tempo variances

- In `StaffPlaybackTimeline` (or a shared planner used by both timeline consumers), translate pause-style `TempoVariance` (`isPauseStyle()` and `pause > 0`) into a written-time silence gap:
  - Keep NWC compatibility: `Pause` is a count of 16th notes as documented in `TempoVarianceDialog`; convert via the current tempo/tick basis to a pause tick count (may be revisited later, but preserve this unit now).
  - insert the pause at the variance position/after its entry so subsequent notes, UI highlight triggers, automation curves, and ties are shifted consistently;
  - keep pause styles with `pause == 0` unchanged and do not apply pause to non-pause styles.
- Ensure UI-only messages advance through the pause (no notes sound), and tempo/tie/accidental state remains correct after the gap.
- Tests: fermata/breath/caesura with pause values shift stack start/end and playback timestamps; zero pause unchanged; non-pause variances unaffected; tempo changes around pause use correct timing.

**Commit message:** `Add pause playback timing for tempo variances`

## Step 3 — Implement rfz/sfz dynamic variance effects

- Define and implement NWC-compatible short accent behavior for `RINFORZANDO`/`SFORZANDO` (confirmed default: apply a one-note velocity emphasis at the next sounding element, using existing dynamic baseline/articulation conventions; revisit boost/duration if needed).
- Add the effect in `DynamicAutomationPlanner`/`ScorePlayerVisitor` without turning rfz/sfz into ramps.
- Tests: velocity boost appears on the intended note only, interacts correctly with surrounding dynamics/articulation factors, and does not alter crescendo/decrescendo ramps.

**Commit message:** `Add rfz and sfz dynamic variance playback`

## Step 4 — Expression anchor options

- Audit the existing non-preserve-width anchor implementation (`AbstractMusicalElement.drawAnchor`, `getAnchorWidth`, text/dynamic/tempo/sustain/dynamic-variance elements) and preserve selectable/movable anchor behavior.
- Add editor options matching NWC's Tools > Options anchor controls (confirmed against NWC 2.75a help, "Editor Options Dialog Tab"):
  - "My Expression Anchor"/"Custom Expression Anchor" toggle: off uses the default ship anchor; on switches to the custom pointer arrow that indicates the justification origin (hardcoded glyph, not user-customizable per the documentation);
  - "Size": amount of space reserved for the expression anchor relative to the current zoom level (NWC recommends about 1.0 with the custom anchor);
  - "Object Anchor Size": reserved size for default/object anchors.
- Persist the option values through `ApplicationOptions`/options serialization and apply them consistently to anchor drawing, hit/selection region, and layout reserved width; keep viewer mode free of anchors.
- Keep the default values compatible with the existing anchor behavior (default ship anchor, current cursor-derived size) and expose the options in `EditorOptionsPanel` (currently empty).
- Tests: option round-trip/defaults, anchor rendering/size changes in edit mode, viewer mode zero width, and existing non-wide anchor/selection tests.

**Commit message:** `Add expression anchor display options`

## Step 5 — File Info dialog for lyricist/title metadata

- Do **not** render title-page metadata in the score editor; NWC keeps these fields in the File Info dialog (`Ctrl-I`) rather than the staff canvas.
- Replace the current `ShowFileInfoAction` stub callback with a real File Info dialog editing `SongInfo` fields (`title`, `author`, `lyricist`, copyrights) with undoable score-model updates and `.mgz` persistence.
- Tests: dialog load/save/cancel and model update/undo, `.mgz` round-trip preservation; verify no title-page header is drawn in the editor.

**Commit message:** `Add File Info dialog for score metadata`

## Step 6 — Architecture, gap-analysis, tests, and docs

- Update `architecture/rendering-pipeline.md` (title-page/expression anchors/articulations), `architecture/playback-pipeline.md` (pauses, rfz/sfz), `architecture/action-system.md` (new articulation actions), and `architecture/parsing-pipeline.md` (expression anchor parse/model).
- Update `context/gap-analysis.md` Articulations & Expressions rows and summary counts; update `nwc/keyboard-shortcuts.md` for added shortcuts.
- Add focused tests, run `mvn -q -pl Macchiato-gui test`, append dated log, and re-export docs with `bin/export_doc.sh`.

**Commit message:** `Document and verify articulation and expression completion`


# Outcome

- Step 1: staccatissimo/marcato actions, toolbar buttons, selection edit, entry state, shortcuts.
- Step 2: pause-style tempo variance playback in 16th-note units.
- Step 3: rfz/sfz one-note velocity accents (1.25x/1.5x).
- Step 4: custom expression anchor options, hidden notation color, expression/object anchor sizes.
- Step 5: File Info dialog replacing incorrect in-score title rendering; includes Comments round-trip.
- Step 6: architecture docs, gap-analysis closeout, logs, and docs export.
