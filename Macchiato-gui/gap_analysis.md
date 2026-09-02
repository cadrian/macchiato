# NoteWorthy Composer (NWC) vs. Macchiato Element Compatibility Gap Analysis

This document details the feature gaps between NoteWorthy Composer (NWC) `.nwctxt` specification and the current parsing and rendering capabilities of **Macchiato-gui**, focusing purely on **read-only rendering compatibility**.

---

## 1. Summary of Object Gaps

The table below summarizes the support status of every major `.nwctxt` object type encountered during parsing:

| NWCTXT Object Tag | Parser Status (`NwcModelBuilder`) | Model Representation | GUI Builder (`NoteEditorBuider`) | Drawing/Layout Status |
| :--- | :--- | :--- | :--- | :--- |
| `|Note|` | **Supported** | `Note` | **Supported** | Renders noteheads, accidentals, stems, flags, dots, beams, tuplets. |
| `|Rest|` | **Supported** | `Rest` | **Supported** | Renders rest glyphs. |
| `|Bar|` | **Supported** | `Bar` | **Supported** | Renders standard, double, section close, and ending bar styles. |
| `|RestMultiBar|` | **Supported** | `MultiRestBar` | **Supported** | Renders multi-measure rests. |
| `|Clef|` | **Supported** | `Clef` | **Supported** | Renders Treble, Bass, Alto, Tenor clefs, including octave shifts. |
| `|Key|` | **Supported** | `KeySignature` | **Supported** | Renders key signatures with sharps and flats. |
| `|TimeSig|` | **Supported** | `TimeSignature` | **Supported** | Renders standard and common/cut-time signatures. |
| `|Chord|` | **Supported** | `Chord` | **Supported** | Renders all noteheads (primary and secondary) with proper voicing offsets and accidental collision avoidance via `ChordLayout`. |
| `|Lyrics|`, `|Lyric1..8|` | **Supported** | `Lyrics` | **Missing** | Ignored by the GUI builder; lyrics text is not rendered. |
| `|Boundary|` | **Missing (Stub)** | None | **Missing** | Ignored. Visual page/system formatting boundaries are not displayed. |
| `|Dynamic|` | **Missing (Stub)** | None | **Missing** | Ignored. Static volume markings (e.g., *p*, *f*, *mf*) are not displayed. |
| `|DynamicVariance|` | **Missing (Stub)** | None | **Missing** | Ignored. Dynamic lines/hairpins (crescendo, decrescendo) are not displayed. |
| `|Tempo|` | **Missing (Stub)** | None | **Missing** | Ignored. Tempo markings (e.g., *Quarter = 120*) are not displayed. |
| `|TempoVariance|` | **Missing (Stub)** | None | **Missing** | Ignored. Gradual tempo changes (*rit.*, *accel.*) and fermatas are not displayed. |
| `|Text|` | **Missing (Stub)** | None | **Missing** | Ignored. Free text labels on the score are not displayed. |
| `|SustainPedal|` | **Missing (Stub)** | None | **Missing** | Ignored. Pedal down/up indications are not displayed. |
| `|PerformanceStyle|` | **Missing (Stub)** | None | **Missing** | Ignored. Performance/style annotations are not displayed. |
| `|Marker|` | **Missing (Stub)** | None | **Missing** | Ignored. Section indicators or repeat signs are not displayed. |
| `|MPC|` | **Missing (Stub)** | None | **Missing** | Ignored. MIDI program changes are ignored. |
| `|Instrument|` | **Missing (Stub)** | None | **Missing** | Ignored. Mid-staff instrument changes are ignored. |
| `|RestChord|` | **Missing (Stub)** | None | **Missing** | Ignored. Chords composed of rests are ignored. |
| `|User|` | **Missing (Stub)** | None | **Missing** | Ignored. Custom user objects are ignored. |

---

## 2. Detailed Gap Descriptions

### A. Partial/Incomplete Notation Support

#### 1. Chord Rendition (`|Chord|`)
*   **Status**: **RESOLVED** (2026-08-17)
*   **Fix**: [NoteEditorBuider.java](file:///home/cadrian/Workspace/Dev/Macchiato/macchiato/Macchiato-gui/src/main/java/net/cadrian/macchiatogui/gui/main/NoteEditorBuider.java) now iterates over both primary positions (`getPositionCount()`) and secondary positions (`getPosition2Count()`), creating `NoteHeadItem` instances for all chord noteheads. The existing [ChordLayout](file:///home/cadrian/Workspace/Dev/Macchiato/macchiato/Macchiato-gui/src/main/java/net/cadrian/macchiatogui/gui/editor/element/ChordLayout.java) class handles horizontal voicing offsets (alternating notehead placement for seconds) and accidental collision avoidance automatically.
*   **Model Support**: [Chord.java](file:///home/cadrian/Workspace/Dev/Macchiato/macchiato/Macchiato-gui/src/main/java/net/cadrian/macchiatogui/nwc/model/Chord.java) added `getPosition2Count()` to expose the count of secondary pitches.

#### 2. Note Articulations
*   **Current Parsing**: Note decorations like Staccato, Accent, Tenuto, Marcato, etc., are successfully parsed and stored in the model (`soundingElement.addArticulation(articulation)`).
*   **The Gap**: Articulations are completely ignored during GUI translation and drawing. There is no glyph rendering logic for articulation dots, wedges, or lines in [NoteHeadItem.java](file:///home/cadrian/Workspace/Dev/Macchiato/macchiato/Macchiato-gui/src/main/java/net/cadrian/macchiatogui/gui/editor/element/NoteHeadItem.java).

#### 3. Slurs and Ties
*   **Current Parsing**: Ties (`Tie=Up/Down`) and slurs (`Slur=Up/Down`) on notes/chords are parsed into `soundingElement`.
*   **The Gap**: The GUI builder does not process these flags, and there is no bezier/curve rendering system implemented for connecting notes with ties or slurs.

### B. Completely Missing/Stubbed Features

#### 1. Lyrics System
*   **Current Parsing**: Lyrics settings (`Lyrics`) and lines (`Lyric1` through `Lyric8`) are parsed and stored in `Staff`.
*   **The Gap**: There is no layout step or text rendering mechanism in [ScoreEditor.java](file:///home/cadrian/Workspace/Dev/Macchiato/macchiato/Macchiato-gui/src/main/java/net/cadrian/macchiatogui/gui/editor/ScoreEditor.java) or [StaffEditor.java](file:///home/cadrian/Workspace/Dev/Macchiato/macchiato/Macchiato-gui/src/main/java/net/cadrian/macchiatogui/gui/editor/StaffEditor.java) to measure, align, and draw lyrics lines below staff lines.

#### 2. Dynamics & Tempo Markings
*   **Current Parsing**: `|Dynamic|`, `|DynamicVariance|`, `|Tempo|`, and `|TempoVariance|` are completely stubbed inside `NwcModelBuilder`.
*   **The Gap**: Static markings (*p*, *f*), gradual hairpins, tempo indicators (*Quarter = 120*, *Andante*), and fermatas are completely ignored and never drawn.

#### 3. Text Blocks
*   **Current Parsing**: General `|Text|` elements are stubbed.
*   **The Gap**: Floating annotations, title labels, and lyrics blocks are not visible.

---

## 3. Score Layout & Formatting Gaps

*   **Infinitely Horizontal Staves**: Currently, each staff editor renders its entire contents in a single, continuous horizontal row. Real NWC utilizes page margins and system/formatting breaks (`Boundary` elements) to break staves into multiple lines (systems) per page, similar to a physical sheet of paper.
