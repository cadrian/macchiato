---
type: NWC Reference
title: "NoteWorthy Composer — Score Objects Reference"
description: "This file documents the object types that appear in NWC scores. "
---


This file documents the object types that appear in NWC scores. It is derived from the gap analysis, version history, and FAQ pages.

---

# Sounding Elements (Notes, Chords, Rests)

## `Note`
- **Properties**: Duration, Position (pitch staff position), Accidental, StemDirection, BeamPosition, Tie, Slur, Articulation, Muted, Color, Notehead, Dots, etc.
- **Behavior**: Individual note with stem, flag, dot, accidental
- **BeamPosition**: `First`, `Middle`, `End` (determines beam grouping)
- **Tie**: `Up` or `Down`
- **Slur**: `Up` or `Down`

## `Chord`
- **Properties**: Same as Note but with multiple Positions (primary and secondary)
- **Behavior**: Multiple noteheads vertically aligned, played simultaneously
- **Split-stem chords**: A chord with secondary `Pos2`/`Dur2` positions renders two voices with opposite stems; layout duration is the minimum voice duration; colliding cross-stem noteheads are offset with stems aligned between them; upper voice takes the up stem in auto mode
- **Entry**: First note normally, then `Ctrl+Enter` for additional members; `Ctrl+Shift+Enter` adds a secondary-voice member. Entering a chord member with an opposite stem direction or different duration creates a split-stem voice.
- **Removal**: `Ctrl+Backspace` on a chord member removes from its voice
- **Stem**: One shared stem per voice; primary direction follows the chord stem setting, secondary is opposite

## `Rest`
- **Properties**: Duration, Position (vertical placement), Dots, Muted, Hidden
- **Behavior**: Silent duration placeholder
- **Variations**: Can be combined with notes in RestChord objects

## `RestMultiBar`
- **Properties**: Number of measures
- **Behavior**: Multi-measure rest glyph

---

# Bar Lines

## `Bar`
- **Styles**: Standard, Double, Section Close, Ending (Repeat), Transparent
- **Properties**: Force System Break, Exclude from measure counter
- **Placement**: At measure boundaries
- **Special Endings**: Support start, continue, and close configurations with bracket height/offset options

---

# Clefs & Signatures

## `Clef`
- **Types**: Treble, Bass, Alto, Tenor, Percussion
- **Octave Shift**: Optional (e.g. Treble 8va)

## `Key`
- **Properties**: Tonic, accidental count (sharps/flats)
- **Behavior**: Affects accidentals on all notes until next key change
- **Audit**: Tools→Audit Accidentals updates notes to match key

## `TimeSig`
- **Types**: Standard (e.g. 4/4), Common Time, Alla Breve (Cut Time)
- **Behavior**: Defines measure boundaries for bar line audit

---

# Expressions & Markings

## `Dynamic`
- **Examples**: *p*, *f*, *mf*, *mp*, *pp*, *ff*, etc.
- **Behavior**: Static volume marking
- **Status in Macchiato**: Supported; rendered, parsed, editable, with optional custom velocity/channel-volume overrides and MIDI playback

## `DynamicVariance`
- **Examples**: Crescendo, Decrescendo, Diminuendo, Rinforzando, Sforzando
- **Behavior**: Gradual volume change over surrounding dynamics
- **Status in Macchiato**: Supported; rendered as short italic labels, saved in `.mgz`, MIDI velocity/channel-volume ramps (first three styles)

## Graphic hairpins
- **Representation**: `Opts:Crescendo` / `Opts:Diminuendo` on notes/chords
- **Status in Macchiato**: Supported; toolbar state buttons, `<`/`>` shortcuts, rendered wedges, MIDI ramps

## `Tempo`
- **Examples**: Quarter = 120, *Andante*
- **Behavior**: Sets playback tempo
- **Status in Macchiato**: Supported; parsed, rendered, saved, insert/edit via `TempoDialog`, and played

## `TempoVariance`
- **Examples**: *rit.*, *accel.*, *rall.*, Fermata, Caesura, Breath Mark
- **Behavior**: Gradual tempo change or pause
- **Status in Macchiato**: Supported; parsed, rendered, saved in `.mgz`, editable via `E`/Properties; non-pause styles drive linear tempo ramps between surrounding `Tempo` marks. Pause delay metadata is stored; pause playback delay remains pending.

## `Text`
- **Properties**: Content, Font, Size, Style, Color, Scale, Placement, Preserve Width
- **Behavior**: Free text annotation on score
- **Preserve Width**: Controls whether text occupies staff width or sits on top (anchor mode)
- **Status in Macchiato**: Supported; parsed, rendered with Page Setup fonts, saved in `.mgz`, insert via `X`, edit via Properties

## `SustainPedal`
- **Behavior**: Piano sustain pedal down/up markings
- **Status in Macchiato**: Supported (parsed, rendered as SMuFL pedal glyphs, played as CC64, editable via `U`)

## `PerformanceStyle`
- **Behavior**: Performance/style annotations
- **Status in Macchiato**: Stubbed in parser, not rendered

## `Flow`
- **Purpose**: Da capo, Dal Segno, Coda, To Coda, and Fine navigation symbols
- **Properties**: `Style` (`Coda`, `Segno`, `Fine`, `ToCoda`, `DaCapo`, `DCalCoda`, `DCalFine`, `DalSegno`, `DSalCoda`, `DSalFine`), `Pos`, `Justify`, common visibility/color/wide
- **Behavior**: Rendered flow symbols and score-level playback branching
- **Status in Macchiato**: Supported — parsed/modeled/`.mgz`, editor/print rendering, dialog insertion, and flow-aware MIDI playback navigation

## `Marker`
- **Purpose**: Greater control over articulation, slur, and triplet rendering (v2.75)
- **Properties**: `Target` (comma-separated `Articulation`, `Slur`, `Triplet`;
  defaults to all three), `Pos`, common visibility/color
- **Behavior**: Placement mark that affects the following note/chord: positions,
  colorizes, or hides articulation groups, slurs, and triplets; slur marker
  positions can extend the curve farther but never nearer
- **Status in Macchiato**: Supported — parsed/modeled/`.mgz` round-trip,
  edit-only editor marker with insert/edit dialog, and rendering effects applied
  to articulations, slurs, and triplets

---

# Lyrics

## `Lyrics` / `Lyric1`..`Lyric8`
- **Properties**: Line count, syllable alignment, spacing
- **Behavior**: Text sung with notes
- **Entry**: Edit→Lyrics (Ctrl+L)
- **Status in Macchiato**: Supported; parsed, attached to eligible notes/chords, rendered above/below with alignment/offset, saved in `.mgz`, edited via `Ctrl+L` / `LyricsDialog` (2026-12-28)

---

# Page & System Layout

## `Boundary`
- **Types**: `Collapse`, `EndCollapse`, `Gap`, `NewSystem`, `NewSize`, `Reset`
- **Purpose**: Page/system breaks, staff spacing changes, collapsible staff
  sections, and Coda gaps
- **Properties**: `Width`/`SystemConnections` (Gap), `NewPage` (NewSystem),
  `Upper`/`Lower` (NewSize), common visibility/color
- **Status in Macchiato**: Supported — all six styles parse/model/round-trip in
  `.mgz`; edit-only editor markers with layout width; print layout honors forced
  system/page breaks, shared-time gaps that preserve cross-staff alignment,
  per-system staff boundary offsets, and collapsible printed staff subsets.

---

# MIDI & Controller

## `MPC` (Multi-point Controller)
- **Purpose**: Volume sweeps, pitch bend, controller automation
- **Properties**: Controller type, Absolute/Linear Sweep, time resolution, sweep resolution, Initial + Settings 2-4 with delta time offsets and controller values
- **Empty time offsets**: Can reset sweeps (v2.75)
- **Status in Macchiato**: Supported; parses, renders as `[mpc:XXX]` marker (not printed by default, width preserved), saves in `.mgz`, edits via `MpcDialog`, and emits MIDI controller/tempo/pitch-bend automation

## `Instrument`
- **Purpose**: Mid-staff instrument changes
- **Properties**: Name, Patch, Bank, Transposition, DynVel, Pitch Bend Range, Placement, Visibility
- **Status in Macchiato**: Supported; parsed, rendered as instrument name, saved in `.mgz`, editable via Instrument Change dialog (shared Instrument panel plus Placement/Visibility), emits bank/program changes at its timestamp

---

# Special / Stubbed Objects

## `RestChord`
- **Purpose**: Simultaneous primary rest plus secondary-voice chord
- **Properties**: `Dur` (primary rest), `Dur2` (secondary chord), `Pos2`
  (secondary chord positions), `Opts` (`Stem` applies to the rest group)
- **Behavior**: Element layout/playback duration is `min(Dur, Dur2)`; the
  secondary chord plays its own full duration; `Stem=Up` places the rest
  above the chord and `Stem=Down` below
- **Status in Macchiato**: Supported — parsed/modeled/`.mgz`, rendered and
  editable, playback secondary voice, and cross-staff timing preserved

## `User`
- **Purpose**: Custom user objects (plugin API)
- **Properties**: Object type tag, `Class` (`Standard`, `StaffSig`, `Span`), `Pos`,
  visibility/color, and plugin-defined properties filtered by the script `spec`.
- **Script**: `<Object-Type-Name>.nwcuser.lua` loaded by the Object Plugin API
  (events `create`, `audit`, `spin`, `onChar`, `transpose`, `play`, `span`,
  `width`, `draw`, plus `menu*`; host packages `nwc`, `nwc.ntnidx`,
  `nwc.drawpos`, `nwcdraw`, `nwcui`, `nwcplay`, and `nwc.toolbox`).
- **Status in Macchiato**: Supported. Parser/model/`.mgz` preserve object type,
  `Class`, ordered custom properties, and common fields; the lossless nwctxt
  line DOM/writer preserves unknown data. The sandboxed Lua 5.2 runtime,
  configurable per-event timeout with cached render fallback, Windows/Wine
  plugin discovery, API compatibility audit, Tools > Manage Objects (`Enabled`,
  `NWC 2.75a compatible`), and the complete 2.75a Object Plugin API are
  implemented (`create`/`audit`/`spin`/`onChar`/`transpose`/`menu*`/`width`/
  `draw`/`play`/`span`, `nwcui`, `nwc.ntnidx`, `nwc.drawpos`, `nwcdraw`,
  `nwcplay`, `nwc.toolbox`, StaffSig/Span print auto-insertion, Insert
  Object, spec-driven Properties dialog, context menu and key hooks) with
  editor-only anchors and SMuFL symbol translation for compatible plugins.
  All 33 installed plugin scripts load and render in edit/print smoke tests.
  Lua user tools (`nwcut`), embedded and standalone tools, external console
  tools, Tools > User Tool UI with undoable apply, and unknown-field safety
  disabling are implemented as well (2026-12-31). See `nwc/scripting.md`.

## `Hidden` flag
- Available on notes, rests, various items
- Shown in editor in active/inactive colors for identification
- Not printed

---

# Object Plugin API Objects (v2.75+)

Custom objects created via the Object Plugin API can extend NWC with new notation elements. These are not part of the standard object set and are defined by user-created plugins. In nwctxt they appear as `|User|<Object-Type-Name>|...`; Macchiato preserves and executes them through the Lua compatibility layer (see `nwc/scripting.md`).

---

*Sources: gap_analysis.md, NWC version history, FAQ pages, NWC info pages*
