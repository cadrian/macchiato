---
type: Plan
title: "MVC refactor: nwc.model as single source of truth"
description: "Status: DONE — 2026-11-22. "
---


**Status: DONE — 2026-11-22**. Implemented with incremental view-cache sync
(instead of full rebuild) for performance; see
`knowledge/log/2026-11-22-mvc-model-as-source-save-load.md` and
`knowledge/log/2026-11-22-mvc-incremental-model-sync.md`.

# Goal

Make `nwc.model.Score` the only authoritative store of a score's musical
content. The GUI (`ScoreEditor`, `StaffEditor`, element tree) becomes a view
that is rebuilt from the model after every mutation. No parallel musical state:
elements, staves, bars, notes, chords, durations, articulations all live once,
in the model. The `.mgz` codec then round-trips the model directly, and the
save/load stage is trivial.

# Current problem

- `NoteEditorBuider.fillEditor(score)` copies the parsed `Score` into an
  independent GUI element tree (`StaffEditor` list of `MusicalElement`).
- Editor actions then mutate that GUI tree; the domain `Score` is left stale.
- Save would have to reverse-engineer a `Score` from the GUI tree (or keep two
  copies in sync), which is the duplication this refactor removes.
- `Score`/`Staff` still contain some `final` fields from the editor's default
  style; those are not model invariants and become mutable.

# Decision

**One source of truth: `nwc.model.Score`.**

- Actions mutate the model.
- The model notifies its view.
- The view rebuilds its render tree/cache from the model.
- View-only state (cursor, selection, zoom, viewer mode, viewport) stays in the
  view layer and is restored after rebuild; it is never authoritative musical
  data.

# Workstreams

## 1. Model completion + mutability

- Remove needless `final` on `nwc.model` fields where mutation is legitimate
  (`Score.header`, `Score.properties`, `Score.staves`, `Staff` collections,
  and similar).
- Add the operations the editor needs, on the model:
  - `Staff.elements()` access, `addElement`, `insertElement(index, element)`,
    `removeElement(index)`, `indexOf(element)`
  - `Score.staves()` access, `addStaff`, `removeStaff(index)`
  - note/chord/rest insertions and removals on `Staff` or a small
    `ScoreManipulator` in `nwc.model`
- Keep enums/`Duration`/`SoundingElement` sets as the scalar model data they
  already are.

## 2. Rebuild primitive

- Add `ScoreEditor.rebuild(ViewModelAnchor anchor)`:
  - snapshot cursor (staff index, musical position+pitch, bar anchor), zoom,
    selection per staff, viewer mode, and viewport anchor;
  - clear the `StaffEditor` view list;
  - re-run `NoteEditorBuider.fillEditor(score)` (already reusable);
  - restore the anchors (existing `ViewportAnchor` machinery is reused).
- This is the single "model changed" entry point. Caches (layout, clef/key
  strips) are invalidated by the existing async layout pass.

## 3. Actions mutate the model

- `ScoreEditor` keeps a live `Score` reference.
- `enterNote`, `enterChord`, `removeChordNote`, `removeLeftElement` are
  reimplemented as model mutations wrapped in undoable edits:
  - insert note → model `Staff.insertNote(...)`
  - insert chord member → mutate model `Chord` (positions/accidentals)
  - remove chord member → mutate model `Chord`
  - remove left element → model `Staff.removeElement(index)`
- Each successful action calls `rebuild(anchor)`.

## 4. Undo/redo

- `UndoableEdit` classes call the model mutator in `redo()` and the inverse in
  `undo()`, then trigger `rebuild`. The `UndoManager` stack stays in
  `ScoreEditor`; the view no longer owns edit state changes.

## 5. Load/save wiring

- Open dialog filters:
  - `.mgz` first/default — **"Macchiato-gui files"**
  - `.nwctxt` second — "NoteWorthy Composer files (nwctxt only)" (import)
- Load `.mgz` → `MgzScoreReader` returns `(Score, MgzUiState)`.
- Load `.nwctxt` → existing `NwcModelBuilder`, mark `importedFromNwctxt` on the
  document.
- Save uses `MgzScoreWriter` over the live model `Score` (no converter).
- `importedFromNwctxt && no mgz path` → **Save As** first; never overwrite a
  `.nwctxt` source.
- View-only `uiState` is persisted/restored from the view layer, not the model.

## 6. UI state

- Preserve or add view accessors for the `MgzUiState` fields (viewer mode,
  caret, selection) so the writer takes them from the rebuilt view; on load,
  they are re-applied after the first model build.

# Files likely touched

- `nwc.model` — mutability methods, remove unneeded `final`
- `gui.editor.ScoreEditor` — live `Score`, `rebuild`, thin action wrappers
- `gui.editor.StaffEditor` + edit classes — shift mutations to model /
  delegate callbacks to model mutators
- `gui.editor.NoteEditorBuider` — reuse for rebuild path
- `gui.main.MainFrame` — `.mgz` filter/default, Save/Save-As branching
- `gui.main` tab/dirty wiring — title updates on save-as

# Verification

- Full suite stays green; adapt existing note/remove tests to assert both model
  and view state, or move assertions to the model.
- New tests:
  - insert/remove note, chord member, left element → model now contains the
    expected `VisibleElement`s; rebuild preserves cursor/selection/viewport;
  - `.nwctxt` open → Save performs Save As, source untouched;
  - `.mgz` save → reader returns the edited model.

# Risks / notes

- Full-tree rebuild per keystroke is the obvious perf cost for large scores.
  Accept it first (KISS), then profile; an incremental rebuild can be added
  later without changing the single-source decision.
- Moving cursor/selection across rebuilds is the fiddliest part — the existing
  `ViewportAnchor` code is the starting point.
- This is a structural refactor; do it in one branch before further editing
  features land.

Awaiting confirmation before implementing.