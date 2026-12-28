---
type: Context
title: "NoteWorthy Composer (NWC) vs. Macchiato Element Compatibility Gap Analysis"
description: "This document details the feature gaps between NoteWorthy Composer (NWC) .nwctxt specification and the current parsing and rendering capabilities of Macchiato-gui, focusing purely on read-only rendering compatibility."
---


This document details the feature gaps between NoteWorthy Composer (NWC) `.nwctxt` specification and the current parsing and rendering capabilities of **Macchiato-gui**, focusing purely on **read-only rendering compatibility**.

---

# 1. Summary of Object Gaps

| NWCTXT Object Tag | Parser Status (`NwcModelBuilder`) | Model Representation | GUI Builder (`NoteEditorBuider`) | Drawing/Layout Status |
| :--- | :--- | :--- | :--- | :--- |
| `|Note|` | **Supported** | `Note` | **Supported** | Renders noteheads, accidentals, stems, flags, dots, beams, tuplets, articulations, and grace notes. Direct `Enter` entry; dots/articulation/grace toolbar+shortcuts; stem direction; Properties dialog. |
| `|Rest|` | **Supported** | `Rest` | **Supported** | Renders rest glyphs, including dotted/double-dotted rests. Insert and Properties editing are supported. |
| `|Bar|` | **Supported** | `Bar` | **Supported** | Renders standard, double, section close, repeat, and ending bar styles. `Tab` inserts a standard bar, decorated bar dialog inserts others, Properties edits, and `Ctrl+Shift+Up/Down` cycles bar styles. |
| `|Ending|` | **Supported** | `Ending` | **Supported** | Renders bracket + number over the first measure; `D` (D.S./D.C.) label muted in editor / hidden in viewer. `S` inserts and Properties edits endings. |
| `|RestMultiBar|` | **Supported** | `MultiRestBar` | **Supported** | Renders multi-measure rests. |
| `|Clef|` | **Supported** | `Clef` | **Supported** | Renders Treble, Bass, Alto, Tenor clefs, including octave shifts; insert/edit via `ClefDialog`. |
| `|Key|` | **Supported** | `KeySignature` | **Supported** | Renders key signatures with sharps and flats; insert/edit via `KeySignatureDialog`. |
| `|TimeSig|` | **Supported** | `TimeSignature` | **Supported** | Renders standard and common/cut-time signatures; insert/edit via `TimeSignatureDialog`. |
| `|Chord|` | **Supported** | `Chord` | **Supported** | Renders all noteheads (primary and secondary) with proper voicing offsets and accidental collision avoidance via `ChordLayout`. |
| `|Lyrics|`, `|Lyric1..8|` | **Supported** | `Lyrics` | **Supported** | Renders up to 8 lyric lines with Top/Bottom placement, offset, Standard/Start alignment, hyphen spacing, staff-height reservation, and `Ctrl+L` editor; attachment honors rest/grace/tie/slur and Never/Always rules. |
| `|Boundary|` | **Missing (Stub)** | None | **Missing** | Ignored. Visual page/system formatting boundaries are not displayed. |
| `|Dynamic|` | **Supported** | `Dynamic` | **Supported** | Renders static dynamics (ppp–fff) as SMuFL glyphs; custom velocity/channel-volume overrides; insert/edit via `DynamicDialog`. |
| `|DynamicVariance|` | **Supported** | `DynamicVariance` | **Supported** | Renders text labels (`cresc.`, `decresc`, `dim.`, `rfz`, `sfz`); MIDI ramps between surrounding dynamics; insert/edit (`Y`/`DynamicVarianceDialog`). |
| `|Tempo|` | **Supported** | `Tempo` | **Supported** | Renders tempo markings (note glyph + BPM / text) using Page Setup fonts; insert/edit via `TempoDialog`; MIDI playback. |
| `|TempoVariance|` | **Supported** | `TempoVariance` | **Supported** | Renders text/glyph tempo variances (Accelerando, Rallentando, Fermata, Caesura, etc.) and drives linear tempo ramps between surrounding Tempo marks; pause delay metadata stored. |
| `|Text|` | **Supported** | `Text` | **Supported** | Renders free text expressions with Page Setup fonts, scale, justify, placement, visibility/color, and preserve-width/anchor modes; insert (`X`) and Properties edit. |
| `|SustainPedal|` | **Supported** | `SustainPedal` | **Supported** | Renders pedal down/up glyphs; MIDI CC64; insert/edit (`U`/`SustainPedalDialog`). |
| `|PerformanceStyle|` | **Missing (Stub)** | None | **Missing** | Ignored. Performance/style annotations are not displayed. |
| `|Marker|` | **Missing (Stub)** | None | **Missing** | Ignored. Placement marks affecting adjacent notation (articulation/slur/triplet) are not displayed. |
| `|MPC|` | **Missing (Stub)** | None | **Missing** | Ignored. Multi-point controllers (e.g. tempo/velocity sweeps) are not displayed. |
| `|Instrument|` | **Supported** | `InstrumentChange` | **Supported** | Renders instrument name, saves/edits via Instrument Change dialog, and emits bank/program changes during playback. |
| `|RestChord|` | **Missing (Stub)** | None | **Missing** | Ignored. Chords composed of rests are ignored. |
| `|User|` | **Missing (Stub)** | None | **Missing** | Ignored. Custom user objects are ignored. |

---

# 2. Detailed Gap Descriptions

## A. Partial/Incomplete Notation Support

### 1. Chord Rendition (`|Chord|`)
*   **Status**: **RESOLVED** (2026-08-17)
*   **Fix**: `NoteEditorBuider.java` now iterates over both primary positions (`getPositionCount()`) and secondary positions (`getPosition2Count()`), creating `NoteHeadItem` instances for all chord noteheads. The existing `ChordLayout` class handles horizontal voicing offsets (alternating notehead placement for seconds) and accidental collision avoidance automatically.
*   **Model Support**: `Chord.java` added `getPosition2Count()` to expose the count of secondary pitches.

### 2. Note Articulations
*   **Status**: **RESOLVED** (2026-09-03; updated 2026-12-28)
*   Staccato, Staccatissimo, Tenuto, Accent, and Marcato are parsed, rendered via `ArticulationItem` (SMuFL glyphs, Gould stacking order, stem-side placement rule), and played with the corresponding duration/velocity treatment. Grace notes use zero written time, small notehead rendering, and grace-specific MIDI duration; editing/toggle is supported via the Grace toolbar button and `=`.
*   Editing UI currently exposes Staccato (`,`), Tenuto (`_`), Accent (`!`), and Grace (`=`); Staccatissimo and Marcato are parsed/rendered/played but do not yet have dedicated toolbar/edit actions.

### 3. Slurs and Ties
*   **Status**: **RESOLVED** (2026-09-02)
*   Slurs and ties are parsed (`Opts:Slur`/`Opts:Tie` plus per-pitch `^` markers), linked in `NoteEditorBuider`, and drawn as tapered Bézier arcs in `SlurTieArc`; MIDI playback honors slur full-value and tie merging. Editing supports selection toggles, armed next-entry states, and chord-member ties (2026-11-23). Known limitation: no collision avoidance, arcs skipped under clip culling.

### 4. Additional Note/Chord Options
*   **Current Parsing**: `ArticulationsOnStem` (bare `Opts` flag) and `Lyric=Never` (keyed `Opts` value) are parsed into `SoundingElement` and round-tripped through `.mgz` (2026-11-22).
*   **The Gap**: Both flags are stored and editable in Note properties, but `ArticulationsOnStem` is not yet applied by rendering and `Lyric=Never` has no lyric renderer to suppress.

### 5. Note Attributes, Stems and Entry
*   **Dots**: Single/double augmentation dots parse, render, save, play, and edit via the Dotted/Double-dotted toolbar buttons and `.`/`:` shortcuts. Double-dotted rendering uses one repeated dot glyph (2026-12-28).
*   **Grace and articulations**: Grace notes and the Staccato/Tenuto/Accent toolbar buttons and shortcuts are implemented, including armed next-entry state and selection toggles (2026-12-28).
*   **Stems and movement**: `Shift+Up/Down` toggles selected notes/chords or the global insert stem/beam direction; `Ctrl+Shift+Up/Down` moves selected elements by priority notes > other elements > rests > barlines (barlines cycle `BarStyle`); `Ctrl+Up/Down` moves the cursor by an octave (2026-12-28).
*   **Direct note entry**: `Enter` directly inserts a note through `EnterNoteAction` / `ScoreEditor.enterNote()`; `NoteDialog` is used for Properties editing, not for Enter (2026-12-28). `Ctrl+Enter` still adds chord members.

### 6. Properties and Insert Dialogs
*   All currently rendered element types have Properties dialogs via `Alt+Enter` / `Ctrl+E`, with Placement/Visibility tabs where applicable. With no selection, the same action opens `Staff Properties` (General, Visual, Midi, Instrument tabs) (2026-12-28).
*   Staff Properties and the standalone Instrument Change dialog use the shared `InstrumentPanel`, backed by one globally selected `.nwcitree` list (bundled General MIDI by default). `Change List…` opens a file browser in the configured Instrument Tree folder; selections apply Name, Patch, Bank, Transposition and dynamic velocities as editable snapshots (2026-12-28).
*   Insert actions exist for Rest (`Space`), Bar (`Tab`; decorated dialog), Multi-measure Rest (`M`), Clef (`C`), Dynamic (`D`), Dynamic Variance (`Y`), Key Signature (`K`), Tempo (`T`), Time Signature (`G`), Special Ending (`S`), Sustain Pedal (`U`), and the generic element dialogs.

## B. Completely Missing/Stubbed Features

### 1. Lyrics System
*   **Status**: **RESOLVED** (2026-12-28)
*   Lyrics settings and lines parse, tokenize (hyphens, whitespace, `_` skips), attach to eligible notes/chords with Never/Always overrides, render above/below with offset and alignment, reserve staff height/width, save in `.mgz`, and edit through `Ctrl+L` / `LyricsDialog` with undo. MIDI/karaoke lyric import/export and title-page Lyricist layout remain out of scope.

### 2. Dynamics & Tempo Markings
*   **Supported**: `|Dynamic|` (static dynamics ppp–fff) and `|Tempo|` (note glyph + BPM/text) are parsed, built, and drawn.
*   **Implemented**: `|DynamicVariance|` parses, renders, saves in `.mgz`, and drives MIDI velocity/channel-volume ramps. Graphic note hairpins (`Opts:Crescendo`/`Diminuendo`) are also rendered and played.
*   **Implemented**: `|TempoVariance|` is parsed (`Style`, `Pause`, `Justify`, `Placement`, visibility/position), rendered, saved in `.mgz`, editable via `TempoVarianceDialog`, and non-pause styles feed linear `TEMPO` automation curves. Pause delay metadata is stored; actual pause playback delay remains a follow-up.

### 3. Text Blocks
*   **Implemented**: `|Text|` parses (`Text`, `Font`, `Scale`, `Justify`, `Placement`, `Pos`, `Wide`, `Visibility`, `Color`), renders via `TextElement` with bundled/page fonts, saves in `.mgz`, inserts via `X`/`TextDialog`, and edits through Properties.
*   **The Gap**: Lyrics blocks remain unrendered; free text is supported for already rendered staff annotations.

### 4. Special Endings (`|Ending|`)
*   **Status**: **PARTIAL** (2026-11-22)
*   Parsed into the `Ending` model and round-tripped through `.mgz`. Rendered by `EndingElement` as a first-measure bracket anchored to the top of the reserved staff strip, with the number label drawn under the bracket. Left vertical hook always drawn; right vertical hook only when `ClosedBracket:Y` (closed ending). Loaded from nwctxt (`nwcCompat=true`) uses the NWC label convention (`1.2.3.4.`); otherwise modern engraving (single, en-dash range, or comma list). `D` for the default D.S./D.C. ending is muted/hidden. Optional non-NWC `text` override is round-tripped in `.mgz` only.
*   **The Gap**: Insert/edit works (`S` inserts; `Alt+Enter` / `Ctrl+E` edits a single selected ending) via `SpecialEndingDialog`, including endings selection, closed ending, NWC compatibility flag, bracket height, vertical offset, the optional `text` label, and a Visibility tab. All currently rendered element types now have Property dialogs (Placement/Visibility tabs where applicable); unimplemented element types and multi-element selections are not handled by Properties yet. Playback iteration filtering still not implemented.

---

# 3. Score Layout & Formatting Gaps

*   **Infinitely Horizontal Staves**: Currently, each staff editor renders its entire contents in a single, continuous horizontal row. Real NWC utilizes page margins and system/formatting breaks (`Boundary` elements) to break staves into multiple lines (systems) per page, similar to a physical sheet of paper.


# 4. Playback, MIDI Options and Ports (2026-12-28)

*   **Start-point configuration**: `PlayFrom` supports `from beginning`, `from insertion point`, `from current measure`, and `from 1/2/3 measures back`; `ScoreEditor.getPlaybackStartTick` resolves the focused cursor/measure ticks and `PlaybackStartResolver` clamps at the staff start.
*   **Start countdown**: `PlayPauseButton` delays initial playback by the configured seconds; pause/stop cancels it; resume continues from the saved tick without a new countdown.
*   **Play notes on entry**: Keyboard-entered notes/chords are previewed via `MidiNotePreview` using the focused staff's configured device/channel, active clef/key, and current dynamic velocity. Disabled when port usage is `While Playing` or the option is unchecked in the Midi options.
*   **Port usage policy**: `MidiPortManager` owns configured ports according to `Always`, `While Active`, or `While Playing`; focus loss stops playback and releases ports under `While Active`; pause/stop/finish releases ports under `While Playing` and resume reopens at the saved tick.
*   **Start-state restoration**: `PlaybackStartSetup` restores bank select/program change, latest control changes, current tempo, and notes already sounding at a non-zero start tick; `PlayerSequencerMessageVisitor` filters earlier events.
*   **MIDI dynamics/automation**: Dynamic velocity/volume overrides and `DynamicVariance`/graphic hairpin ramps feed the existing `AutomationTimeline`/`DynamicAutomationPlanner` playback path. `Rinforzando`/`Sforzando` render and parse but do not create MIDI ramps; `TempoVariance`, MPC, MIDI import/export, recording/echo, and a note-chase disable option remain unimplemented.


# 5. Page Setup, Bundled Fonts and Text (2026-12-28)

*   **Page Setup**: `File > Page Setup…` (`PageSetupAction`) edits a working copy with Contents, Fonts, Options, and Margins tabs; OK commits via undoable `EditPageSetup`, Cancel/Escape discards. No printing or Preview tab.
*   **Model/persistence**: `PageSetup` gained `allowLayering`, `notationTypeface`, `marginUnits`; all 12 font styles are populated with bundled defaults; nwctxt parses `AllowLayering`; `.mgz` round-trips all fields including `Text`.
*   **Bundled fonts**: Linux Libertine O (Regular/Italic/Bold/Bold Italic) and EB Garamond (Regular/Italic/Bold), OFL, deployed under `src/main/resources/fonts/text/`. `ScoreFonts` resolves bundled faces first, falls back to system families, then Linux Libertine O / serif.
*   **Element typography**: existing text-bearing elements use resolved Page Setup styles (StaffItalic for dynamic text, StaffBold for tempo/ending/header text); `StaffSize` drives notation base size; `TextElement` uses its configured style, scale, justify, placement, visibility, color and preserve-width/anchor behavior.
*   **Contents behavior**: hidden staff properties are persisted and excluded from painting/labels; `AllowLayering` gates staff layering. Print-only fields are persisted for future printing.
