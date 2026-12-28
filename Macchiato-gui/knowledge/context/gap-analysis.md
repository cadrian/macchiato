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
| `|Note|` | **Supported** | `Note` | **Supported** | Renders noteheads, accidentals, stems, flags, dots, beams, tuplets. |
| `|Rest|` | **Supported** | `Rest` | **Supported** | Renders rest glyphs. |
| `|Bar|` | **Supported** | `Bar` | **Supported** | Renders standard, double, section close, and ending bar styles. |
| `|Ending|` | **Supported** | `Ending` | **Supported** | Renders bracket + number over the first measure; `D` (D.S./D.C.) label muted in editor / hidden in viewer; not editable. |
| `|RestMultiBar|` | **Supported** | `MultiRestBar` | **Supported** | Renders multi-measure rests. |
| `|Clef|` | **Supported** | `Clef` | **Supported** | Renders Treble, Bass, Alto, Tenor clefs, including octave shifts. |
| `|Key|` | **Supported** | `KeySignature` | **Supported** | Renders key signatures with sharps and flats. |
| `|TimeSig|` | **Supported** | `TimeSignature` | **Supported** | Renders standard and common/cut-time signatures. |
| `|Chord|` | **Supported** | `Chord` | **Supported** | Renders all noteheads (primary and secondary) with proper voicing offsets and accidental collision avoidance via `ChordLayout`. |
| `|Lyrics|`, `|Lyric1..8|` | **Supported** | `Lyrics` | **Missing** | Ignored by the GUI builder; lyrics text is not rendered. |
| `|Boundary|` | **Missing (Stub)** | None | **Missing** | Ignored. Visual page/system formatting boundaries are not displayed. |
| `|Dynamic|` | **Supported** | `Dynamic` | **Supported** | Renders static dynamics (ppp–fff) as SMuFL glyphs. |
| `|DynamicVariance|` | **Supported** | `DynamicVariance` | **Supported** | Renders text labels (`cresc.`, `decresc`, `dim.`, `rfz`, `sfz`); MIDI ramps between surrounding dynamics. |
| `|Tempo|` | **Supported** | `Tempo` | **Supported** | Renders tempo markings (note glyph + BPM / text). |
| `|TempoVariance|` | **Missing (Stub)** | None | **Missing** | Ignored. Gradual tempo changes (*rit.*, *accel.*) and fermatas are not displayed. |
| `|Text|` | **Missing (Stub)** | None | **Missing** | Ignored. Free text labels on the score are not displayed. |
| `|SustainPedal|` | **Supported** | `SustainPedal` | **Supported** | Renders pedal down/up glyphs. |
| `|PerformanceStyle|` | **Missing (Stub)** | None | **Missing** | Ignored. Performance/style annotations are not displayed. |
| `|Marker|` | **Missing (Stub)** | None | **Missing** | Ignored. Placement marks affecting adjacent notation (articulation/slur/triplet) are not displayed. |
| `|MPC|` | **Missing (Stub)** | None | **Missing** | Ignored. Multi-point controllers (e.g. tempo/velocity sweeps) are not displayed. |
| `|Instrument|` | **Missing (Stub)** | None | **Missing** | Ignored. Mid-staff instrument changes are ignored. |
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
*   **Status**: **RESOLVED** (2026-09-03)
*   Staccato, Staccatissimo, Tenuto, Accent, Marcato are parsed, rendered via `ArticulationItem` (SMuFL glyphs, Gould stacking order, stem-side placement rule), and played with the corresponding duration/velocity treatment. Grace notes remain deferred.

### 3. Slurs and Ties
*   **Status**: **RESOLVED** (2026-09-02)
*   Slurs and ties are parsed (`Opts:Slur`/`Opts:Tie` plus per-pitch `^` markers), linked in `NoteEditorBuider`, and drawn as tapered Bézier arcs in `SlurTieArc`; MIDI playback honors slur full-value and tie merging. Known limitation: no collision avoidance, arcs skipped under clip culling.

### 4. Additional Note/Chord Options
*   **Current Parsing**: `ArticulationsOnStem` (bare `Opts` flag) and `Lyric=Never` (keyed `Opts` value) are parsed into `SoundingElement` and round-tripped through `.mgz` (2026-11-22).
*   **The Gap**: Both flags are stored but not acted upon — stem-side articulation placement and lyric-syllable suppression are not rendered or editable yet.

## B. Completely Missing/Stubbed Features

### 1. Lyrics System
*   **Current Parsing**: Lyrics settings (`Lyrics`) and lines (`Lyric1` through `Lyric8`) are parsed and stored in `Staff`.
*   **The Gap**: There is no layout step or text rendering mechanism in `ScoreEditor.java` or `StaffEditor.java` to measure, align, and draw lyrics lines below staff lines.

### 2. Dynamics & Tempo Markings
*   **Supported**: `|Dynamic|` (static dynamics ppp–fff) and `|Tempo|` (note glyph + BPM/text) are parsed, built, and drawn.
*   **Implemented**: `|DynamicVariance|` parses, renders, saves in `.mgz`, and drives MIDI velocity/channel-volume ramps. Graphic note hairpins (`Opts:Crescendo`/`Diminuendo`) are also rendered and played.
*   **The Gap**: `|TempoVariance|` (*rit.*, *accel.*, fermatas/caesuras) remains stubbed in `NwcModelBuilder` and never drawn.

### 3. Text Blocks
*   **Current Parsing**: General `|Text|` elements are stubbed.
*   **The Gap**: Floating annotations, title labels, and lyrics blocks are not visible.

### 4. Special Endings (`|Ending|`)
*   **Status**: **PARTIAL** (2026-11-22)
*   Parsed into the `Ending` model and round-tripped through `.mgz`. Rendered by `EndingElement` as a first-measure bracket anchored to the top of the reserved staff strip, with the number label drawn under the bracket. Left vertical hook always drawn; right vertical hook only when `ClosedBracket:Y` (closed ending). Loaded from nwctxt (`nwcCompat=true`) uses the NWC label convention (`1.2.3.4.`); otherwise modern engraving (single, en-dash range, or comma list). `D` for the default D.S./D.C. ending is muted/hidden. Optional non-NWC `text` override is round-tripped in `.mgz` only.
*   **The Gap**: Insert/edit works (`S` inserts; `Alt+Enter` / `Ctrl+E` edits a single selected ending) via `SpecialEndingDialog`, including endings selection, closed ending, NWC compatibility flag, bracket height, vertical offset, the optional `text` label, and a Visibility tab. All currently rendered element types now have Property dialogs (Placement/Visibility tabs where applicable); unimplemented element types and multi-element selections are not handled by Properties yet. Playback iteration filtering still not implemented.

---

# 3. Score Layout & Formatting Gaps

*   **Infinitely Horizontal Staves**: Currently, each staff editor renders its entire contents in a single, continuous horizontal row. Real NWC utilizes page margins and system/formatting breaks (`Boundary` elements) to break staves into multiple lines (systems) per page, similar to a physical sheet of paper.
