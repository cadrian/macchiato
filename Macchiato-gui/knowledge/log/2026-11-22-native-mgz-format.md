---
type: Log
title: "Native .mgz format: codec + reader/writer implementation"
description: "Status: DONE — 2026-11-22 (format layer only; save/load wiring still TODO)"
---


**Status: DONE — 2026-11-22** (format layer only; save/load wiring still TODO)

# Scope

Implemented the `.mgz` native layer exactly as planned in
`knowledge/plans/active/native-mgz-format.md`:

- ZIP with one entry `score.json`, UTF-8, deflate.
- Envelope: `format = macchiato-score`, `formatVersion = 1`, `uiState`,
  `score`.
- Full domain model mapping (score properties, staves, 11 element types).
- Editor state in `uiState`: `viewerMode`, `caret`, `selection`.

# Files added

`net.cadrian.macchiatogui.nwc.mgz`:
- `MgzElementCodec` — polymorphic element JSON `<-> VisibleElement`; write path via `VisitableElementVisitor`
- `MgzScoreCodec` — score containers `<-> DTO records` + enum special cases
- `MgzScoreReader` — zip read, version/envelope gates, size cap
- `MgzScoreWriter` — atomic zip write
- `MgzFormatException`

`net.cadrian.macchiatogui.nwc.mgz.dto`:
- 17 Java record DTOs mirroring the JSON schema.

# Model accessors added

The domain model kept some collections private; serialization needed read access:

- `Fonts.getFonts()` — unmodifiable map view (writer must enumerate fonts)
- `Lyrics.getLyricsCount()`
- `SoundingElement.getTiesCount()/getAccidentalsCount()/getCourtesyAccidentalsCount()`
- `Chord.getTies2Count()/getAccidentals2Count()/getCourtesyAccidentals2Count()`

No JSON annotations were added to the domain model.

# Special mappings

- `EndingBar.MASTER_REPEAST_CLOSE` (domain typo) `->` `"MASTER_REPEAT_CLOSE"` in JSON and back.
- `DynamicStyle` uses its lowercase `name()` (`fff`..`ppp`).
- `SustainPedal.Status` uses `Down`/`Released`.
- Key signatures serialize the seven `B,E,A,D,G,C,F` values in fixed order.

# Safety

- Single fixed entry `score.json`; no user-controlled entry names (no zip-slip).
- Decompressed read capped at 100 MiB.
- Unknown element `type` and `formatVersion > 1` fail loudly.

# Verification

- New `TestMgzScore` (4 tests): full round-trip, missing entry, newer
  `formatVersion`, unknown element type.
- `mvn -pl Macchiato-gui test` → `Tests run: 230, Failures: 0, Errors: 0`.

# Known follow-up (flagged, not in this plan)

Edits currently mutate `ScoreEditor`/`StaffEditor`, not the `nwc.model.Score`.
The save stage will need a `StaffEditor -> Score` export bridge in addition to
the `MgzScoreWriter` wiring; `.mgz` load then feeds the existing
`NoteEditorBuider`.