---
type: Log
title: "2026-12-28 — Page Setup, bundled fonts and Text expressions"
description: "Implemented the File > Page Setup dialog with bundled default fonts, font resolution for existing text-bearing elements, and Text expression rendering/editing/persistence."
---


**Status: DONE — 2026-12-28**

- Page Setup: new `FILE_PAGE_SETUP` action, `File > Page Setup…`, modal dialog with Contents, Fonts, Options, Margins tabs (no Preview; printing out of scope). Working-copy editing, OK/Cancel/Escape, undoable `EditPageSetup`.
- Model/persistence: `PageSetup.allowLayering`, `notationTypeface`, `marginUnits`, deep copy; `FontStyle` 12 canonical styles; stable default-populated `Fonts`; nwctxt parses `AllowLayering`/`NotationTypeface`; `.mgz` persists new fields and `Text`.
- Bundled fonts under `src/main/resources/fonts/text/`: Linux Libertine O (4 faces) and EB Garamond (3 faces), OFL files included. `ScoreFonts` resolves bundled faces first, then system families, then Linux Libertine O/serif fallback.
- Typography: `ScoreEditor` derives base zoom from `PageSetup.staffSize`; existing Dynamic/DynamicVariance/Tempo/Ending/staff-label/bar-number text uses configured Page Setup styles; bar numbers honor enabled/starting measure/style; hidden staff properties and allow-layering gate are wired.
- Text: new `Text` model + `TextJustify`/`TextPlacement`, parser `|Text|`, `.mgz` `"text"` codec, `TextElement` rendering (font/scale/justify/placement/visibility/color, preserve-width vs anchor), `TextDialog` with Char Map, `InsertTextAction` (`X`), Properties edit.
- Tests: 348 total; added parser/mgz/font/editor tests for Text and Page Setup. `mvn -pl Macchiato-gui -am test`.
- Knowledge rule recorded: `AIDD/` is external; never edit files under it.

# Follow-up: Page Setup menu mnemonic

Changed `PageSetupAction` mnemonic from `P` to `G` so `Alt+F, G` opens
`File > Page Setup…`, matching NWC. Added `TestActionRegistry` coverage.

Verification: `mvn -pl Macchiato-gui -am test` → `Tests run: 349, Failures: 0, Errors: 0`.

# Follow-up: Fonts tab layout, SMuFL filter and inline Staff Metrics panel

- Replaced the single-column font list with a four-column table: Name, Size,
  Typeface, Style.
- `Notation Typeface` selector is filtered to SMuFL fonts via
  `ScoreFonts.availableSmufflFamilies()` (bundled Bravura + installed SMuFL
  system fonts), replacing the old full system list.
- Replaced NWC-style Staff Metrics secondary dialog/Change button with a
  dedicated inline `Staff Metrics` panel containing Staff Size,
  `Proportionately Scale Other Staff Font Sizes`, and SMuFL-only Notation
  Typeface. Added `PageSetup.proportionallyScaleStaffFonts` persistence and
  staff/user font size scaling when Staff Size changes.
- Tests: `TestScoreFonts` SMuFL filter, parser/Mgz proportional flag.
  `mvn -pl Macchiato-gui -am test` → `Tests run: 350, Failures: 0, Errors: 0`.

# Follow-up: notation typeface applied to rendering

`MusicFont` now holds selectable SMuFL base fonts (bundled Bravura and Bravura
Text, plus installed SMuFL system families) and clears its font cache on switch.
`ScoreEditor.applyPageSetupChange` applies the score's `NotationTypeface` before
rebuilding, and active-tab changes call `ScoreEditor.syncNotationTypeface()`.
Added `TestMusicFont` verifying the actual rendered font switches and non-SMuFL
families fall back to Bravura.

Verification: `mvn -pl Macchiato-gui -am test` → `Tests run: 351, Failures: 0, Errors: 0`.

# Follow-up: restrict notation typeface choices to Bravura

Removed heuristic system-font SMuFL scanning from `ScoreFonts.availableSmufflFamilies()`.
The selector now offers only bundled Bravura, the only notation font with
matching metrics supported by the renderer.

Verification: `mvn -pl Macchiato-gui -am test` → `Tests run: 351, Failures: 0, Errors: 0`.

# Follow-up: silent MIDI driver during tests

Added `SilentMidiDriver` and `MidiDriverFactory` test-property switch
(`macchiato.test=true` set by Maven Surefire). `ApplicationContext` in tests now
exposes no MIDI ports, so note-entry preview and playback never open real
devices or make sound. Added `TestMidiDriverFactory`.

Verification: `mvn -pl Macchiato-gui -am test` → `Tests run: 352, Failures: 0, Errors: 0`.
