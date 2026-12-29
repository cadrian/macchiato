---
type: Log
title: "2026-12-29 — NWC-style insert shortcut popups for Clef, Key Signature, and Time Signature"
description: "Added reusable keyboard/mouse navigable choice popup; C, K, and G now open preview grids instead of full insertion dialogs, with the time signature custom cell keeping the full dialog."
---

**Status: DONE — 2026-12-29**

- Added `InsertChoicePopup`: mouse-pointer-positioned popup grid with arrow-key navigation, Enter/click selection, Escape cancellation, and custom preview painters.
- Added `InsertChoices`:
  - Clef grid: Treble/Bass/Percussion/Alto/Tenor plus Treble/Bass 8va and 8vb, rendered as glyph + NWC label.
  - Key Signature grid: 24 major/minor keys with compact staff/accidental previews.
  - Time Signature grid: NWC presets (`4/4`, `C`, `6/8`, `2/2`, cut common, `9/8`, `3/4`, `3/2`, `12/8`, `2/4`, `3/8`, `4/4`) plus a custom `…` cell that opens the full `TimeSignatureDialog`.
- `ScoreEditor.insertClef/insertKeySignature/insertTimeSignature` now show the relevant popup and insert the chosen model element through the existing generic insert path, keeping cursor advance behavior. Existing full dialogs remain for Properties editing.
- Tests: added `TestInsertChoices` covering choice data and popup navigation/selection.

Verification: `mvn -q -pl Macchiato-gui test` → `Tests run: 397, Failures: 0, Errors: 0`.

## Follow-up fixes

- Popup placement now anchors relative to the editor root pane and uses the converted mouse Y as well as X, so the popup opens at the mouse pointer instead of sticking to the top.
- Key-signature previews now use the same Treble accidental stacking/positions as score rendering.
- Time-signature preview digits were enlarged (50% of cell height) and numerator/denominator baselines tightened.
- Popup hover highlight optimized to repaint only old/new cells with clip-aware painting; cell sizes increased to avoid cropped labels/buttons.
- Key-signature previews now size the supporting staff to the accidental cluster, show a natural accidental for C in the invisible-notation color, and use corrected Treble stacking heights.
- Time-signature preview figures enlarged further with tighter numerator/denominator spacing.
- Popup keyboard bindings now registered for both focused and focused-window scopes (Escape closes reliably); cell sizes enlarged and key-signature preview staff/glyphs enlarged for legibility.
- Time signature custom button is now a single bottom-right `4/4…` choice; duplicate 4/4 preset removed.
- Clef and time-signature previews now use visual glyph bounds for centering/scaling so nothing is cropped; key-signature labels restored to small text while accidental glyph/staff size was increased.
- Clef glyphs now share a single font size matched to the Treble clef; key-signature labels use a medium text size; custom time-signature cell renders stacked 4/4 glyphs plus ellipsis instead of plain text.
- Custom time-signature cell now reserves ellipsis space before scaling the 4/4 glyph pair (no crop); key-signature labels are left-aligned at a fixed column and key cells widened.
- Key-signature label column moved closer to the widest accidental cluster and key cells narrowed, improving legibility of small signatures.
