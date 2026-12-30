---
type: Plan
title: "Full tie implementation: editing, selection, entry, rendering, and playback rules"
description: "Plan for making `/` tie editing work end-to-end from the current partial implementation, with NWC-compatible pitch/selection/entry rules and regression coverage."
---

# Status

**COMPLETED** (2026-12-30) — all steps implemented, documented, and verified.

# Goal

Make the `/` tie command work end-to-end like slurs, with complete rules for note/chord selection, entry arming, immediate playback/render updates, per-notehead ties, and cross-bar pitch behavior.

# Current state (verified against code and logs)

Existing support:

- **Model**: `SoundingElement` has a legacy whole-element `tie` boolean plus per-notehead `ties[]`; `Chord` adds secondary-voice `ties2[]`. `.mgz` serializes both portions.
- **nwctxt import**: `Pos:...#^` / `^` markers set per-notehead ties; `Opts:Tie=...` sets direction and the whole-element tie; slurs use the same machinery.
- **Rendering**: `SlurTieLinker` creates `SlurTieArc.Type.TIE` arcs from model flags; `PositionedMusicalElement.drawSlurTies` supports all-position ties, partial per-pitch ties, and broken ties around intervening clefs. Direction rules in `TestSlurTieArc`.
- **Playback**: tie chains merge note-on/off by MIDI pitch; `TiePitchTracker` now carries implicit tied pitch across barlines/key changes; muted events break/finalize ties.
- **Editing**: `SlurTieAction` (`/`) is real, not a stub; with a selection it calls `ScoreEditor.toggleTieOnSelection` / `EditTieSelection`, without a selection it arms next-entry tie mode; `EditAddArticulatedNote` and `EditAddArticulatedChordNote` apply the armed tie on note/chord-member entry.
- **Existing tests**: selection toggles flags, partial-chord unset, armed entry sets `isTie`, and tie selection relinks arc collections. They do **not** verify a `/` key event end-to-end, rendered tie pixels, or the full NWC rule matrix below.

Likely failure/gap areas to reproduce first:

1. `/` and `;` share the same action dispatch, but the repo has no end-to-end keybinding test for `/`; slash may be failing at dispatch, selection targeting, or render linking rather than model support.
2. `toggleTieOnSelection` currently clears **all** selected ties when **any** selected element has a tie, then rebuilds ties only between selected elements (single-selected case ties to the next element); it does not model NWC's per-notehead tie matching rules completely.
3. Legacy whole-element `isTie()` and per-notehead `isTie(index)` are both queried in different paths; selection/clear/undo can disagree when both representations are present.
4. Tie arcs require matching target staff positions/pitches; flags can be set even when the immediate next element has no matching pitch, producing a silent no-visual tie rather than a clear rule/outcome.
5. No detailed NWC tie-rule documentation exists in `knowledge/`; `knowledge/nwc/keyboard-shortcuts.md` only states `/` toggles ties on selection or arms next entry, and the older log records implementation notes rather than the full interaction rules.

# Design decisions to lock with the user

These are the rule questions that are not fully derivable from the current code:

1. **Armed next-entry tie (`/` with no selection)**
   - Does armed mode mark each newly entered note/chord as tied to the **following** note (current behavior), or does it mean the newly entered note is tied to the **previous** same-pitch note?
   - Does the arm stay active across multiple notes, and what happens on chord-member entry (`Ctrl+Enter`) / rests / different pitches?
2. **Single-note / single-chord tie**
   - Should `/` tie the selected note/chord to the next element of the same pitch (including an unselected next element), and no-op if no matching pitch follows?
   - For a chord, should `/` tie every matching notehead, or only selected noteheads?
3. **Multi-note / multi-chord selection**
   - Should ties be created between consecutive selected elements by matching staff position, with the last selected element tying to the next matching unselected element, or only internally as today?
   - If some selected elements already have ties, should `/` clear all, toggle only the matching noteheads, or apply all-or-nothing to the selection?
4. **Pitch matching**
   - Should tie flags require same staff position/pitch in the next sounding element; what happens when the next element differs in pitch, is a rest, or is separated by a barline/clef?
5. **Chord partial ties**
   - Confirm partial ties on individual primary/secondary chord noteheads are expected, including whether selecting a chord should allow tying specific members or always all members.
6. **Cross-bar and broken ties**
   - Confirm whether a tie may pass across a barline/key change (yes by current behavior) and how an intervening clef should render (current behavior: broken tie stubs around the clef).
7. **Toggling**
   - When selected noteheads are tied and the user presses `/`, should only the noteheads already tied be untied while untied members get tied, or should a partially tied selection clear all tied members first?

# Proposed architecture and implementation steps

## Step 0 — Reproduce the `/` failure with a regression test

**Commit message:** `Add tie action and rendering reproduction tests`

- Add a focused test that invokes the actual `ActionId.NOTE_ARTICULATION_TIE` action (not just `ScoreEditor.toggleTieOnSelection`) in three modes:
  - selection of two same-pitch notes;
  - selection of one note with a same-pitch next note;
  - armed entry (`/` with no selection, then `Enter` notes).
- Verify model flags, linked tie arc collections, and a rendered pixel check (`TestSlurTieDraw`-style) for a visible tie.
- Capture the current failure in the dated log before changing rule semantics, so the fix addresses the real `/` symptom rather than only expanding the model.

## Step 1 — Normalize tie model semantics

**Commit message:** `Normalize tie state across legacy and per-notehead flags`

- Decide on one canonical representation at the model boundary:
  - keep per-notehead `ties[]`/`ties2[]` for notes/chords;
  - treat legacy whole-element `tie` as the "all positions tied" shorthand, or migrate all edit/entry paths to per-notehead flags while preserving `.mgz`/nwctxt compatibility;
  - make `hasAnyTie`, `isFullyTied`, selection state, and display/playback read the same effective state.
- Add helpers for effective tie state per notehead and per chord voice, and ensure note/chord conversion (`new Chord(note)`) preserves both tie arrays and legacy flag.
- Ensure `.mgz` round-trip keeps both legacy and per-notehead tie data stable; nwctxt import remains compatible.

## Step 2 — Implement the agreed NWC editing rules

**Commit message:** `Implement NWC-compatible tie selection and toggling rules`

- Introduce a pure tie-edit planner (similar to `BeamEditPlanner`/`TupletEditPlanner`) that computes per-notehead tie changes from:
  - selected sounding elements;
  - immediate next sounding element(s) and their staff positions;
  - current per-notehead tie state;
  - the agreed toggle/clear mode.
- Rules to encode from confirmation:
  - single selection ties only noteheads that have a matching pitch in the next sounding element, and reports/no-ops when no match exists;
  - multi-selection applies matching across the selected span and (if confirmed) to the next element after the last selected note;
  - partial chord ties operate per notehead; the last untied/mismatched member stays unchanged;
  - clear/toggle behavior matches the confirmed all-or-nothing or per-notehead rule.
- Keep edits undoable through per-notehead snapshot (`EditTieSelection`) and use targeted `rebuildSlurTies` so the view stays current without a full rebuild.
- Wire `/` and toolbar tie state through one command path; ensure `isTieOnSelection` reflects effective state and armed state remains independent of selection edits.

## Step 3 — Entry arming and chord-member entry

**Commit message:** `Align armed tie entry and chord-member handling`

- Align armed tie entry with the confirmed rule: set the outgoing tie flag on the newly entered note/chord member (or tie it to the previous note if that is the confirmed behavior).
- Handle chords/partial members, same-pitch matching, rest/bar interruptions, and persistent arm state consistently with slurs but honoring tie-specific pitch rules.
- Ensure incremental insert paths (`EditAddNote`, `EditAddChordNote`) and articulated rebuild paths apply tied state identically.
- On armed entry where the next note is different pitch or separated by a rest, follow the agreed rule (reject/no-op vs leave a broken flag).

## Step 4 — Rendering and playback consistency

**Commit message:** `Keep tie rendering and playback consistent with matched pitches`

- Keep `SlurTieLinker` as the single source for tie arc validity:
  - only create arcs for consecutive sounding elements with matching staff positions;
  - preserve broken-tie rendering across clefs;
  - preserve all-position ties for whole-chord legacy flags and per-pitch ties for partial chords;
  - remove orphan flags or leave them semantically inert according to the agreed rule.
- Ensure `drawSlurTies`/`PositionedMusicalElement` renders ties in the same visual style as slurs (flat arc, correct side, no collision regression).
- Playback continues to use tie-aware `TiePitchTracker` and `ScorePlayerVisitor` chains; add tests for rejected/mismatched ties not extending incorrectly and for explicit accidental overrides.

## Step 5 — Architecture, gap-analysis, and tests

**Commit message:** `Document tie rules and expand tie test coverage`

- Update `architecture/parsing-pipeline.md` for canonical tie state/edit planner and `EditTieSelection` behavior.
- Update `architecture/rendering-pipeline.md` for tie arc matching/broken ties/direction rules.
- Update `architecture/playback-pipeline.md` for tie-chain pitch matching and rejected/broken tie semantics.
- Update `architecture/action-system.md` for `/` command/armed state/selection behavior.
- Update `context/gap-analysis.md` tie row with the final implemented rule set and remaining limitations.
- Add focused tests:
  - action-level `/` dispatch (selection and armed modes);
  - single/multi-note and chord matching, partial chords, toggling/clearing, undo/redo;
  - same-pitch requirement, next-element mismatch, rest/barline/clef interruptions;
  - armed entry for notes, chords, repeated armed notes, undo;
  - rendered tie pixels and direction;
  - playback tie chain merge/broken/muted/explicit-accidental behavior.
- Run `mvn -q -pl Macchiato-gui test`; update the dated log and re-export docs with `bin/export_doc.sh`.


# Outcome

- Step 0: reproduction tests identified legacy tie clearing and mismatched-pitch silent flags; tie rendering action was verified.
- Step 1: canonical per-notehead tie state with legacy whole-element compatibility in model queries, snapshots, and undo.
- Step 2: matching-target tie editing, single-selection next-element targeting, no-op unmatched toggles.
- Step 3: armed entry and chord-member/dialog insertion use canonical per-notehead flags.
- Step 4: tie arcs require matched target positions in linking/rendering; playback covers mismatched ties and explicit accidental overrides.
- Step 5: architecture docs, gap analysis, log entries, and docs export updated.
- Additional fixes: selection tie edits now refresh UI/toolbar state, `EditAddNote` links model/view immediately, and single-character shortcuts are dispatched layout-independently (including `/`, `.`, and Tab bar insertion).
