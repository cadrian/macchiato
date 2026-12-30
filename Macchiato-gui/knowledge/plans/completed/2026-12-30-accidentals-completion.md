---
type: Plan
title: "Complete accidental support: double accidentals, courtesy accidentals, tied-note playback across barlines"
description: "Plan for wiring the remaining accidental actions, adding courtesy toggling and toolbar state, fixing tied-note pitch carryover across barlines, and correcting architecture/gap-analysis documentation."
---

# Status

**COMPLETED** (2026-12-30, user-approved) — implementation, tests, architecture/gap docs, and log completed.

# Goal

Close the accidental gaps without inventing a hidden-accidental model:

- **Double sharps / double flats** — model, parser, renderer, toolbar, and `.mgz` already support them; wire real menu actions and verify end-to-end.
- **Courtesy accidentals** — parsed, rendered in parentheses, preserved by edits, and round-tripped in `.mgz`; add the toolbar button, `(` shortcut, next-entry state, and selection toggle.
- **Tied notes across barlines** — NWC normally omits a repeated accidental on a tied continuation but still plays the tied pitch correctly. Writing an accidental on a tied note is still allowed: NWC displays it and it overrides the carried pitch. Fix playback pitch carryover across bars instead of adding a hidden accidental property.

# Current state (verified against code)

| Area | Existing support | Real gap |
|---|---|---|
| `Accidental` model | `NATURAL`, `SHARP`, `FLAT`, `DOUBLE_SHARP`, `DOUBLE_FLAT` | none |
| nwctxt import | `POSITION` regex accepts `[nb#xv]`; `x`/`v` map through `Accidental.of`; courtesy `)` parsed on note/chord positions | none |
| Rendering | `NoteHeadItem` draws all five accidentals and parenthesized courtesy glyphs | none |
| `ChordLayout` | reserves accidental columns/overhang for present accidentals | none for this plan |
| `.mgz` round-trip | enum accidentals and courtesy flags serialized/read for primary and second chord voices | none |
| Toolbar | five accidental buttons; clicks route through `ScoreEditor.selectAccidental` and selection-aware `EditAccidentals` | no courtesy button / next-entry state |
| Menu actions | `NOTE_ACCIDENTAL_DOUBLE_FLAT`, `NOTE_ACCIDENTAL_DOUBLE_SHARP`, `NOTE_ACCIDENTAL_COURTESY` are `StubAction`s in `ActionInitializer` | wire actions; `(` is assigned to the courtesy stub |
| Courtesy editing | `EditAccidentals` preserves/clears courtesy flags during accidental set/remove | no courtesy toggle command |
| Tied playback | `Clef.calculateMidiNoteAndUpdateKeySignature` resolves pitch from current bar key/accidental; `ScorePlayerVisitor.playNote` extends ties only when calculated MIDI pitch matches | a tied continuation with no stored accidental in the next bar is re-resolved from the new bar key and can sound/stop incorrectly |

## Where the "hidden accidental" notion came from

`knowledge/nwc/features.md` lists "Hidden accidentals for tied notes across
bar lines" in NWC's feature inventory. That phrasing describes NWC's behavior
of not writing/showing a repeated accidental on a tied continuation, not a
separate per-note hidden flag. NWC omits the accidental from the file and
plays the tied pitch correctly; an explicit accidental on a tied note is still
allowed, is displayed normally, and overrides the carried pitch. Remove the
hidden-display interpretation from the plan and gap analysis; do not add an
`AccidentalMark.Style.HIDDEN` or similar field.

# Design decisions

## 1. Double sharps / double flats

- Replace the two `StubAction` registrations with `SelectAccidentalAction` instances using
  `Accidental.DOUBLE_FLAT` and `Accidental.DOUBLE_SHARP`.
- Keep the existing toolbar buttons and their selection-aware path; no divergence between
  menu, toolbar, and keyboard behavior.
- No new default accelerators unless requested; double accidentals remain clickable and
  menu-selectable, and work as next-entry defaults when there is no selection.
- Verify `x`/`v` parsing, `EditAccidentals` toggle/remove, rendering glyph choice, and `.mgz`
  round-trip with focused tests.

## 2. Courtesy accidentals

- Add a sixth accidental-group toolbar toggle button showing a pair of parentheses
  (matching the user's NWC toolbar), after the five accidental buttons.
- Replace `NOTE_ACCIDENTAL_COURTESY`'s stub with a real action bound to `(`.
- Selection behavior per target notehead:
  - if the target has no explicit accidental: set `Accidental.NATURAL` with courtesy
    enabled (parenthesized natural);
  - if the target already has courtesy enabled: clear courtesy but keep the accidental
    (the natural/sharp/etc. remains and must be cleared with its own accidental
    command, e.g. `7` for natural);
  - otherwise: enable courtesy on the existing accidental.
- Apply the same transition to all selected noteheads/chord second voices, snapshotting
  each target for undo/redo and updating views in place through
  `NoteHeadItem.updateAccidental` + `invalidateLayout` + refresh. Mixed selections
  transition each target independently; no partial mutation on undo failure.
- No selection: toggle the next-entry courtesy state shown by the toolbar button.
  Entering a note/chord with courtesy active wraps the selected accidental; when no
  accidental is selected it uses a parenthesized natural. Courtesy remains visible as
  toolbar state; choosing another accidental or clearing it follows the existing
  accidental-button behavior.
- Keep the `(` shortcut wired to the same selection-aware command and toolbar state.
- Keep parenthesis glyphs from `accidentalParensLeft`/`accidentalParensRight` as already
  implemented; layout must continue reserving the wider parenthesized accidental width.

## 3. Tied-note playback across barlines

- Do not add any hidden accidental display or model flag. A tied continuation with no
  stored accidental renders nothing; a tied continuation that does have an explicit
  accidental renders it normally.
- Fix sounding pitch resolution for tied continuations: when a notehead is tied from the
  previous same-position notehead **and carries no explicit accidental**, its effective
  alteration/MIDI pitch must carry over from the tie source even if the barline reset the
  bar key signature or a key change occurred.
- An explicit accidental on a tied continuation takes precedence: display it and use its
  alteration for playback (and normal bar accidental state updates).
- Apply this consistently in both playback paths (`StaffPlaybackTimeline` context and
  `ScorePlayerVisitor` emission) using shared tie-aware pitch resolution, covering
  primary and chord second voices.
- Do not leak an implicitly carried tie alteration into the new bar's accidental state for
  later untied notes; later notes still follow the new bar's key signature unless they
  carry their own accidental.
- Preserve existing tie-chain behavior: no note-off between tied segments; orphan ties
  finalize as today; broken ties and grace notes remain unchanged.
- Tests: a tied note without a continuation accidental across a barline with a key
  change/bar reset sounds the tied pitch, extends the tie chain, renders no accidental on
  the continuation, and does not alter following notes; an explicit accidental on a tied
  continuation displays and overrides the carried pitch; chord-member tie coverage;
  `.mgz` reload without an accidental on the continuation.

# Architecture changes (implementation-time)

- `rendering-pipeline.md`: document accidental rendering already supports five glyphs plus
  parenthesized courtesy; note that tied continuations have no accidental glyph because the
  model carries no accidental, not because of a hidden-display mode.
- `parsing-pipeline.md` / domain model shape: note existing `x`/`v` parsing and courtesy `)`
  marker; document that tied-note pitch carryover is a playback rule, not a stored accidental.
- `playback-pipeline.md`: document tie-aware pitch resolution across barlines for both
  `StaffPlaybackTimeline` and `ScorePlayerVisitor`.
- `action-system.md`: reflect real double-accidental and courtesy actions plus the courtesy
  toolbar toggle/next-entry state.
- `package-map.md`: update `AccidentalMark`/`NoteHeadItem`/`SlurTieLinker` descriptions if
  helper methods are added.
- `context/gap-analysis.md`: mark double
  accidentals and courtesy implemented; rename/replace the misleading "Hidden accidentals
  for tied notes" row with "Tied notes across barlines / implicit accidental carryover"
  (and mark implemented after the playback fix), update Accidentals summary counts, and
  remove stale wording.
- `nwc/features.md`: keep the NWC feature wording but clarify it means implicit pitch on
  tied continuations, not a visible hidden-accidental control.

# Test plan

- Parser/model tests:
  - parse `x`/`v` double accidentals and courtesy `)` markers for note and chord positions;
  - `.mgz` round-trip preserves double accidentals and courtesy flags.
- Accidental edit tests:
  - double accidental toggle/set/remove on selected note and chord voices;
  - courtesy per-target transitions (none -> courtesy natural, courtesy -> plain accidental,
    accidental -> courtesy accidental), toolbar/next-entry state, `(`, undo/redo, and
    targeted view updates.
- Tied playback tests:
  - tied note without a stored continuation accidental across a barline keeps the source
    pitch and tie chain in both playback paths;
  - key change at the barline does not change the tied pitch;
  - explicit accidental on a tied continuation is displayed and overrides carried pitch;
  - following untied notes in the new bar use the new bar's key/accidental state;
  - chord second voices, broken ties, mutes, and `.mgz` reload.
- Run: `mvn -pl Macchiato-gui test`.

# Next step after confirmation

Implement in order: (1) wire double/courtesy actions, toolbar button/state, and tests,
(2) fix tie-aware playback pitch carryover across barlines and tests, (3) update
architecture docs and gap analysis, then append a dated `knowledge/log/2026-12-30-*.md`
entry and re-export docs with `bin/export_doc.sh`.

# Outcome

- Double sharp/flat menu actions wired to `SelectAccidentalAction`; parser/render/toolbar/selection/`.mgz` coverage verified.
- Added courtesy toolbar button, `(` hotkey (`SelectCourtesyAction`), next-entry courtesy state, and per-notehead `EditCourtesyAccidentals` toggle semantics.
- Added shared `TiePitchTracker` used by `StaffPlaybackTimeline` and `ScorePlayerVisitor` to carry implicit tied pitch across barlines while explicit continuation accidentals still override.
- Updated rendering/parsing/playback/action/package architecture docs, `context/gap-analysis.md`, `nwc/features.md`, and the log.
- Verification: `mvn -q -pl Macchiato-gui test` -> `Tests run: 524, Failures: 0, Errors: 0, Skipped: 0`.
