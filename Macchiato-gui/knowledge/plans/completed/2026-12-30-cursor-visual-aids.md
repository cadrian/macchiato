---
type: Plan
title: "Cursor visual aids: crosshair and position indicator with ledger lines"
description: "Plan for adding mouse crosshair guides and an active-staff position indicator with ledger lines for pitches outside the staff."
---

# Status

**COMPLETED** (2026-12-30) — implementation, tests, architecture/gap docs, and log completed.

# Goal

Close the two Display gaps:

- **Cross hair / insertion point** — show visual guides for precise mouse insertion/selection, including Ctrl+right-click crosshair behavior described in NWC docs.
- **Position indicator with leger lines** — show the active pitch/staff position indicator with ledger lines when the cursor or hover point lies outside the five-line staff.

# Current state (verified in code)

- `Cursor` already supports keyboard/click positioning, blink/highlight rendering, octave movement, and active-staff tracking.
- Mouse presses position the edit cursor; mouse drag selects a single-staff range.
- There is no mouse hover/crosshair visual state in `ScoreEditor`.
- No position indicator or ledger-line indicator is rendered for the active insertion point beyond the normal notehead/ledger drawing of existing elements.
- `knowledge/nwc/features.md` and `keyboard-shortcuts.md` list NWC crosshairs, Ctrl+right-click crosshair behavior, and the position indicator with ledger lines.

# Design and steps

## Step 1 — View > Show Crosshair toggle and mouse guide

- Add a View menu toggle **Show Crosshair** with accelerator `C` (new `ActionId`/action entry, menu item, checked state, and toolbar/editor synchronization like other view toggles).
- Use the current **edit cursor position** (active staff, cursor X/position, cursor pitch/staff `pos`) as the crosshair origin; the mouse pointer is not tracked for the crosshair. Persist the toggle through `ApplicationOptions` so its checked state is saved across sessions and restored on startup.
- When Show Crosshair is enabled, draw a non-destructive crosshair overlay in `ScoreEditor.paintComponent` (after staff content, before/with cursor): vertical guide at the cursor insertion X and horizontal guide at the cursor pitch Y, using theme-aware subtle color; never alter the edit cursor or selection.
- When the toggle is off, no crosshair is drawn; cursor click/drag behavior is unchanged. Hidden in viewer mode / when no active staff, and while dialogs are active; repaint uses cursor dirty bounds rather than full-score repaint on cursor changes.
- Tests: toggle registration/checked state, cursor X/pitch mapping, viewer-mode/off suppression, and paint/dirty-bound updates (no timing dependence).

**Commit message:** `Add mouse crosshair insertion guides`

## Step 2 — Position indicator with ledger lines in the active staff margin

- Render the active position indicator in the **left margin of the active staff** (the NWC active staff frame/margin area), showing the current cursor/hover pitch:
  - draw the position mark/notehead indicator and, when outside the staff, the ledger lines using the existing SMuFL ledger geometry for the active staff;
  - show enough vertical context for the current pitch position; keep it clear of staff labels and existing margin indicators.
- Keep the indicator tied to the active/focused staff and update it on cursor movement, pitch changes, staff focus changes, zoom changes, and mouse hover; suppress it in viewer mode and when no valid staff/pitch is active.
- Indicator stays paint-only in the margin so it does not affect staff/note layout spacing.
- Tests: inside-staff position, ledger-line positions above/below (including multiple ledger lines and 1–6 line staves), focus/staff change, zoom scaling, viewer-mode suppression.

**Commit message:** `Add active-staff position indicator with ledger lines`

## Step 3 — Documentation and gap-analysis closeout

- Update `architecture/rendering-pipeline.md` for crosshair/position-indicator overlay pass and repaint behavior.
- Update `context/gap-analysis.md` Display rows:
  - Cross hair / insertion point → ✅ (or accurate partial depending final Ctrl+right-click scope);
  - Position indicator with leger lines → ✅.
- Add dated log entry, run `mvn -q -pl Macchiato-gui test`, and re-export docs with `bin/export_doc.sh`.

**Commit message:** `Document and verify cursor visual aids`


# Outcome

- Step 1: added persisted View > Show Crosshair (`C`) action and cursor-position crosshair; layout-independent shortcut dispatch preserved.
- Step 2: added active-staff left-margin position indicator with ledger lines, anchored to visible margin, translucent with a dedicated Cursor Guide theme color.
- Step 3: updated rendering architecture, gap analysis (Display 10 full / 1 partial / 2 missing), logs, and docs export.
