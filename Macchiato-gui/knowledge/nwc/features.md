---
type: NWC Reference
title: "NoteWorthy Composer — Feature Inventory"
description: "This file catalogs NWC features by category, derived from the official version history and product pages. "
---


This file catalogs NWC features by category, derived from the official version history and product pages. It serves as a compatibility checklist for Macchiato-gui.

---

# 1. Notation Elements

## Notes & Rests
- Whole, half, quarter, eighth, sixteenth, thirty-second, sixty-fourth notes
- Dotted notes (single and double dots)
- Grace notes (small, slurred, stem direction defaults to up)
- Stem direction control (up/down/auto)
- Notehead shapes: standard, X (percussion), diamond (harmonics), blank
- Split-stem chords
- User control over note stems
- Ties and slurs (with direction control: up/down)
- Beam groups (configurable, can extend across rests)
- Tuplets (triplets, etc.)
- Multi-measure rests
- RestChords (chords composed of a note + smaller rest)
- Muted notes
- Hidden notes/items (shown in editor in active/inactive colors)

## Accidentals
- Sharp, flat, natural
- Double sharps and double flats
- Courtesy accidentals (v2.75a)
- Hidden accidentals for tied notes across bar lines (implicit pitch on tied continuations; explicit accidentals are still allowed and displayed)

## Articulations & Expressions
- Staccato, accent, tenuto, marcato, staccatissimo
- Fermata (inverted automatically when below staff center)
- Breath mark
- Caesura (in tempo variance)
- Crescendo / decrescendo (hairpins and text)
- Dynamics: p, f, mf, etc.
- Tempo marks with beat values (eighth, quarter, half, dotted)
- Tempo variance: rit., accel., fermata, caesura
- Custom text expressions (font, size, style, color, scale, placement)
- Text with "Preserve Width" option (controls whether item occupies staff width)
- Anchor symbols for non-width expressions
- Lyricist field (separate from Author/Composer)

## Chords
- Notes aligned vertically, played simultaneously
- Chord member selector (quick key "h" for popular combinations)
- Secondary chord positions
- Notehead alignment for split-stem chords
- Accidental placement redesigned for standard guidelines

---

# 2. Staff & System Features

## Staff Properties
- Staff name and abbreviated label
- Number of staff lines (not locked to 5)
- Upper and lower boundaries (adds space above/below)
- Boundary Change / Boundary Collapse / Boundary Change Staff Gap (for page breaks, coda sections)
- Force system break (bar line decorated option)
- Staff line color
- Custom staff size / print size
- Bar line style at staff end (repeat, double, section close, etc.)

## Staff Connections & Groups
- Orchestral bracket (group staves)
- Grand Staff brace
- Connected bars across staves
- Layer with Next Staff (true multi-voice / layered staves)
- System separator mark in page setup

## Clefs & Key/Time Signatures
- Treble, Bass, Alto, Tenor clefs
- Percussion clef
- Clef octave shifts
- Common time and alla breve (cut time)
- Key signatures with automatic accidentals
- Transpose function (preserves note intervals, optional key signature update)
- Audit accidentals / audit enharmonic spelling tools

---

# 3. Bar Lines & Repeats

- Standard, double, section close, ending bar styles
- Transparent bar line style
- Repeat signs (start, end)
- Special endings (start, continue, close configurations)
- Special ending bracket height and offset options
- Bar line audit (aligns bars at measure boundaries)
- Bar number panel (shows measure numbers in editor)
- Force system break on bar lines
- Bar lines can be excluded from built-in measure counter

---

# 4. Lyrics

- Up to 8 lyric lines per staff
- Syllable spacing controls
- Standardized lyric syllable alignment option
- Optional underscore-to-space translation
- Vertical staff sizing controls for lyrics
- Full control over which notes attach to lyric syllables

---

# 5. MIDI & Playback

- Playback via computer sound card or external MIDI setup
- MIDI keyboard input (real-time and step-time recording)
- MIDI echo (external keyboard can use computer soundcard)
- Import/Export Standard MIDI Files (Type 0 and Type 1)
- Karaoke (*.kar) file lyric import
- Multi-point Controller (MPC) — volume, pitch bend, sweep, etc.
- Pitch Bend Range support (instrument specification)
- Empty time offsets in MPC (for resetting sweeps)
- Staff vs MIDI channel mapping
- Mute individual notes and staves
- Staff muting no longer disables tempo/controller changes
- Tempo variance handling for adjacent grace notes
- Play/record indicator
- Note chase (follows notes as they play, can be disabled)
- Start point configuration for playback
- Direct MIDI keyboard playback
- Export to *.mid with lyrics embedded

---

# 6. User Tools, Scripting & Plugins

- **Lua user tool scripting** (v2.51+)
- Built-in user tools: Retrograde, Show Note Names
- Object Plugin API (v2.75+) — custom objects with drawing API
- Marker object for controlling articulation, slur, triplet rendering
- User Tools can access entire file or current selection
- Clipboard text representation accessible to user tools
- PCRE expressions in Find and Filtered Properties
- Character map utility for text expressions

---

# 7. Editor & UI Features

## Navigation & Editing
- Arrow keys, Page Up/Down, Home/End for navigation
- Ctrl+Shift+Up/Down moves notes up/down on staff
- Ctrl+Enter adds chord members
- Ctrl+Backspace removes chord members
- Alt+Enter edits selected item properties
- Right-click on notehead for Tie, Color, Accidentals, Noteheads
- Ctrl+right-click shows crosshairs for precise selection
- Find (Ctrl+F) and Find Next (F3) / Previous (Shift+F3)
- Filtered Properties (Ctrl+F3) for bulk editing
- Select whole staff (Home, Shift+End)
- Persistent selection when changing active staff

## Display & Printing
- Zoom in/out (down to 2 pixels)
- Print Preview with zoom
- Print whole score or selected staves
- Page setup: margins, fonts, system separator, justification options
- Staff labels optionally shown in editor
- Color highlighting and printing (7+ highlight colors)
- Active staff boundary lines in edit mode
- Cross hair for finding insertion point
- Viewer Mode (in-place editing of printed view)
- Layering tool for combining visible staves
- On-screen piano toolbar
- Bar Number Panel in editor
- Position indicator with leger lines in active staff frame
- Multiple document selector in status bar
- File changed indicator in title bar

## Toolbars
- Customizable toolbars
- Notes toolbar with full accidental and duration palette
- Fast insert toolbar for dynamics, fermatas, etc.
- Individual magnification for toolbars
- User-customized command images in toolbars

---

# 8. File Management

- Native formats: *.nwc (binary/compressed), *.nwctxt (text)
- Clipboard operations use nwctxt format (v2.75+)
- Full "round trip" support for *.nwctxt files
- Automatic save/recovery mechanism
- BAK file support (optional)
- Backup mechanism for handling .bak files during save
- Open as "read-only"
- File history (last used songs)
- Templates (General, Custom, Rhythm tabs in File→New)
- Command-line converter: nwc-conv.exe

---

*Source: noteworthycomposer.com/history.htm, info pages, FAQ*
