---
type: Plan
title: "Complete Notes toolbar selectors: item color and notehead glyph"
description: "Plan for adding the two remaining NWC-style Notes toolbar controls: item color selector and notehead shape selector."
---

# Status

**COMPLETED** (2026-12-30) — all three steps implemented, documented, and verified.

# Current state

- Notes toolbar already has accidental, duration, dot, articulation, grace, slur/tie, stem, and hairpin controls.
- Item color: `VisibleElement.color` is parsed/saved and editable through dialogs (`VisibilityPanel` / `ColorSwatchCombo`), and staff colors have their own selector, but there is no Notes toolbar item-color dropdown and no entry-default item color.
- Notehead glyph: `PositionedMusicalElement` renders only standard noteheads; notehead shape (X, diamond, blank, etc.) is not modeled, parsed, rendered, or editable. `NoteDialog` has a `noteheadColor` control but no shape control.
- The NWC notes toolbar places item color and notehead-glyph selectors after the accidental/duration groups.

# Steps

## Step 1 — Item color toolbar selector

- Add a color selector control to the Notes toolbar (reusing `ColorSwatchCombo` or a toolbar-sized palette) showing the current selection's uniform item color, or the next-entry default when no selection exists.
- Apply color changes:
  - with selection: update `VisibleElement.color` on selected elements via a targeted undoable edit (preserve selection and refresh layout/repaint);
  - without selection: update the next-entry item color default used by note/chord/rest insertion;
  - preserve per-notehead `noteheadColor` behavior separately unless the selected note has no explicit notehead color.
- Wire menu/action state if NWC exposes a command; keep the default `null`/Default color representing staff/default color.
- Tests: selection color change/undo/redo, mixed-color selection neutral state, entry default applied to inserted note, `.mgz` round-trip preservation.

**Commit message:** `Add item color selector to notes toolbar`

## Step 2 — Notehead glyph model and selector

- Add a notehead shape enum/model field to `Note`/`Chord` with parser support (`Opts`/position syntax as appropriate), `.mgz` round-trip, and `NoteDialog` editing.
- Implement the NWC Noteheads command: `Q` opens a popup palette of notehead-shape buttons (menu-like chooser at the insertion point/toolbar) rather than embedding a static selector in the toolbar; choosing a shape applies it to the selection or sets the next-entry default.
- SMuFL coverage check: Bravura provides standard black/half/whole noteheads, X families (`noteheadXBlack`/`noteheadXHalf`/`noteheadXWhole`/`noteheadXOrnate`), diamond families (`noteheadDiamondBlack`/`White`/`Half`/`Whole`), triangle/Square/round/slash variants. A true blank notehead has no dedicated SMuFL glyph: render blank by suppressing the notehead glyph while keeping the note’s stem/accidental/layout footprint. Map confirmed NWC glyph choices to these SMuFL names and use a safe fallback for any shape without a direct equivalent.
- Render each shape through `NoteHeadItem` while preserving existing stem, accidental, width, and layout behavior; use targeted edit infrastructure for selection changes and undo/redo.
- Handle chords/partial noteheads consistently with the existing note/chord model and preserve unknown values safely on import.
- Tests: parser/mgz round-trip for every shape, Q palette open/selection behavior, rendering glyph selection including blank suppression, selection edit/undo/redo, entry default, and chord behavior.

**Commit message:** `Add notehead glyph selector and shapes`

## Step 3 — Docs and gap closeout

- Update `nwc/note-toolbar.md`, architecture rendering/action docs, and `context/gap-analysis.md` Notehead shapes and Notes toolbar rows.
- Run focused tests and full `mvn -q -pl Macchiato-gui test`, add dated log, and re-export docs with `bin/export_doc.sh`.

**Commit message:** `Document note toolbar selectors and notehead shapes`
