---
type: Architecture
title: "Macchiato-gui — Rendering Pipeline"
description: "In NoteEditorBuider.analyzeBeamGroups():"
---

# Beam Rendering Architecture

## Beam Group Detection

In `NoteEditorBuider.analyzeBeamGroups()`:
- Scans staff elements for BeamPosition (FIRST, MIDDLE, END)
- Validates beam groups (must end with END)
- Resolves stem direction per group (furthest note from middle line wins)
- Detects malformed groups (no END marker)

## Beam Drawing

In `PositionedMusicalElement.drawBeams()`:
- Primary beam: connects all notes in beam group
- Secondary beams: for 16th, 32nd notes, etc.
- Beam slope: Calculated and capped for extreme intervals
- Beam positions: Adjusted via `straightenBeamPositions()`

```mermaid
flowchart TD
    A["NoteEditorBuider.analyzeBeamGroups()"] --> B["resolve stem direction"]
    B --> C{"group valid?"}
    C -->|valid| D["PositionedMusicalElement.drawBeams()"]
    C -->|invalid| E["render as flagged notes"]
    D --> F["primary beam"]
    F --> G["secondary beams"]
    G --> H["slope capping"]
```

## Key Fixes Applied

1. **Secondary Beam Overshoot**: Used last qualifying note, not disqualifying note
2. **Stem Direction Unification**: One direction per beam group
3. **Beam Slope Capping**: Limits steepness for extreme pitch intervals
4. **Malformed Beam Handling**: Renders as individual flagged notes

---

