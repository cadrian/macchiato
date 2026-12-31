---
type: Log
title: "2026-12-31 — Translate NWC StaffSymbols glyphs to SMuFL"
description: "StaffSymbols/StaffCueSymbols now use bundled Bravura with an NWC2STDA-to-SMuFL mapping applied only to NWC-compatible object plugins, removing the NWC font dependency."
---

**Status: DONE — 2026-12-31**

- Replaced the NWC2STDA font loader with a pure glyph mapping:
  `NwcSymbolMap` translates NWC StaffSymbols/StaffCueSymbols characters (both
  ASCII codes mapped to U+F0xx and direct U+F075-style private-use characters)
  into bundled Bravura SMuFL codepoints.
- `ScoreFonts.getFont("StaffSymbols"/"StaffCueSymbols")` now derives the
  bundled Bravura music font (cue class at 70% scale); `NwcSymbolFonts` was
  removed. Macchiato no longer needs NWC installed to render NWC-compatible
  scripts.
- `PluginEventBridge` translates `text`/`calcTextSize` only while a
  StaffSymbols/StaffCueSymbols font class (or explicit `NWC2STDA`) is active and
  only when the object plugin is marked `NWC 2.75a compatible`; disabling that
  flag disables translation.
- Preserved the existing SMuFL output for drum noteheads, dynamics, trill
  ornaments/accidentals, noteheads, rests, flags, clefs, accidentals, pedals,
  clefs, and symbols used by the installed plugin corpus.
- Tests: `TestNwcSymbolTranslation` covers mapping, bundled Bravura resolution,
  and compatible-vs-incompatible plugin rendering without any NWC font files.
  Full suite: 704 tests pass.

Verification: `mvn -pl Macchiato-gui test` — 704 tests, 0 failures/errors.
