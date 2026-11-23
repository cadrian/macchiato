---
type: Reference
title: "Macchiato-gui — Known Issues"
description: "Known limitations, debugging tips, and future work for Macchiato-gui."
---

# Known Limitations and Future Work

## Current Limitations

1. **Staff Height**: Uses declared boundaries, may need tuning
2. **Beam Rendering**: Basic implementation, may need refinement
3. **Performance**: Constraint solving can be slow for large scores
4. **Features**: Many NWC features not yet implemented

## Future Enhancements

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


# Debugging Tips

## Common Issues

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

## Logging

The project uses SLF4J. Enable debug logging for:
- `ScoreLayout` - Layout computation
- `MusicalEventsConstraintsSolver` - Constraint solving
- `NoteEditorBuider` - Editor building
- `PositionedMusicalElement` - Element rendering

## Diagnostic Mode

Temporary diagnostic logging can be added to:
- Constraint solver loops (iteration counting)
- Position changes during solving
- Beam position calculations

---

