---
type: Architecture
title: "Macchiato-gui — Package Map"
description: "Package tree and key classes of Macchiato-gui."
---

# Package Structure

```
Macchiato-gui/src/main/java/net/cadrian/macchiatogui/
├── MacchiatoGui.java                    # Main entry point
├── context/                            # Application context and global state
│   ├── ApplicationContext.java        # Central context holder
│   ├── ApplicationOptions.java        # Application preferences
│   ├── Glyph.java                      # Glyph interface
│   ├── GlyphImpl.java                  # Glyph implementation
│   ├── KeyActions.java                 # Keyboard action interface
│   ├── MusicFont.java                  # Music font management
│   └── NoopGuiActions.java            # No-op actions implementation
│
├── gui/                                # GUI components
│   ├── editor/                         # Core editor components
│   │   ├── constraint/                 # Constraint-solving layout engine
│   │   │   ├── Constraint.java         # Base constraint interface
│   │   │   ├── ConstraintNode.java     # Node in constraint graph
│   │   │   ├── ConstraintsSolver.java  # Base solver interface
│   │   │   ├── MusicalEventsConstraintsSolver.java  # Solves intra-slice constraints
│   │   │   ├── MusicalEventsConstraintMinDistance.java
│   │   │   ├── MusicalEventsConstraintSamePosition.java
│   │   │   ├── MusicalEventsConstraintBarMinDistance.java
│   │   │   ├── MusicalEventsConstraintGroupPosition.java
│   │   │   ├── PositionedMusicalElementConstraintsSolver.java
│   │   │   ├── TimeSlicesConstraintLayout.java
│   │   │   └── TimeSlicesConstraintsSolver.java
│   │   │
│   │   ├── element/                    # Musical element rendering
│   │   │   ├── AbstractMusicalElement.java
│   │   │   ├── AbstractPositionedMusicalItem.java
│   │   │   ├── AbstractTimedMusicalElement.java
│   │   │   ├── AbstractTimelessMusicalElement.java
│   │   │   ├── BarElement.java
│   │   │   ├── ChordLayout.java
│   │   │   ├── ClefElement.java
│   │   │   ├── KeySignatureElement.java
│   │   │   ├── MultiBarRestEndElement.java
│   │   │   ├── MultiBarRestStartElement.java
│   │   │   ├── MusicalElementsGroup.java
│   │   │   ├── NoteHeadItem.java       # Individual note head rendering
│   │   │   ├── PositionedMusicalElement.java  # Container for positioned elements
│   │   │   ├── PositionedMusicalItem.java
│   │   │   ├── PositionedMusicalItemVisitor.java
│   │   │   ├── RestItem.java
│   │   │   └── TimeSignatureElement.java
│   │   │
│   │   ├── layout/                     # Layout computation
│   │   │   ├── ScoreLayout.java        # Main layout orchestrator
│   │   │   └── TimeSlice.java          # Time-based slice of music
│   │   │
│   │   ├── MusicalElement.java         # Base interface for musical elements
│   │   ├── MusicalEvent.java            # Base interface for musical events
│   │   ├── MusicalEventVisitor.java     # Visitor pattern for musical events
│   │   ├── ScoreDrawContext.java        # Drawing context
│   │   ├── ScoreEditor.java             # Main score editor component (Swing)
│   │   ├── StaffEditor.java             # Staff-level editor
│   │   └── StaffHeader.java            # Staff header component
│   │
│   ├── main/                           # Main window and frames
│   │   ├── ButtonTabComponent.java
│   │   ├── MainFrame.java              # Main application window
│   │   ├── NoteEditorBuider.java        # Builds editor from parsed NWC model
│   │   └── ThemeColor.java
│   │
│   └── menu/                           # Menu bar and actions
│       ├── EditActions.java
│       ├── EditMenu.java
│       ├── FileActions.java
│       ├── FileMenu.java
│       ├── HelpActions.java
│       ├── HelpMenu.java
│       ├── InsertActions.java
│       ├── InsertMenu.java
│       ├── MainMenuBar.java
│       ├── NotesActions.java
│       ├── NotesMenu.java
│       ├── StaffActions.java
│       ├── StaffMenu.java
│       ├── ToolBarActions.java
│       ├── ToolsActions.java
│       ├── ToolsMenu.java
│       ├── ViewActions.java
│       ├── ViewMenu.java
│       └── WindowMenu.java
│
│   └── options/                        # Options dialogs
│       ├── AbstractOptionsPanel.java
│       ├── ColorOptionsPanel.java
│       ├── EditorOptionsPanel.java
│       ├── FileOptionsPanel.java
│       ├── FoldersOptionsPanel.java
│       ├── ImportOptionsPanel.java
│       ├── MidiOptionsPanel.java
│       ├── OptionsDialog.java
│       └── RecordOptionsPanel.java
│
└── nwc/                                # NWC file format support
    ├── model/                          # Domain model (parsed NWC structure)
    │   ├── Accidental.java
    │   ├── Articulation.java
    │   ├── Bar.java
    │   ├── BarNumbers.java
    │   ├── BarStyle.java
    │   ├── BeamPosition.java
    │   ├── Chord.java
    │   ├── Clef.java
    │   ├── ClefOctaveShift.java
    │   ├── ClefType.java
    │   ├── Duration.java
    │   ├── Dynamics.java
    │   ├── Editor.java
    │   ├── EndingBar.java
    │   ├── Font.java
    │   ├── Fonts.java
    │   ├── HairPin.java
    │   ├── KeySignature.java
    │   ├── Lyrics.java
    │   ├── LyricsAlignment.java
    │   ├── LyricsPlacement.java
    │   ├── Margins.java
    │   ├── MultiRestBar.java
    │   ├── Note.java
    │   ├── NoteDuration.java
    │   ├── PageSetup.java
    │   ├── Rest.java
    │   ├── Score.java
    │   ├── ScoreProperties.java
    │   ├── SoundingElement.java
    │   ├── Staff.java
    │   ├── StaffInstrument.java
    │   ├── StaffLabels.java
    │   ├── StaffProperties.java
    │   ├── StemDirection.java
    │   ├── TimeSig.java
    │   ├── TimeSignature.java
    │   ├── Tonic.java
    │   ├── TupletPosition.java
    │   ├── VisibleElement.java
    │   ├── VisibleElementVisitor.java
    │   └── VisibleElement.java (duplicate?)
    │
    └── parser/                         # NWC file parsing
        ├── NwcModelBuilder.java        # Builds domain model from parsed tokens
        ├── NwcTextParser.java           # Parses NWC text format
        └── NwcText.java                 # Intermediate representation
```

---

# Key Classes and Responsibilities

## Core GUI Classes

| Class | Responsibility | Key Methods |
|-------|---------------|-------------|
| `MacchiatoGui` | Main entry point | `main()` |
| `MainFrame` | Application window | Creates menu, toolbar, editors |
| `ScoreEditor` | Score-level Swing component | `paintComponent()`, `computePreferredSize()` |
| `StaffEditor` | Staff-level editor | Manages musical elements per staff |
| `StaffHeader` | Staff header rendering | Draws clefs, key signatures, etc. |

## Domain Model Classes

| Class | Responsibility | Key Fields |
|-------|---------------|------------|
| `Score` | Complete musical score | List of Staff objects |
| `Staff` | Single staff | List of VisibleElement, StaffProperties |
| `Note` | Single note | Duration, Position, Accidental, StemDirection |
| `Chord` | Multiple notes | List of Note positions |
| `Bar` | Bar line | BarStyle, EndingBar type |
| `Rest` | Rest symbol | Duration |
| `Clef` | Clef | ClefType, ClefOctaveShift |
| `TimeSignature` | Time signature | Numerator, Denominator |
| `KeySignature` | Key signature | Tonic, accidental count |

## Layout Engine Classes

| Class | Responsibility | Key Methods |
|-------|---------------|-------------|
| `ScoreLayout` | Orchestrates layout | `solve()`, `setSizes()` |
| `TimeSlice` | Time-based grouping | `computeMinWidth()`, `computeMaxWidth()` |
| `ConstraintNode` | Graph node | `solve()`, `addConstraint()` |
| `MusicalEventsConstraintsSolver` | Intra-slice solver | `solve()`, visitor methods |
| `TimeSlicesConstraintsSolver` | Inter-slice solver | `solve()` |
| `PositionedMusicalElementConstraintsSolver` | Per-element solver | `solve()` |

## Element Rendering Classes

| Class | Responsibility | Key Methods |
|-------|---------------|-------------|
| `PositionedMusicalElement` | Container for positioned items | `draw()`, `drawBeams()`, `drawStem()` |
| `NoteHeadItem` | Individual note head | `draw()`, `getStemPosition()` |
| `BarElement` | Bar line rendering | `draw()` |
| `ClefElement` | Clef rendering | `draw()` |
| `RestItem` | Rest rendering | `draw()` |
| `ChordLayout` | Chord note head layout | Computes positions |

## Parsing Classes

| Class | Responsibility | Key Methods |
|-------|---------------|-------------|
| `NwcTextParser` | Text parsing | `parse()`, `parseBanner()`, `parseElement()` |
| `NwcModelBuilder` | Model building | `build()`, visitor methods for each element type |
| `NwcText` | Intermediate representation | Stores parsed elements |

---



## Instrument library (`nwc.instrument`)
- `InstrumentDefinition` — immutable predefined instrument entry.
- `NwcitreeParser` — recursive-descent `.nwcitree` parser (`ParserBuffer`/`Position`/`ParserException`).
- `InstrumentLibrary` — loads the active `.nwcitree` (bundled General MIDI fallback) exposed via `ApplicationContext.getInstrumentLibrary()`.
