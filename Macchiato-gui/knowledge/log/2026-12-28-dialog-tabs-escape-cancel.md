---
type: Log
title: "2026-12-28 — Element dialog tabs and Escape-to-cancel"
description: "Added reusable Placement/Visibility tabs, moved Sustain Pedal and Special Ending dialogs onto them, and bound Escape to Cancel in element dialogs and Options."
---


**Status: DONE — 2026-12-28**

# Problem

Element dialogs had no Escape-to-cancel shortcut, and each dialog laid out its own buttons and fields. Sustain Pedal and Special Ending also exposed only part of their `VisibleElement` properties: visibility, color, position, and wide were preserved on edit but not editable.

# Behavior implemented

- Escape triggers the same Cancel path in `SustainPedalDialog`, `SpecialEndingDialog`, and `OptionsDialog`.
- `SustainPedalDialog` now has three tabs:
  - `Sustain Pedal`: Down / Released style.
  - `Placement`: Staff Position, Preserve Width.
  - `Visibility`: Show on printed page, Item color.
- `SpecialEndingDialog` now has two tabs:
  - `Special Ending`: endings selection, closed ending, NWC compatibility, bracket height, vertical offset, text override.
  - `Visibility`: Show on printed page, Item color.
- New pedals default to cursor staff position, Preserve Width on, visibility Default, color Default.
- Editing a pedal or ending now uses the dialog's visibility/color/placement values instead of copying the old values back.
- `SustainPedal` insert/edit paths accept a full model object so score-core tests exercise all dialog-backed fields.

# NWC reference

Official NoteWorthy Composer 2.75a help (`noteworthycomposer.com/hh/nwc2/`) was used for the tab layout:

- `TAB_NTNPROPALIGNMENT.htm`: Staff Position, Preserve Width, Justification, Alignment/Placement. Staff Position is in staff units (half a line gap), 0 = staff center, negative down, positive up. Justification values (user-confirmed): Left, Center, Right. Alignment/Placement values: best fit, best fit forward, as a staff signature, at next note/bar.
- `TAB_NTNPROPVISIBILITY.htm`: Show on printed page values Default, Always, On Top Staff, Single Staff Prints, Multi Staff Prints, Never; Item color from the predefined highlight colors.
- `TAB_SUSTAINPEDALPROP.htm`: Style (down/released).
- `TAB_SPCLENDINGPROP.htm`: special endings, closed ending, bracket geometry; no Expression Placement tab for endings.
- `TAB_NTNPROPMMREST.htm` / other element tabs: future elements will compose the same Placement and Visibility panels where applicable.

Justification and Alignment/Placement are not in the current model and no Text dialog exists yet, so `PlacementPanel` currently exposes only Staff Position and Preserve Width. Visibility UI labels `Top Staff Only` as `On Top Staff` to match NWC without changing parser/serialization values.

# Implementation

- New `gui/dialog/DialogSupport.java`: Escape key binding helper.
- New `gui/dialog/ElementDialog.java`: modal tabbed dialog shell, OK/Cancel footer, Escape-to-cancel hook.
- New `gui/dialog/PlacementPanel.java`: reusable Placement tab with configurable fields.
- New `gui/dialog/VisibilityPanel.java`: reusable Visibility tab.
- `SustainPedalDialog`, `SpecialEndingDialog`: migrated to `ElementDialog` and the reusable tabs.
- `OptionsDialog`: Escape bound to its existing cancel/reload path.
- `ScoreEditor`: sustain pedal insert/edit now accepts full model properties.
- `TestDialogPanels`: panel load/apply and Escape binding tests.
- `TestSustainPedalInsert`: full insert/edit property coverage.

# Tests

`mvn -pl Macchiato-gui test`: 261 tests, 0 failures, 0 errors.

# Follow-up: Item color swatches

- `VisibilityPanel` item color combo now uses a custom renderer with a colored square to the left of each name, including the closed combo display.
- Swatches use the current theme highlight colors (`ThemeColor.highlight`); `Default` uses the current label foreground with a black fallback.
- `mvn -pl Macchiato-gui test`: 261 tests, 0 failures, 0 errors.
