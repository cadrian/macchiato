---
type: NWC Reference
title: "NoteWorthy Composer — File Formats"
description: "NWC file formats (.nwc, .nwctxt) and related MIDI/karaoke formats, with compatibility notes."
---


# Supported File Types

| Extension | Type | Description |
|---|---|---|
| `*.nwc` | Binary | Native compressed NWC format (default save format since v1.70) |
| `*.nwctxt` | Text | Human-readable text representation of NWC scores |
| `*.mid` | MIDI | Standard MIDI File (Type 0 and Type 1) import/export |
| `*.kar` | Karaoke | MIDI with embedded lyrics (lyric text imported) |

# *.nwc (Binary Format)

- Compressed by default (since v1.70)
- Proprietary binary format
- Not publicly documented
- Contains full score data: notes, staves, layout, MIDI settings, etc.
- Version 2.75 saves cannot be opened in Version 1.x
- Version 1.x files can be opened in Version 2.x

# *.nwctxt (Text Format)

- Human-readable, line-oriented text format
- Used for all clipboard operations in v2.75+
- Full "round trip" support: can open, edit, and save without data loss
- Each element is represented as a text block with properties
- **This is the primary format Macchiato-gui targets for compatibility**

## nwctxt Structure (Inferred)

Based on gap analysis and FAQ references, nwctxt uses a pipe-delimited tag syntax:

```
|Note|Dur:4th|Pos:0
|Rest|Dur:Half
|Bar|
|Clef|Type:Treble
|Key|Signature:Bb,Eb,Ab
|TimeSig|Signature:Common
|Chord|Dur:4th|Pos:0,2,4
```

Each element starts with `|Type|` followed by property-value pairs separated by pipes (`|`).

## Known nwctxt Object Tags

From `gap_analysis.md` and NWC documentation:

| Tag | Status in Macchiato-gui |
|---|---|
| `|Note|` | **Supported** |
| `|Rest|` | **Supported** |
| `|Bar|` | **Supported** |
| `|RestMultiBar|` | **Supported** |
| `|Clef|` | **Supported** |
| `|Key|` | **Supported** |
| `|TimeSig|` | **Supported** |
| `|Chord|` | **Supported** |
| `|Lyrics|`, `|Lyric1..8|` | **Supported** (placement, alignment, offset, up to 8 lines; `_` skip token) |
| `|Boundary|` | **Supported** (six styles, visibility, `.mgz` round-trip; editor markers and print layout) |
| `|Dynamic|` | **Supported** (velocity/volume overrides in `Opts`) |
| `|DynamicVariance|` | **Supported** (styles, position, visibility) |
| `|Tempo|` | **Supported** |
| `|TempoVariance|` | **Supported** |
| `|Text|` | **Supported** |
| `|SustainPedal|` | **Supported** |
| `|PerformanceStyle|` | Stub |
| `|Marker|` | **Supported** (`Target` list/`Pos`/visibility/color; `.mgz`; editor marker; rendering effects) |
| `|Flow|` | **Supported** (all ten styles, position/justify/visibility; rendering and playback navigation) |
| `|MPC|` | **Supported** (full controller set, Absolute/Linear Sweep, Initial + Settings 2-4) |
| `|Instrument|` | **Supported** (Name, Patch, Bank, Trans, DynVel, Pos, Wide, Visibility, Color) |
| `|RestChord|` | **Supported** (primary rest + secondary chord, timing/stem rules) |
| `|User|` | **Supported** (`|User|<Object-Type-Name>|...`; parsed to `UserObject` with ordered unknown properties, preserved in `.mgz` and the lossless nwctxt line DOM/writer, rendered/edited/played through `*.nwcuser.lua` plugins and Manage Objects) |

## Instrument Trees (`.nwcitree`)

NWC-compatible instrument tree text format, parsed by `NwcitreeParser`
(recursive descent, ISO-8859-1). Supports `#` comments, `\Branch` paths,
root `\=` defaults, branch inheritance, `Name=Patch` entries, and
`Bank(msb,lsb)`, `DynVel(ppp..fff)`, `Trans(n)` properties. Macchiato bundles
`instruments/general-midi.nwcitree`, and one active `.nwcitree` file can be
selected globally through the `Change List…` file browser starting in the
configured Instrument Tree folder.

## Lua Scripting and User Tools

The line-level `NwctxtDocument` DOM/writer also backs `nwcut` user-tool clip
and file input/output, preserving unsupported tags and unknown fields until
edited. `|User|` objects are executed through the Lua 5.2 Object Plugin API
and `nwcFile`/`nwcStaff`/`nwcItem` user-tool objects; see
`nwc/scripting.md` for folders, safety, and differences.

# Find / Filtered Properties Text Representation

The editor uses the same text representation for Find and Filtered Properties commands:

```
|Note|Dur:4th
|Dur:4th
|Tempo|Base:Quarter|Tempo:120
|Tempo|*
```

This confirms that the pipe-delimited format is the canonical internal representation.

# MIDI Import/Export

- SMF Type 0 and Type 1 supported
- Lyric events imported when opening MIDI files
- Lyrics saved into MIDI export
- Tempo track detection in import wizard
- Track splitting during import
- MIDI import safeguards for null tempos

---

*Source: noteworthycomposer.com info pages, FAQ (faq30.md), gap analysis*
