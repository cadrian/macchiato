---
type: Context
title: "Macchiato-gui — Roadmap & Backlog"
description: "Macchiato-gui roadmap and backlog: current WIP, planned improvements, and backlog items."
---


# WIP: Next Steps

- [X] Used devices: should not be ordered — because the device index is used for playback
- [-] Staff groupings and labels
  - [X] Staff name
  - [X] Staff abbrev.
  - [X] Staff group => useful only to show/hide staves (later)
  - [X] System connections to Next Staff
    - [X] Orchestral Bracket
    - [X] Grand Staff Brace
    - [X] Bars Connected
    - [X] Layer with Next Staff (=> already done)
  - [ ] Layered Lower Voice Dot Placement (what is that??)
- [ ] MPC
- [ ] Staff lines (currently hard-coded to 5)
- [X] Headers
  - [X] Top header (measure numbers) should always be visible (never scrolled out)
  - [X] Staff header. NWC only shows the name or abbrev. — should we keep the connections too?
- [-] Edit mode
  - [X] Cursor movements
  - [X] Add note
  - [X] Remove note
  - [X] Add chord
  - [X] Remove chord
  - [ ] Save
  - [ ] Add staff
  - [ ] Remove staff
  - [ ] Select notes
  - [ ] Read-only if the file cannot be written to
- [X] REFACTOR the actions system to match Swing's way

# Improvement Ideas

## UI

These should not impact NWC compatibility:

- Smoother scrolling on play
- Horizontal scroll: keep clef/key sig/time sig visible on the left side (with a better display than MuseScore which partially hides running notes)
  - **DONE**
- When inserting a new clef, option to keep the true value of the notes that follow the insertion point (until the next clef, of course)
- MIDI export fine-tuning: note length with/without extra info such as point, legato, accent, etc.
- Obviously native ability to use a Macchiato file for extra MIDI tuning

## Features

These will impact the file format, hindering NWC compatibility:

- Option to disallow improvements not understood by NWC (for compatibility)
- Chord: mute notes one by one
- Stems: straight/reverse (to help compose chords on several staves)
- Native n-uplets
- Free/small notes
- Staff size per staff
- Clusters
- More MPC
- Save Device by name instead of by number in the options list (allows reordering devices without modifying old scores)
- More colors (keep the default values: Default, Highlightx — but allow the standard `#rrggbb` notation too)

## Extra Features

- Import/export to a standard file format such as MusicXML
- Video sync

# Agent Scrapbook

Plan for edit cursor movements: currently the score moves when the cursor gets out of screen. That's annoying when editing big scores. I'd like the score to jump earlier: jump when reaching the last third of the screen, and in that case, position the cursor so that it is at the first third of the screen (and mirror the rules when moving the cursor backwards).

Insert/remove time should not depend on if the event happens at the beginning or the end of the score. Consider doing only the minimal work; layout the "visible" part for only the modified staff, then defer the rest to a threaded worker?
