---
type: Log
title: "2026-12-31 — NWC symbol font classes for plugin text"
description: "StaffSymbols and StaffCueSymbols now resolve the installed NWC2 symbol fonts instead of falling back to Linux Libertine O, fixing tofu boxes and wrong plugin glyph metrics."
---

**Status: SUPERSEDED — see `2026-12-31-nwc-symbol-smufl-translation.md`**

**Original status: DONE — 2026-12-31**

- Root cause: `ScoreFonts.getFont("StaffSymbols"/"StaffCueSymbols")` fell back
  to `FontStyle.STAFF_ITALIC` (Linux Libertine O), which lacks NWC private-use
  glyphs such as U+F075 (`Ped.`) and U+F076 (pedal release `*`) used by
  `Pianoteq_Pedals.nw`. They rendered as missing-glyph boxes.
- Added `NwcSymbolFonts`: locates NWC2 symbol fonts in native Windows font/install
  folders and Wine prefixes (`WINEPREFIX`, `~/.wine`, local prefixes), reads
  `fonts.ini`, and lazily loads `NWC2STDA.ttf` / `NWC2MusikDings*` / other NWC
  fonts. Fonts are not redistributed; no fonts are loaded unless installed.
- `ScoreFonts` maps `StaffSymbols` to the staff symbol font at 1.25× staff height
  and `StaffCueSymbols` to the same glyph set at 70% cue size; arbitrary
  requested NWC font families also resolve through `NwcSymbolFonts`.
- `nwc.hasTypeface` (object plugin bridge and default Lua host) now recognizes
  discovered NWC font families.
- Tests: `TestNwcSymbolFontRendering` verifies U+F075/U+F076/U+F069 coverage,
  cue sizing, and Pianoteq_Pedals render ink. Full suite: 702 tests pass.

Verification: `mvn -pl Macchiato-gui test` — 702 tests, 0 failures/errors.
