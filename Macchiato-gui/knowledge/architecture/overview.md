---
type: Architecture
title: "Macchiato-gui — Architecture Overview"
description: "Macchiato-gui is a Java-based graphical music notation editor designed to replace NoteWorthy Composer (NWC), an old closed-source Windows tool. "
---

# Project Summary

Macchiato-gui is a Java-based graphical music notation editor designed to replace NoteWorthy Composer (NWC), an old closed-source Windows tool. It provides a modern, cross-platform, FOSS alternative while maintaining compatibility with the NWC file format (`.nwctxt`).

## Two Components

1. **Macchiato** (MIDI filter) - Already in production
   - Location: `Macchiato/` directory
   - Purpose: MIDI file transformations for "humanization"
   - Status: Production-ready, used extensively

2. **Macchiato-gui** (GUI Editor) - Primary development focus
   - Location: `Macchiato-gui/` directory
   - Purpose: Graphical music notation editor (NWC replacement)
   - Status: Active development

---

# Core Architecture

## Technology Stack

- **Language**: Java 21+
- **Build**: Maven
- **GUI Framework**: Swing with FlatLaf look-and-feel
- **Font**: Bravura (SMuFL-compatible music font)
- **Logging**: SLF4J

## Key Dependencies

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

# Data Flow

## File Loading Pipeline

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

## Constraint-Solving Layout Engine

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

## Known Layout Issues (Historical)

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

