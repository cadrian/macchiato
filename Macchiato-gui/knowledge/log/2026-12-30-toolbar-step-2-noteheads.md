---
type: Log
title: "2026-12-30 — Notes toolbar Step 2: notehead shapes and Q palette"
description: "Added notehead shape model/parser/mgz/render/edit support and Q popup palette."
---

**Status: DONE — 2026-12-30**

- Added `NoteheadShape` (`NORMAL`, `X`, `DIAMOND`, `BLANK`) with parser (`Opts:Notehead`), `.mgz` round-trip, `NoteDialog` shape combo, and `SoundingElement`/`Chord` state.
- `NoteHeadItem` maps shapes to SMuFL glyphs (`noteheadX*`, `noteheadDiamond*`); blank suppresses the notehead glyph while keeping its layout footprint/width.
- Added `EditNotehead` targeted selection edit, entry default via `ToolBarActions`, `Q` `NoteheadPaletteAction`, `ScoreEditor.showNoteheadPalette`, and Notes menu entry.
- Tests: `TestNoteheadShape`, `TestNoteEntryShortcuts`, `TestMgzScore` pass (9).

## Follow-up: toolbar notehead button

- Added `NoteheadButton` immediately left of the item-color button; it opens the notehead shape popup menu and syncs selection/entry state. `Q` remains the keyboard shortcut to the same palette.

## Follow-up: cursor popup, red glyphs, expanded palette

- Toolbar notehead button now delegates to `ScoreEditor.showNoteheadPalette`, so both Q and the button open the menu at the cursor position.
- Notehead button/menu icons render noteheads in red; blank uses a dotted contour.
- Expanded shapes to Normal, X, Diamond, Blank, Circle, Square, Triangle, Triangle Down, Slash, Cross, Heavy X, Moon with SMuFL mappings.

## Correction: button vs shortcut popup position

- Toolbar notehead button opens its red-icon shape menu directly under the button; `Q` continues to open the palette at the cursor position.
- `Q` now routes through the toolbar `NoteheadButton`, so it always opens the shape menu directly under the button, matching a button click.
- Notehead shape popup selects its first item on open so arrow keys navigate the menu.

## Follow-up: NWC shape list and keyboard selection

- Replaced notehead shape set with NWC selector list: Standard, Non-pitched, Diamond, Blank, X, do, re, mi, fa, fa (alt), so, la, ti, with SMuFL shape mappings.
- Added menu mnemonics and preselect the current notehead shape in the popup.

## Follow-up: full keyboard navigation in notehead menu

- While the notehead popup is open, global character shortcuts are suppressed and a dedicated dispatcher handles Up/Down/Enter/Space/Escape and shape mnemonics on the popup menu, preventing the underlying score from consuming keys.
- Notehead menu mnemonics are underlined, selecting a shape closes the menu, and notehead icons include a black stem.
- Notehead icon stems are drawn glued to the right edge of the red notehead, including blank notehead contour.
- Reworked notehead icons to use the actual SMuFL glyph outline and attach the stem precisely at the notehead right edge; button and menu now share `NoteheadIcon`.
- Rebuilt NoteheadIcon using the same 26x32 SMuFL glyph/clip/placement pattern as SlurTieIcon and StemDirectionIcon, with separate clipped colored notehead and black stem.
- Notehead icons now scale the actual SMuFL glyph outline to a fixed notehead width and attach a thin stem exactly at its scaled right edge.

## Follow-up: toolbar glyph geometry aligned with stem buttons

- Added `NoteGlyph` as the shared SMuFL note geometry for the notes-toolbar icons: 26x32 icon, `noteQuarterUp` (`U+E1D5`) at 18pt on the same 20x26/baseline-20 grid, notehead clip and `y+22` center, stem top `y+7.5`, 1.0f stroke.
- `StemDirectionIcon` now reads those shared constants with no visual change.
- Rewrote `NoteheadIcon` to use the same 18pt glyph size and placement instead of scaling a font-24 outline to 12px. Standard matches the stem-button notehead pixel bounds; other shapes use their natural 18pt SMuFL notehead glyph anchored on the same grid; the black stem uses the same 1.0f round stroke attached to the glyph's right edge; blank uses a dashed contour of the standard notehead footprint.
- Added `TestToolbarNoteIcons` (standard notehead bounds match stem-direction icon, every shape renders head+stem, blank is contour-only, disabled has no red ink).
- Verification: `mvn -q -pl Macchiato-gui -am test` -> 546 tests, 0 failures.

## Follow-up: thinner notehead-icon stem

- `NoteheadIcon` stem stroke reduced to `0.75f` via `NoteGlyph.NOTEHEAD_STEM_WIDTH`; stem-button arrow stroke remains `1.0f`.
- Verification: `mvn -q -pl Macchiato-gui -am test` -> 547 tests, 0 failures.

## Follow-up: NWC notehead menu structure and glyphs

- Added shared `NoteheadMenu` builder used by both the toolbar button and the `Q` palette: three sections separated by separators matching the NWC screenshot.
- Added `HARMONIC` shape and updated `NoteheadShape` order/labels/mnemonics: Standard (S), X (X), Harmonic (Open Diamond) (H), Blank Space (B); Non-pitched (N), Diamond (D); Shape 1 do (1) through Shape 7 ti (7), with `Shape 4 fa (alt)` using `l`.
- Updated menu icons: Harmonic open diamond; Non-pitched and Diamond use double noteheads (hollow diamond side glyph plus main X/filled diamond); Shape 1-7 use the Aikin 7-shape SMuFL glyphs; alt fa uses the mirrored glyph with left stem.
- Updated `NoteHeadItem` shape glyph mapping for the new shapes; updated popup keyboard navigation to skip separators.
- Extended `TestToolbarNoteIcons` with menu structure/labels/mnemonics and double-notehead icon tests.
- Verification: focused tests pass; `mvn -q -pl Macchiato-gui -am test` -> 548 tests, 0 failures (an earlier full run hit an unrelated background-layout race, clean on rerun).

## Follow-up: alt-fa stem down and always-visible mnemonics

- `NoteheadIcon` renders `FA_ALT` as a stem-down note: notehead raised to the mirrored center (`NoteGlyph.STEM_DOWN_NOTEHEAD_CENTER_Y`) and stem drawn down the left side to `STEM_BOTTOM_Y`.
- Set FlatLaf `Component.hideMnemonics=false` at GUI startup so menu accelerators are always underlined, not only while Alt is held.
- Added `altFaStemGoesDown` to `TestToolbarNoteIcons`.
- Verification: `mvn -q -pl Macchiato-gui -am test` -> 550 tests, 0 failures.
