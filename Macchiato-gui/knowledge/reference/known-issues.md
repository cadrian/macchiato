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
5. **Lua scripting parity**: LuaJ 3.0.1 is a Lua 5.2-compatible JVM engine, not
   NWC's embedded Lua; bytecode/string/metatable edge cases can differ. Scripts
   run in a sandbox without FS/JVM/process access and are bounded by
   `PluginTimeoutMs` (default 1000 ms); timed-out object rendering falls back to
   the placeholder/no-width path.
6. **Plugin fonts and geometry**: NWC symbol fonts (`NWC2STDA`) are not loaded
   or redistributed. NWC-compatible plugins get a bundled Bravura SMuFL
   translation subset (`NwcSymbolMap`); arbitrary Windows typefaces depend on
   AWT availability. Plugin geometry is approximated to NWC conventions, not
   pixel-identical.
7. **Plugin/user-tool discovery**: Windows and Wine NWC `UserPlugins` folders
   are auto-detected; the Options > Folders UI edits one manual folder even
   though the option stores a list. `.dl`/`.bak` files are ignored. Disabled or
   missing plugins preserve score objects verbatim but do not execute; changing
   flags in Tools > Manage Objects requires reopening/rebuilding an editor to
   drop cached widths/draws.
8. **User tool safety**: Output that changes/adds unknown tags, fields, or
   nested `Opts` keys is rejected and the offending plugin/tool is persistently
   disabled; unchanged unknown data survives round-trip. Console tools run with
   a 30-second timeout and follow the stdin/stdout/stderr exit-code protocol
   (0/1/99).
9. **Optional Macchiato DSL bridge**: not part of NWC parity; any Macchiato
   MIDI-DSL interoperability bridge is future follow-up work.
10. **Binary `.nwc` and MIDI import/export**: out of scope for the scripting
    layer; `.nwctxt` and `.mgz` are the supported score formats.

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

5. **Lua Plugin / User Tool Issues**:
   - Check Tools > Manage Objects for `Enabled` and `NWC 2.75a compatible`
     flags and the API audit status; inspect the plugin/user-tool folder in
     Options > Folders and auto-discovered Windows/Wine paths.
   - Enable debug logging for `net.cadrian.macchiatogui.script` (plugin load,
     event, timeout, and bridge warnings) and `Plugin*` failures.
   - Rebuild/reopen the editor after changing Manage Objects flags; user-tool
     unknown-field rejections also persist `Enabled=false` for that tool.
   - See `nwc/scripting.md` for supported hooks, sandbox/timeout behavior,
     console protocol, fixtures, and NWC differences.

## Logging

The project uses SLF4J. Enable debug logging for:
- `ScoreLayout` - Layout computation
- `MusicalEventsConstraintsSolver` - Constraint solving
- `NoteEditorBuider` - Editor building
- `PositionedMusicalElement` - Element rendering
- `net.cadrian.macchiatogui.script` / `script.plugin` / `script.tool` - Lua runtime, plugin events, timeouts, user tools

## Diagnostic Mode

Temporary diagnostic logging can be added to:
- Constraint solver loops (iteration counting)
- Position changes during solving
- Beam position calculations

---

