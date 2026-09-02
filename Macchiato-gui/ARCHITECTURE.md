# Macchiato-gui Architecture Overview

## Project Summary

Macchiato-gui is a Java-based graphical music notation editor designed to replace NoteWorthy Composer (NWC), an old closed-source Windows tool. It provides a modern, cross-platform, FOSS alternative while maintaining compatibility with the NWC file format (`.nwctxt`).

### Two Components

1. **Macchiato** (MIDI filter) - Already in production
   - Location: `Macchiato/` directory
   - Purpose: MIDI file transformations for "humanization"
   - Status: Production-ready, used extensively

2. **Macchiato-gui** (GUI Editor) - Primary development focus
   - Location: `Macchiato-gui/` directory
   - Purpose: Graphical music notation editor (NWC replacement)
   - Status: Active development

---

## Core Architecture

### Technology Stack

- **Language**: Java 21+
- **Build**: Maven
- **GUI Framework**: Swing with FlatLaf look-and-feel
- **Font**: Bravura (SMuFL-compatible music font)
- **Logging**: SLF4J

### Key Dependencies

```xml
<!-- From pom.xml -->
<dependency>
    <groupId>com.formdev</groupId>
    <artifactId>flatlaf</artifactId>
    <version>3.7.1</version>
</dependency>
<dependency>
    <groupId>com.google.code.gson</groupId>
    <artifactId>gson</artifactId>
    <version>2.13.1</version>
</dependency>
<dependency>
    <groupId>net.cadrian.macchiato</groupId>
    <artifactId>Macchiato</artifactId>
    <version>0.0.1-SNAPSHOT</version>
</dependency>
```

---

## Package Structure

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

## Data Flow

### File Loading Pipeline

```
.nwctxt file
    ↓
NwcTextParser.parse()           → NwcText (intermediate representation)
    ↓
NwcModelBuilder.build()        → Score (domain model)
    ↓
NoteEditorBuider.fillEditor()   → StaffEditor with GUI elements
    ↓
ScoreEditor.computePreferredSize() → Triggers layout computation
    ↓
ScoreLayout.solve()            → Computes positions via constraint solving
    ↓
Swing paintComponent()          → Renders to screen
```

### Constraint-Solving Layout Engine

The layout engine uses a **three-level constraint relaxation approach**:

1. **ScoreLayout.solve()** (Orchestrator)
   - Outer loop: `do { ... } while (changedIndex < nt)`
   - Coordinates between time slices
   - Lines 60-135 in ScoreLayout.java

2. **MusicalEventsConstraintsSolver** (Intra-slice constraints)
   - Solves constraints within a single time slice
   - Uses `MusicalEventsConstraintMinDistance` and `MusicalEventsConstraintSamePosition`
   - Loop: `while (musicalEventsSolver.solve())` (line 85)
   - **Known Issue**: Was causing infinite loops due to contradictory constraints
     (e.g., two BarElements at same position needing both same position AND minimum distance)
   - **Fix Applied**: Iteration cap at 200, defensive logging

3. **TimeSlicesConstraintsSolver** (Inter-slice constraints)
   - Solves constraints between different time slices
   - Uses `TimeSlicesConstraintLayout`
   - Loop: `while (timeSlicesSolver.solve())` (line 115)

4. **PositionedMusicalElementConstraintsSolver** (Per-note constraints)
   - Solves constraints for individual positioned elements
   - Called during both layout and painting
   - Loop: `while (solver.solve())` in PositionedMusicalElement.refreshLayout()

### Known Layout Issues (Historical)

1. **Infinite Loop Bug** (FIXED 2026-07-02)
   - Root cause: Two BarElements at same time position
   - Trigger: `NoteEditorBuider.fillEditor()` unconditionally added closing bar
   - Fix: Guard with `if (!bar)` before adding closing bar

2. **Beam Rendering Bug** (FIXED 2026-07-02)
   - Secondary beam overshoot by one note width
   - Fix: Track last qualifying note in run, not disqualifying note

3. **Extreme Pitch Leap Beam** (FIXED 2026-07-03)
   - Stem direction inconsistency within beam groups
   - Fix: Unified stem direction per beam group (furthest note wins)
   - Additional fix: Beam slope capping for extreme intervals

4. **Staff Height Clipping** (FIXED 2026-07-03)
   - Fixed height of `2 * zoom` clipped extreme positions
   - Fix: Use StaffProperties.BoundaryTop/BoundaryBottom

---

## Key Classes and Responsibilities

### Core GUI Classes

| Class | Responsibility | Key Methods |
|-------|---------------|-------------|
| `MacchiatoGui` | Main entry point | `main()` |
| `MainFrame` | Application window | Creates menu, toolbar, editors |
| `ScoreEditor` | Score-level Swing component | `paintComponent()`, `computePreferredSize()` |
| `StaffEditor` | Staff-level editor | Manages musical elements per staff |
| `StaffHeader` | Staff header rendering | Draws clefs, key signatures, etc. |

### Domain Model Classes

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

### Layout Engine Classes

| Class | Responsibility | Key Methods |
|-------|---------------|-------------|
| `ScoreLayout` | Orchestrates layout | `solve()`, `setSizes()` |
| `TimeSlice` | Time-based grouping | `computeMinWidth()`, `computeMaxWidth()` |
| `ConstraintNode` | Graph node | `solve()`, `addConstraint()` |
| `MusicalEventsConstraintsSolver` | Intra-slice solver | `solve()`, visitor methods |
| `TimeSlicesConstraintsSolver` | Inter-slice solver | `solve()` |
| `PositionedMusicalElementConstraintsSolver` | Per-element solver | `solve()` |

### Element Rendering Classes

| Class | Responsibility | Key Methods |
|-------|---------------|-------------|
| `PositionedMusicalElement` | Container for positioned items | `draw()`, `drawBeams()`, `drawStem()` |
| `NoteHeadItem` | Individual note head | `draw()`, `getStemPosition()` |
| `BarElement` | Bar line rendering | `draw()` |
| `ClefElement` | Clef rendering | `draw()` |
| `RestItem` | Rest rendering | `draw()` |
| `ChordLayout` | Chord note head layout | Computes positions |

### Parsing Classes

| Class | Responsibility | Key Methods |
|-------|---------------|-------------|
| `NwcTextParser` | Text parsing | `parse()`, `parseBanner()`, `parseElement()` |
| `NwcModelBuilder` | Model building | `build()`, visitor methods for each element type |
| `NwcText` | Intermediate representation | Stores parsed elements |

---

## Constraint Solving Architecture

### Problem Space

The layout engine must position musical elements such that:
1. Elements at the same time position across staves are aligned
2. Elements maintain minimum distances from each other
3. Bars, clefs, and other symbols are properly spaced
4. Beams connect notes correctly
5. Staff height accommodates all content

### Solution Approach

**Constraint Relaxation**: Iteratively apply constraints until convergence

```java
// In ScoreLayout.solve()
do {
    // Intra-slice: position elements within each time slice
    for each timeSlice:
        while (musicalEventsSolver.solve()) { ... }
    
    // Inter-slice: position time slices relative to each other
    for each timeSlice:
        while (timeSlicesSolver.solve()) { ... }
} while (anyChange)
```

### Constraint Types

1. **SamePositionConstraint**: Elements of same type across staves must align
2. **MinDistanceConstraint**: Elements on same staff must maintain minimum distance
3. **BarMinDistanceConstraint**: Bar lines need extra spacing
4. **GroupPositionConstraint**: Cross-staff alignment for groups

### Known Issues and Fixes

1. **Contradictory Constraints**
   - Two BarElements at same time position
   - SamePosition + MinDistance cannot both be satisfied
   - **Fix**: Don't add duplicate closing bar when staff already ends with bar

2. **Non-Monotone Constraints**
   - Soft constraints in multi-staff scenarios can decrease positions
   - Can cause oscillation and infinite loops
   - **Status**: Theoretical issue, not yet observed in practice

3. **No Iteration Caps**
   - Original code had unbounded while loops
   - **Fix**: Added 200-iteration caps with logging (lines 85-94, 115-124 in ScoreLayout.java)

---

## Beam Rendering Architecture

### Beam Group Detection

In `NoteEditorBuider.analyzeBeamGroups()`:
- Scans staff elements for BeamPosition (FIRST, MIDDLE, END)
- Validates beam groups (must end with END)
- Resolves stem direction per group (furthest note from middle line wins)
- Detects malformed groups (no END marker)

### Beam Drawing

In `PositionedMusicalElement.drawBeams()`:
- Primary beam: connects all notes in beam group
- Secondary beams: for 16th, 32nd notes, etc.
- Beam slope: Calculated and capped for extreme intervals
- Beam positions: Adjusted via `straightenBeamPositions()`

### Key Fixes Applied

1. **Secondary Beam Overshoot**: Used last qualifying note, not disqualifying note
2. **Stem Direction Unification**: One direction per beam group
3. **Beam Slope Capping**: Limits steepness for extreme pitch intervals
4. **Malformed Beam Handling**: Renders as individual flagged notes

---

## Staff Height Calculation

### Current Implementation

In `ScoreLayout.computeStaffHeight()`:
```java
int boundaryTop = staff.getBoundaryTop();
int boundaryBottom = staff.getBoundaryBottom();
int fallback = (int) (2 * zoom + .5);
if (boundaryTop == 0 && boundaryBottom == 0) {
    return fallback;
}
double declaredHeight = EditorUtils.getPosition(
    boundaryTop + boundaryBottom, 
    staff.getMusicFont(), 
    zoom);
return (int) Math.max(fallback, declaredHeight + .5);
```

### Source of Boundary Values

From NWC file format:
```
|StaffProperties|...|BoundaryTop:18|BoundaryBottom:10|...
```

Parsed by `NwcModelBuilder.parseStaffPropertiesElement()` into `StaffProperties`

---

## File Reading Workflow

### Startup Sequence

1. **Main Entry**: `MacchiatoGui.main()`
2. **Look and Feel**: Installs FlatLaf (Light/Dark)
3. **Context**: Creates `ApplicationContext`
4. **Main Frame**: Creates and shows `MainFrame`

### File Loading

1. User selects file via FileMenu
2. `FileActions.openFile()` called
3. Creates `NwcTextParser` for the file path
4. Calls `parser.parse()` → returns `NwcText`
5. Creates `NwcModelBuilder` and calls `build()` → returns `Score`
6. Creates `NoteEditorBuider` and calls `fillEditor()` → populates `ScoreEditor`
7. Triggers `ScoreEditor.computePreferredSize()` → layout computation
8. Layout results in preferred size being set
9. Swing repaints the component

---

## Important Code Patterns

### Visitor Pattern

Used extensively for processing musical elements:

```java
// Visitor interface
public interface VisibleElementVisitor {
    void visitNote(Note note);
    void visitChord(Chord chord);
    void visitBar(Bar bar);
    // ... etc
}

// Visitable interface
public interface VisitableElement {
    void accept(VisitableElementVisitor visitor);
}

// Implementation
public class Note implements VisitableElement {
    @Override
    public void accept(VisitableElementVisitor visitor) {
        visitor.visitNote(this);
    }
}
```

### Constraint Pattern

```java
public interface Constraint<T> {
    boolean solve();
}

public class ConstraintNode<T> {
    private T object;
    private double position;
    private List<Constraint<T>> constraints = new ArrayList<>();
    
    public boolean solve() {
        boolean result = false;
        for (Constraint<T> constraint : constraints) {
            result |= constraint.solve();
        }
        return result;
    }
}
```

---

## Known Limitations and Future Work

### Current Limitations

1. **Staff Height**: Uses declared boundaries, may need tuning
2. **Beam Rendering**: Basic implementation, may need refinement
3. **Performance**: Constraint solving can be slow for large scores
4. **Features**: Many NWC features not yet implemented

### Future Enhancements

From `notes.org`:

**UI Improvements**:
- Smoother scrolling on play
- Horizontal scroll keeping clef/key sig/time sig visible
- Option to keep note values when inserting new clef
- MIDI export fine-tuning

**Features** (impact NWC compatibility):
- Chord: mute notes individually
- Stems: straight/reverse
- Native n-uplets
- Free/small notes
- Staff size per staff
- Clusters
- More MPC (MIDI Processing Commands)
- Save device by name instead of number
- More colors (#rrggbb notation)

**Extra Features**:
- Import/export to MusicXML
- Import from MIDI

---

## Debugging Tips

### Common Issues

1. **Infinite Loop / Hang**:
   - Check ScoreLayout.solve() loops
   - Look for contradictory constraints
   - Enable debug logging for constraint solvers

2. **Layout Issues**:
   - Verify TimeSlice construction
   - Check ConstraintNode positions
   - Examine MusicalEvent positions

3. **Beam Rendering Issues**:
   - Check beam group detection in NoteEditorBuider
   - Verify stem direction resolution
   - Examine PositionedMusicalElement.drawBeams()

4. **Staff Height Issues**:
   - Check StaffProperties.BoundaryTop/BoundaryBottom
   - Verify computeStaffHeight() logic

### Logging

The project uses SLF4J. Enable debug logging for:
- `ScoreLayout` - Layout computation
- `MusicalEventsConstraintsSolver` - Constraint solving
- `NoteEditorBuider` - Editor building
- `PositionedMusicalElement` - Element rendering

### Diagnostic Mode

Temporary diagnostic logging can be added to:
- Constraint solver loops (iteration counting)
- Position changes during solving
- Beam position calculations

---

## Build and Run

### Build

```bash
# Build entire project
mvn clean install

# Build only Macchiato-gui
mvn -pl Macchiato-gui clean compile

# Run
mvn -pl Macchiato-gui exec:java -Dexec.mainClass="net.cadrian.macchiatogui.MacchiatoGui"
```

### Run Scripts

```bash
./gui.sh        # Linux/Mac script to run
./compile.sh    # Compile script
./pkg.sh        # Package script
```

---

## File Locations

| Purpose | Location |
|---------|----------|
| Source Code | `Macchiato-gui/src/main/java/` |
| Tests | `Macchiato-gui/src/test/java/` |
| Design Notes | `Macchiato-gui/design.md` |
| Project Notes | `Macchiato-gui/notes.org` |
| Build Config | `Macchiato-gui/pom.xml` |
| Parent POM | `pom.xml` |

---

## References

- **Design Notes**: `design.md` - Detailed investigation and fix history
- **Project Objectives**: `notes.org` - Main objectives and improvement ideas
- **NWC Format**: NoteWorthy Composer file format documentation
- **SMuFL**: Standard Music Font Layout specification

---

*Last updated: 2026-08-16*
*Generated by: Mistral Vibe*
