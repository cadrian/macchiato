---
type: Log
title: "2026-12-31 — Standard plugin tear-drop anchor"
description: "Standard custom objects now draw an NWC-style outlined tear-drop anchor at the plugin anchor position in edit mode, with an anchor slot for zero-width plugins."
---

**Status: DONE — 2026-12-31**

- NWC shows a small outlined tear-drop anchor at the vertical `Pos` of every
  custom object for selection/manipulation (not in viewer/print). Macchiato
  previously only drew the generic expression/object anchor for fallback
  placeholders, not for rendered plugin output.
- Added `AbstractMusicalElement.drawTearDropAnchor` (vector drop hanging below
  the anchor baseline, using hidden/anchor color and scaled by anchor size) and
  call it from `UserObjectElement` for `Class=Standard` objects in edit mode,
  both when the plugin renders and in placeholder fallback.
- Standard plugins with zero reserved width now reserve the anchor slot in edit
  mode (`getPreferredWidth`), so the tear drop is selectable by mouse/keyboard;
  viewer/print mode still reserves zero width and hides the anchor.
- Added `TestNwcSymbolTranslation.standardPluginShowsTearDropAnchorOnlyInEditMode`
  covering edit-mode anchor pixels, viewer absence, and edit/viewer anchor width.
  Full suite: 707 tests pass.

Verification: `mvn -pl Macchiato-gui test` — 707 tests, 0 failures/errors.

## Follow-up: width-preserved dashed line

- For Standard plugins that preserve width (`reservedPx > 0`), edit mode now also
  draws the horizontal dashed anchor line from the left edge of the reserved
  width to the tear-drop anchor at the right edge, matching NWC's editor guide.
- Both the tear-drop anchor and the dashed width line are strictly editor-only:
  hidden in viewer and print modes.
- Extended `TestNwcSymbolTranslation` with a width-preserved plugin test checking
  edit-mode dashed-line pixels, tear-drop pixels, and absence in viewer mode.
  Full suite: 708 tests pass.

## Follow-up: Preserve Width vs plugin Width

- `PluginInstance.buildTable` now honors the built-in `Wide:Y` ("Preserve
  Width" on the Placement tab) for plugins exposing the conventional boolean
  `Width` / "Preserve Width" property (notably `Pianoteq_Pedals.nw`), setting
  `t.Width = true` so the plugin `width` callback returns its computed text
  width. Previously only the plugin's Object-tab `Width` property worked; the
  generic Preserve Width left the plugin zero-sized and suppressed the dashed
  line.
- `UserObjectDialog` now keeps the boolean `Width` preserve-width field and the
  Placement Preserve Width checkbox in sync when loading/applying.
- Added `builtInPreserveWidthEnablesPluginWidthForWidthProperty` test; full
  suite: 709 tests pass.

## Follow-up: single Preserve Width checkbox

- Removed the duplicate boolean `Width` / "Preserve Width" field from the
  Custom Object dialog's Object tab. Only the Placement tab's single
  "Preserve Width" checkbox remains.
- On load it reflects `Wide:Y` or the plugin's legacy boolean `Width` property;
  on OK it writes both built-in `Wide` and the plugin's preserve-width boolean
  field (`Width`) consistently. Numeric `Width` fields (e.g. `Brace.ms`) remain
  on the Object tab unchanged.

## Follow-up: centralized Preserve Width propagation

- Added `PluginSpecField.isPreserveWidth()` (boolean field named `Width` /
  `PreserveWidth` or labelled "Preserve Width"), used by both
  `UserObjectDialog` and `PluginInstance`.
- `PluginInstance.buildTable` now propagates Preserve Width bidirectionally:
  built-in `Wide` sets every matching plugin preserve-width field and `t.Wide`,
  and any true plugin preserve-width field sets `t.Wide` and all matching fields.
  Previously only a bool field with exact id `Width` was fed from `Wide`.
- Expanded the test plugin to use both `Width` and a differently named
  preserve-width field and to require `t.Wide`; full suite remains 711 passing.

## Follow-up: Preserve Width checkbox reflects actual reserved width

- When opening a custom object's Properties dialog, `ScoreEditor` passes the
  actual view element reserved-width state (`UserObjectElement.getReservedWidthUnits() > 0`)
  to `UserObjectDialog`. The Placement tab Preserve Width checkbox is now
  checked for objects displayed with the preserve-width convention (dashed line),
  even if the model has no explicit `Wide:Y` / plugin `Width` property yet
  (e.g. StaffSig plugins such as `PedalLine.fso` in `sol-score`).
- Applying the dialog then persists `Wide:Y` and syncs matching plugin
  preserve-width fields.
