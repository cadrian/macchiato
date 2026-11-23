---
type: Plan
title: "Native Macchiato-gui format (.mgz) — design plan"
description: "Status: DONE — 2026-11-22. "
---


**Status: DONE — 2026-11-22**. Implemented; see
`knowledge/log/2026-11-22-native-mgz-format.md`.

# Decisions (confirmed)

1. Extension: **`.mgz`** (dev only; external collisions irrelevant for now).
2. Persist editor state: **caret, F11 (Viewer Mode) toggle, selection**.
3. One full JSON structure only — a single `score.json` entry, no separate
   manifest.
4. `formatVersion` stays **1** until further notice.

# Extension note

`.mgz` is also used by FreeSurfer (MRI data) and Age of Empires II: HD
(recorded games). Accepted for the dev phase; no action required.

# File shape

`.mgz` = ZIP with exactly one entry, `score.json`, UTF-8, deflate. The JSON is
one object (envelope) whose `score` carries the domain model:

```
song.mgz
└── score.json
```

# Full JSON structure

```json
{
  "format": "macchiato-score",
  "formatVersion": 1,

  "uiState": {
    "viewerMode": false,
    "caret": {
      "staff": 0,
      "position": 0.0,
      "pitch": 0,
      "barAnchor": null
    },
    "selection": [
      { "staff": 0, "anchor": 1, "end": 4 }
    ]
  },

  "score": {
    "properties": {
      "editor": { "activeStaff": 0, "caretIndex": 0, "caretPos": 0 },
      "songInfo": {
        "title": null,
        "author": null,
        "lyricist": null,
        "copyright1": null,
        "copyright2": null
      },
      "pageSetup": {
        "staffSize": 0.0,
        "zoom": 100,
        "titlePage": false,
        "justifyVertically": false,
        "printSystemSeparatorMark": false,
        "extendLastSystem": false,
        "durationPadding": false,
        "pageNumbers": 0,
        "staffLabels": "NONE",
        "barNumbers": "NONE",
        "startingBar": 1,
        "margins": {
          "left": 0.0,
          "top": 0.0,
          "right": 0.0,
          "bottom": 0.0,
          "mirror": false
        },
        "fonts": {
          "Staff": {
            "name": "Staff",
            "typeface": "Arial",
            "size": 8.0,
            "bold": false,
            "italic": false,
            "charSet": 0
          }
        }
      }
    },

    "staves": [
      {
        "name": "Soprano",
        "label": "S",
        "labelAbbr": "S",
        "group": null,

        "instrument": {
          "name": "Piano",
          "patch": 0,
          "bankMSB": 0,
          "bankLSB": 0,
          "transposition": 0,
          "dynVel": { "ppp": 10, "fff": 127 }
        },

        "lyrics": {
          "placement": "BOTTOM",
          "alignment": "STANDARD",
          "offset": 0,
          "lyrics": ["la", "la"]
        },

        "properties": {
          "endingBar": "SECTION_CLOSE",
          "visible": true,
          "boundaryTop": 0,
          "boundaryBottom": 0,
          "lines": 5,
          "withNextStaff": {
            "bracket": false,
            "brace": false,
            "connectBars": false,
            "layer": false
          },
          "color": "Black",
          "muted": false,
          "volume": 127,
          "stereoPan": 64,
          "device": 0,
          "channel": 0
        },

        "elements": [
          { "type": "clef",
            "visibility": "DEFAULT", "wide": false, "color": null, "positions": [],
            "clefType": "TREBLE",
            "octaveShift": "NONE" },

          { "type": "keySignature",
            "visibility": "DEFAULT", "wide": false, "color": null, "positions": [],
            "tonic": "C",
            "accidentals": { "B": "NATURAL", "E": "NATURAL", "A": "NATURAL",
                             "D": "NATURAL", "G": "NATURAL", "C": "NATURAL", "F": "NATURAL" } },

          { "type": "timeSignature",
            "visibility": "DEFAULT", "wide": false, "color": null, "positions": [],
            "sig": "STANDARD",
            "beats": 4,
            "beatValue": "QUARTER" },

          { "type": "note",
            "visibility": "DEFAULT", "wide": false, "color": null, "positions": [0],
            "duration": { "duration": "QUARTER", "dotted": 0, "tupletDivisor": 1, "tupletPosition": null },
            "articulations": [],
            "ties": [false],
            "courtesyAccidentals": [false],
            "accidentals": ["NATURAL"],
            "stemDirection": "AUTO",
            "beamPosition": null,
            "stemLength": null,
            "slurDirection": "AUTO",
            "tieDirection": "AUTO",
            "slur": false,
            "tie": false,
            "extraNoteSpace": 0.0,
            "muted": false },

          { "type": "chord",
            "visibility": "DEFAULT", "wide": false, "color": null, "positions": [0, 2, 4],
            "duration": { "duration": "HALF", "dotted": 0, "tupletDivisor": 1, "tupletPosition": null },
            "articulations": [],
            "ties": [false, false, false],
            "courtesyAccidentals": [false, false, false],
            "accidentals": ["NATURAL", "SHARP", "NATURAL"],
            "stemDirection": "AUTO",
            "beamPosition": null,
            "stemLength": null,
            "slurDirection": "AUTO",
            "tieDirection": "AUTO",
            "slur": false,
            "tie": false,
            "extraNoteSpace": 0.0,
            "muted": false,
            "duration2": { "duration": "HALF", "dotted": 0, "tupletDivisor": 1, "tupletPosition": null },
            "positions2": [0, 2, 4],
            "ties2": [false, false, false],
            "courtesyAccidentals2": [false, false, false],
            "accidentals2": ["NATURAL", "SHARP", "NATURAL"] },

          { "type": "rest",
            "visibility": "DEFAULT", "wide": false, "color": null, "positions": [],
            "duration": { "duration": "QUARTER", "dotted": 0, "tupletDivisor": 1, "tupletPosition": null } },

          { "type": "bar",
            "visibility": "DEFAULT", "wide": false, "color": null, "positions": [],
            "style": "SINGLE",
            "sysBreak": false,
            "excludeFromBarCount": false },

          { "type": "multiRestBar",
            "visibility": "DEFAULT", "wide": false, "color": null, "positions": [],
            "style": "SINGLE",
            "sysBreak": false,
            "excludeFromBarCount": false,
            "barCount": 4,
            "printOnce": false,
            "showBars": true,
            "showRests": true },

          { "type": "dynamic",
            "visibility": "DEFAULT", "wide": false, "color": null, "positions": [],
            "style": "mf",
            "velocity": null },

          { "type": "tempo",
            "visibility": "DEFAULT", "wide": false, "color": null, "positions": [],
            "tempo": 120,
            "base": { "duration": "QUARTER", "dotted": 0, "tupletDivisor": 1, "tupletPosition": null },
            "text": null },

          { "type": "sustainPedal",
            "visibility": "DEFAULT", "wide": false, "color": null, "positions": [],
            "status": "Down" }
        ],

        "closingBar": {
          "visibility": "DEFAULT", "wide": false, "color": null, "positions": [],
          "style": "SECTION_CLOSE",
          "sysBreak": false,
          "excludeFromBarCount": false
        }
      }
    ]
  }
}
```

# Notes on the JSON

- Enums are serialized by semantic name. The legacy domain typo
  `EndingBar.MASTER_REPEAST_CLOSE` maps to the clean enum name
  `MASTER_REPEAT_CLOSE` in `.mgz`.
- `Dynamic.style` uses the lowercase dynamic-level names (`fff`, `ff`, `f`,
  `mf`, `mp`, `p`, `pp`, `ppp`); `velocity` is `int|null` (`null` = default).
- `SustainPedal.status` uses `Down` / `Released`.
- `fonts` is a map keyed by existing font name (`"Staff"`, etc.).
- `dynVel` is a map keyed by lowercase dynamic-level name.
- `KeySignature.accidentals` is an object with the seven fixed keys
  `B, E, A, D, G, C, F` in that order; every key above is written even if
  `NATURAL`.
- Nulls are omitted on write where the domain model allows `null` (scalar and
  list entries); the example shows explicit `null` for clarity. Read is
  tolerant: missing fields fall back to Java defaults.

# Element `type` map

| `type` | Model class | Extra fields vs `VisibleElement` |
|---|---|---|
| `clef` | `Clef` | `clefType`, `octaveShift` |
| `keySignature` | `KeySignature` | `tonic`, `accidentals` |
| `timeSignature` | `TimeSignature` | `sig`, `beats`, `beatValue` |
| `note` | `Note` | `Soundings…` (all `SoundingElement` fields) |
| `chord` | `Chord` | note fields + `duration2`, `positions2`, `ties2`, `courtesyAccidentals2`, `accidentals2` |
| `rest` | `Rest` | `duration` |
| `bar` | `Bar` | `style`, `sysBreak`, `excludeFromBarCount` |
| `multiRestBar` | `MultiRestBar` | bar fields + `barCount`, `printOnce`, `showBars`, `showRests` |
| `dynamic` | `Dynamic` | `style`, `velocity` |
| `tempo` | `Tempo` | `tempo`, `base`, `text` |
| `sustainPedal` | `SustainPedal` | `status` |

Common `VisibleElement` fields on every element: `visibility`, `wide`, `color`,
`positions`. `SoundingElement` adds `duration`, `articulations`, `ties`,
`courtesyAccidentals`, `accidentals`, `stemDirection`, `beamPosition`,
`stemLength`, `slurDirection`, `tieDirection`, `slur`, `tie`,
`extraNoteSpace`, `muted`.

# Package layout

```
net.cadrian.macchiatogui.nwc.mgz
├── MgzScoreReader.java        # .mgz ──► Score + MgzUiState
├── MgzScoreWriter.java        # Score + MgzUiState ──► .mgz
├── MgzScoreCodec.java         # domain model <-> DTO records
├── MgzElementCodec.java       # polymorphic element JSON <-> VisibleElement
├── MgzFormatException.java    # format errors (runtime, extends IllegalArgumentException)
└── dto/
    ├── MgzFile.java
    ├── MgzUiState.java
    ├── MgzCaret.java
    ├── MgzSelection.java
    ├── MgzScore.java
    ├── MgzScoreProperties.java
    ├── MgzEditor.java
    ├── MgzSongInfo.java
    ├── MgzPageSetup.java
    ├── MgzMargins.java
    ├── MgzFont.java
    ├── MgzStaff.java
    ├── MgzInstrument.java
    ├── MgzLyrics.java
    ├── MgzStaffProperties.java
    ├── MgzWithNextStaff.java
    └── MgzBar.java
```

DTOs are Java records. `MgzFile` mirrors the wire exactly:

```java
record MgzFile(String format, int formatVersion, MgzUiState uiState, MgzScore score) {}
record MgzUiState(boolean viewerMode, MgzCaret caret, List<MgzSelection> selection) {}
record MgzCaret(int staff, double position, int pitch, Integer barAnchor) {}
record MgzSelection(int staff, int anchor, int end) {}
record MgzScore(MgzScoreProperties properties, List<MgzStaff> staves) {}
```

`MgzStaff.elements` is `List<JsonElement>` (not `List<MgzElement>`): the
polymorphic element array is mapped by `MgzElementCodec`, avoiding a Gson
polymorphic adapter. `closingBar` is typed `MgzBar`.

# DTO records (remainder)

```java
record MgzScoreProperties(MgzEditor editor, MgzSongInfo songInfo, MgzPageSetup pageSetup) {}
record MgzEditor(int activeStaff, int caretIndex, int caretPos) {}
record MgzSongInfo(String title, String author, String lyricist,
                   String copyright1, String copyright2) {}
record MgzPageSetup(float staffSize, int zoom, boolean titlePage,
                    boolean justifyVertically, boolean printSystemSeparatorMark,
                    boolean extendLastSystem, boolean durationPadding,
                    int pageNumbers, String staffLabels, String barNumbers,
                    int startingBar, MgzMargins margins,
                    Map<String, MgzFont> fonts) {}
record MgzMargins(float left, float top, float right, float bottom, boolean mirror) {}
record MgzFont(String name, String typeface, float size, boolean bold,
               boolean italic, int charSet) {}
record MgzStaff(String name, String label, String labelAbbr, String group,
                MgzInstrument instrument, MgzLyrics lyrics,
                MgzStaffProperties properties, List<JsonElement> elements,
                MgzBar closingBar) {}
record MgzInstrument(String name, int patch, int bankMSB, int bankLSB,
                     int transposition, Map<String, Integer> dynVel) {}
record MgzLyrics(String placement, String alignment, int offset, List<String> lyrics) {}
record MgzStaffProperties(String endingBar, boolean visible, int boundaryTop,
                          int boundaryBottom, int lines, MgzWithNextStaff withNextStaff,
                          String color, boolean muted, int volume, int stereoPan,
                          int device, int channel) {}
record MgzWithNextStaff(boolean bracket, boolean brace, boolean connectBars, boolean layer) {}
record MgzBar(String visibility, boolean wide, String color, List<Float> positions,
              String style, boolean sysBreak, boolean excludeFromBarCount) {}
```

Enums travel as `String` in DTOs and are converted by `MgzScoreCodec`/`MgzElementCodec`
with `Enum.valueOf`, except the two documented special cases
(`EndingBar.MASTER_REPEAST_CLOSE` ↔ `"MASTER_REPEAT_CLOSE"`; `DynamicStyle` uses
its lowercase `name()`).

# Saver design (`MgzScoreWriter`)

```java
public final class MgzScoreWriter {

    public void write(Score score, MgzUiState uiState, Path path) throws IOException {
        MgzFile dto = MgzScoreCodec.toFile(score, uiState);
        String json = GSON.toJson(dto);
        byte[] utf8 = json.getBytes(StandardCharsets.UTF_8);

        Path temp = path.resolveSibling(path.getFileName() + ".tmp");
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(temp))) {
            ZipEntry entry = new ZipEntry("score.json");
            entry.setTime(0);                 // reproducible archive bytes
            zip.setLevel(Deflater.DEFAULT_COMPRESSION);
            zip.putNextEntry(entry);
            zip.write(utf8);
            zip.closeEntry();
        }
        Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE);
    }
}
```

- `GSON = new GsonBuilder().serializeNulls().create()` **or** omit-nulls with
  per-field explicit default writes — decision: **no `serializeNulls`** except
  `null` elements inside arrays (Gson writes those as `null` regardless), so
  object fields stay compact while position/accidental lists keep their slots.
- `MgzScoreCodec.toFile` builds DTOs in model declaration order, so the JSON is
  deterministic and diffs stay stable.
- Atomic write via temp file + `ATOMIC_MOVE`; a failed write never corrupts an
  existing `.mgz`.

# Reader design (`MgzScoreReader`)

```java
public final class MgzScoreReader {

    public Result read(Path path) throws IOException {
        try (ZipFile zip = new ZipFile(path.toFile())) {
            ZipEntry entry = zip.getEntry("score.json");
            if (entry == null) throw new MgzFormatException(path, "missing score.json");

            byte[] raw = readBounded(zip.getInputStream(entry), MAX_DECOMPRESSED_BYTES);
            JsonObject root = JsonParser.parseString(new String(raw, StandardCharsets.UTF_8))
                                        .getAsJsonObject();

            MgzFile dto = GSON.fromJson(root, MgzFile.class);
            if (!"macchiato-score".equals(dto.format())) throw new MgzFormatException(...);
            if (dto.formatVersion() > 1) throw new MgzFormatException(
                    "unsupported formatVersion " + dto.formatVersion());

            CodecOutput output = MgzScoreCodec.fromFile(dto);
            return new Result(output.score(), output.uiState());
        }
    }

    public record Result(Score score, MgzUiState uiState) {}
}
```

- `readBounded` counts decompressed bytes and throws `MgzFormatException` past
  `MAX_DECOMPRESSED_BYTES` (100 MiB; default `-1` sizes from archives are handled
  by the counted stream, not `entry.getSize()`).
- `ZipFile` + exact-name lookup: no user-supplied entry names, no zip-slip
  surface. Extra unknown entries are ignored; only `score.json` is read.
- `Score` is constructed with a package-level constant `DEFAULT_SCORE_HEADER =
  "Macchiato-gui"` because the model constructor requires a header and the
  header is no longer part of `.mgz`.

# Codec field mapping

Domain→DTO and back, one direction per section. Access relies on public getters
and setters only (no JSON annotations on the model).

- `Score.properties` → `MgzScoreProperties`; `Score.staves` → `MgzStaff`.
- `Staff.name/label/labelAbbr/group` string fields, `instrument`, `lyrics`,
  `properties`, and `elements` map 1:1; `closingBar` is a `Bar`.
- `StaffProperties.endingBar` uses the clean-name mapping
  (`MASTER_REPEAST_CLOSE` enum ↔ `"MASTER_REPEAT_CLOSE"` JSON).
- `PageSetup.fonts` map is written by iterating the existing `Fonts` map; on
  read, use `pageSetup.getFonts().getFont(name)` (public factory) then set
  `typeface/size/bold/italic/charSet`.
- `SoundingElement` arrays (`ties`, `courtesyAccidentals`, `accidentals`) are
  written index-by-index; read back with the existing indexed setters in
  ascending index order (they expect ordered inserts).
- `Chord` second-voice fields (`duration2`, `positions2`, `ties2`,
  `courtesyAccidentals2`, `accidentals2`) map to their dedicated `*2` keys.
- `Rest` has no `SoundingElement` fields, only `duration`.
- `KeySignature` writes the seven fixed alteration values in key order
  `B, E, A, D, G, C, F`.
- `Dynamic` writes `style = style.name()` (lowercase) and `velocity` as
  `Integer` (`null` → JSON `null`, meaning default velocity).
- `Tempo.base` is a nested `Duration`; `SustainPedal.status` is `Status.name()`
  (`Down`/`Released`).
- `VisibleElement.visibility`, `color` strings and `wide` map directly;
  `positions` list preserved exactly.

# `MgzElementCodec` switch

Write (`VisibleElement` → `JsonObject`):

```text
Note         → {type:"note", ...sounding common}
Chord        → {type:"chord", ...sounding common, duration2, positions2, ...2}
Rest         → {type:"rest", visibility, wide, color, positions, duration}
Bar          → {type:"bar", ...common, style, sysBreak, excludeFromBarCount}
MultiRestBar → {type:"multiRestBar", ...bar, barCount, printOnce, showBars, showRests}
Clef         → {type:"clef", ...common, clefType, octaveShift}
KeySignature → {type:"keySignature", ...common, tonic, accidentals}
TimeSignature→ {type:"timeSignature", ...common, sig, beats, beatValue}
Dynamic      → {type:"dynamic", ...common, style, velocity}
Tempo        → {type:"tempo", ...common, tempo, base, text}
SustainPedal → {type:"sustainPedal", ...common, status}
```

Read is the same switch on `type`, constructing the corresponding model class
and calling its setters. Unknown `type` throws `MgzFormatException` with the
string and element index.

# Error handling

- `MgzFormatException extends IllegalArgumentException`, constructed with the
  path and a one-line reason; IoExceptions stay IoExceptions. Callers already
  handle `IOException | RuntimeException` (see `MainFrame.openFileDialog`).
- Format gate is two checks: envelope + version. The polymorphic switch is the
  third gate; every rejection is loud (no silent drop).

# Test plan

1. **DTO round-trip** — build a full `MgzFile` DTO, `toJson`, `fromJson`, assert
   record equality (records are structural).
2. **Element codec** — each of the 11 element types, domain→JSON→domain,
   assert every field survived.
3. **Writer/reader zip** — write a `Score` to a temp `.mgz`, read back, compare
   domain via the codec-produced DTO equality; assert only `score.json` exists in
   the archive.
4. **Safety** — missing `score.json`; unknown `type`; unknown
   `formatVersion` (`2`); oversized decompression; extra ignored entry.
5. **Special mappings** — `EndingBar.MASTER_REPEAST_CLOSE` ↔ clean name;
   `DynamicStyle` lowercase; `KeySignature` alteration order; Chord `*2` lists.
6. **Fixtures** — reuse the inline `.nwctxt` bodies already used by parser tests
   to seed a model, then assert `.mgz` preserves the supported subset.

# Integration note (next stage, not this plan)

`ScoreEditor` must expose the `uiState` pieces (viewer mode, cursor, per-staff
selection) for the writer and accept them on load; that is save/load-stage work
and will be the only change to the existing GUI code.