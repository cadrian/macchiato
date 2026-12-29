---
type: NWC Reference
title: "NoteWorthy Composer — Full Keyboard Keymap"
description: "NWC is built around keyboard-centric editing. "
---


NWC is built around keyboard-centric editing. Most operations are faster via keyboard than mouse. This document is compiled from the official FAQ, help pages, and product documentation.

> **Note**: The canonical reference is the *Keyboard Guide* PDF (257 KB) included with NWC. This page reconstructs as much as possible from the web-scraped FAQ and help content. Some shortcuts may be incomplete or missing.

---

# Note Entry (The Core Loop)

These are the shortcuts you use hundreds of times per score.

| Key | Action |
|---|---|
| `0` / `3` | Quarter note duration |
| `1` | Whole note duration |
| `2` | Half note duration |
| `4` | Eighth note duration |
| `5` | Sixteenth note duration |
| `6` | Thirty-second note duration |
| `7` | Natural accidental (toggle off on repeat for a matching selection) |
| `8` | Flat accidental (toggle off on repeat for a matching selection) |
| `9` | Sharp accidental (toggle off on repeat for a matching selection) |
| `+` (Shift+= / keypad +) | Augment selected durations one step longer (or next-entry duration) |
| `-` (keypad -) | Diminish selected durations one step shorter (or next-entry duration) |

> **Macchiato-gui note:** numeric keys are mapped to the duration/accidental
toolbar buttons using the table above. With no selection they update the
next-entry defaults; with a uniform selection they edit the selected
durations/accidentals (`0`–`6` require uniform durations, `7`–`9` require
uniform accidentals, otherwise no-op). Sixty-fourth duration remains available
from the toolbar but has no numeric key.
| `.` (period) | Add/remove dot from current note/rest |
| `Space` | Enter rest of current duration directly (no dialog), cursor after |
| `↑` / `↓` | Move cursor up/down by staff position (pitch) |
| `Ctrl+↑` / `Ctrl+↓` | Move cursor up/down one octave |
| `←` / `→` | Move cursor left/right |

## Chord Entry

| Key | Action |
|---|---|
| `Ctrl+Enter` | Add chord member at current pitch (notes aligned vertically) |
| `Ctrl+Backspace` | Remove the note to the left (chord member or single note) |
| `h` | Chord selector — pick popular chord combinations from a popup |

## Articulations & Marks

| Key | Action |
|---|---|
| `;` (semicolon) | Slur |
| `/` (slash) | Tie |
| `,` (comma) | Staccato |
| `!` (exclamation mark) | Accent |
| `Ctrl+B` | Beam selected notes (requires selection of ≥2 flagged notes) |
| `Ctrl+T` | Tuplet (2 selected normal notes/rests -> 2-on-3 duplet; 3 -> 3-on-2 triplet) |

---

# Selection Keys

Many NWC commands require a **selection** (highlighted items) before they activate. This is the foundation of the editing model.

| Key | Action |
|---|---|
| `Shift+→` | Select item to the right of the cursor |
| `Shift+←` | Select item to the left of the cursor |
| `Shift+End` | Select from cursor to end of staff |
| `Shift+Home` | Select from cursor to start of staff |
| `Ctrl+Shift+→` | **Select entire measure(s) to the right** |
| `Ctrl+Shift+←` | **Select entire measure(s) to the left** |

> **Rule of thumb**: Place the insertion point just to the left of the first item you want to select, then `Shift+→` to highlight individual items. Add `Ctrl` (`Ctrl+Shift+→`) to snap the selection to the full measure boundary.

## Selection-dependent commands

These only work once something is selected:

- **Beam** (`Ctrl+B`) — needs ≥2 flagged (eighth or shorter) notes
- **Tuplet** (`Ctrl+T`) — 2 selected equal normal notes/rests -> 2-on-3 duplet, 3 -> 3-on-2 triplet; grace notes skipped
- **Cut** (`Ctrl+X`), **Copy** (`Ctrl+C`) — any selection
- **Properties** (`Alt+Enter`) — single item
- **Slur** (`;`) / **Tie** (`/`) — select the notes to apply/toggle on the selection; without a selection they arm the next-note slur/tie mode

---

# Navigation

| Key | Action |
|---|---|
| `←` / `→` | Move cursor left/right |
| `↑` / `↓` | Move cursor up/down (pitch) |
| `Ctrl+↑` / `Ctrl+↓` | Move cursor up/down one octave |
| `Shift+↑` / `Shift+↓` | Toggle upward/downward stem (beam) direction on selection, or global insert state |
| `Page Up` / `Page Down` | Previous staff / Next staff |
| `Home` | Jump to start of staff |
| `End` | Jump to end of staff |

| Key | Action |
|---|---|
| `Ctrl+Shift+↑` | Move selected note(s) up one staff position |
| `Ctrl+Shift+↓` | Move selected note(s) down one staff position |

---

# Staff & Score Operations

| Key | Action |
|---|---|
| `Ctrl+A` | New staff |
| `Ctrl+D` | Delete active staff |
| `F2` | Staff Properties (active staff) |
| `F9` | Refresh Score (redraw, update key signature display) |
| `K` | Insert Key Signature |
| `Ctrl+Shift+Page Up` | Move staff up in score order |
| `Ctrl+Shift+Page Down` | Move staff down in score order |

---

# File Operations

| Key | Action |
|---|---|
| `Ctrl+N` | New file (from template) |
| `Ctrl+O` | Open file |
| `Ctrl+S` | Save |
| `Ctrl+Shift+S` | Save As |
| `Ctrl+P` | Print |
| `Ctrl+I` | File Info (title, author, copyright) |

---

# Edit Operations

| Key | Action |
|---|---|
| `Ctrl+Z` | Undo |
| `Ctrl+Y` | Redo |
| `Ctrl+X` | Cut (requires selection) |
| `Ctrl+C` | Copy |
| `Ctrl+V` | Paste |
| `Delete` | Delete selected item / focus item |
| `Backspace` | Delete item to the left |
| `Alt+Enter` | Edit properties of selected item (universal) |
| `Ctrl+F` | Find |
| `F3` | Find Next |
| `Shift+F3` | Find Previous |
| `Ctrl+F3` | Filtered Properties (bulk edit matching items) |

---

# Lyrics

| Key | Action |
|---|---|
| `Ctrl+L` | Open Lyric Editor for active staff |
| `Ctrl+Shift+←/→` | Select lyrics in the lyric editor |
| `Ctrl+C` / `Ctrl+X` / `Ctrl+V` | Copy / Cut / Paste lyrics within editor |

---

# Playback

| Key | Action |
|---|---|
| `F5` | Play / Pause (all staves) |
| `Shift+F5` | Play active staff only |
| `F6` | Stop playback |
| `Esc` | Stop playback (alternative) |
| `M` | Mute List (quick mute/unmute staves) |

---

# Recording

| Key | Action |
|---|---|
| `F4` | Start recording (from MIDI keyboard) |
| `F6` | Stop recording |

---

# View & Display

| Key | Action |
|---|---|
| `F11` | Toggle Viewer Mode (in-place editing of printed view) |
| `Ctrl++` / `Ctrl+-` | Zoom in / out (`+`/`-` augment/diminish note durations) |
| `Shift+F5` | Play active staff only (also a view mode toggle context) |

---

# Menu Quick Keys

NWC menus use underlined letters. Press `Alt` + underlined letter to open a menu, then the underlined letter of the command.

| Example | Sequence | Result |
|---|---|---|
| File → Print Preview | `Alt+F`, then `V` | Open Print Preview |
| Staff → New Staff | `Alt+S`, then `N` | New staff |
| Tools → Options | `Alt+T`, then `O` | Options dialog |

---

# Dialog / Property Box Navigation

When inside a tabbed dialog (e.g., Staff Properties, Tools→Options):

| Key | Action |
|---|---|
| `Ctrl+Page Down` | Next tab |
| `Ctrl+Page Up` | Previous tab |
| `Ctrl+Tab` | Next tab (alternative) |
| `Ctrl+Shift+Tab` | Previous tab (alternative) |
| `Alt+Home` | Jump to first tab |

---

# Mouse Shortcuts

| Gesture | Action |
|---|---|
| Left click | Set cursor position / select item |
| Left drag | Select range |
| Right click (on staff) | Context menu: Note, Rest, Chord Member, Bar Line, MIDI Control, Notation, Staff Properties |
| Right click (on selected item) | Item-specific context menu |
| Right click (on note toolbar) | Change toolbar orientation |
| Ctrl + right click | Show crosshairs for precise selection |
| Wheel | Vertical scroll |

---

# Selection Rules (See also "Selection Keys" above)

A quick reminder of which commands are gated by selection:

- **Beam** (`Ctrl+B`): Requires ≥2 flagged notes selected
- **Tuplet** (`Ctrl+T`): Requires 2 or 3 equal-duration normal notes/rests (2-on-3 duplet / 3-on-2 triplet)
- **Cut** (`Ctrl+X`): Requires selection
- **Properties** (`Alt+Enter`): Requires selecting a single item first
- **Slur** (`;`) / **Tie** (`/`): Select notes first, then apply

## Selecting with keyboard only:

1. Place insertion point to the left of the item
2. Hold `Shift` and press `→` to highlight it
3. Hold `Ctrl` too (`Ctrl+Shift+→`) to select the entire measure
4. `Shift+End` selects to end of staff; `Shift+Home` selects to start

---

# Context-Specific Shortcuts

## When a note is selected:

| Key | Action |
|---|---|
| `Alt+Enter` | Note Properties dialog (spacing, mute, color, tie/slur direction, etc.) |
| Right click notehead | Tie, Color, Accidentals, Noteheads |
| `Ctrl+Shift+↑/↓` | Move pitch up/down |

## When text/expression is inserted (no Preserve Width):

The item has **no width** on the staff. An **anchor** (or custom pointer) appears to the left.

| Key | Action |
|---|---|
| `Delete` | Delete anchor (removes the text/expression underneath) |
| `Ctrl+C` | Copy anchor |
| `Alt+Enter` | Edit the text/expression via its anchor |

## When text/expression IS Preserve Width:

The text itself is the focus (no anchor needed).

---

# Derived / Inferred Shortcuts

These are not explicitly confirmed in scraped FAQ content but are implied by the NWC interface or Macchiato-gui action system:

| Key | Inferred Action |
|---|---|
| `7` | Flat accidental |
| `8` | Natural accidental |
| `9` | Sharp accidental |
| `Ctrl++` / `Ctrl+-` | Zoom in / out by NWC level |
| `Ctrl+mouse wheel` | Zoom in/out at pointer |
| `Ctrl+0` | Zoom reset |

---

# Macchiato-gui Parity Status

| NWC Shortcut | Macchiato Status |
|---|---|
| Numeric keys `0`–`9` (durations/accidentals) | ✅ Implemented; selection-aware |
| Arrow keys (navigation) | ✅ Implemented |
| `Shift+←/→` (select element) | ✅ Implemented |
| `Ctrl+Shift+←/→` (select measure) | ✅ Implemented |
| `Shift+Home` / `Shift+End` (select to start/end) | ✅ Implemented |
| `Page Up` / `Page Down` (staff nav, selection preserved) | ✅ Implemented |
| `Ctrl+Enter` / `Ctrl+Backspace` | ✅ Implemented |
| `F5` / `F6` / `Esc` | ✅ Implemented |
| `F11` (Viewer Mode) | ✅ Implemented |
| `Ctrl+F` / `F3` | ❌ Not implemented |
| `Ctrl+L` (Lyrics) | ✅ Opens `LyricsDialog` (Configuration + Lyric 1..8) |
| `Alt+Enter` / `Ctrl+E` (Edit properties) | 🟡 All currently rendered element types (requires single selection), or Staff Properties when nothing is selected; unimplemented elements have no dialog |
| `F2` (Staff Properties) | 🟡 Ctrl+E with no selection opens Staff Properties; F2 not bound |
| `K` (Insert Key) | ❌ Not implemented |
| `Space` (Rest) | ✅ Implemented (direct entry with selected duration/dots; cursor moves after) |
| `.` (Dot cycle) | ✅ Implemented (cycles 0/1/2) |
| `:` (Double dot) | ✅ Implemented |
| `S` (Special Ending) | ✅ Implemented |
| `,` (Staccato) | ✅ Implemented |
| `!` (Accent) | ✅ Implemented |
| `_` (Tenuto) | ✅ Implemented |
| `=` (Grace) | ✅ Implemented |
| `<` / `>` (Crescendo/Diminuendo hairpin) | ✅ Implemented |
| `Y` (Insert Dynamic Variance) | ✅ Implemented |
| `;` / `/` (Slur/Tie) | ✅ Implemented (selection toggle + global arm for next note) |
| `Ctrl+B` (Beam) | ✅ Implemented (selection toggle with split/merge normalization, grace skip, rest gaps) |
| `Ctrl+T` (Tuplet) | ✅ Implemented (triplet `3-on-2` + non-NWC duplet `2-on-3`; selection count chooses ratio; rest-safe rendering) |
| `Ctrl+A` (New Staff) | ❌ Not implemented |
| `Ctrl+D` (Delete Staff) | ❌ Not implemented |
| `Alt+F` etc. (Menu mnemonics) | ✅ Swing handles automatically |
| `Ctrl+Up/Down` (Octave cursor) | ✅ Implemented |
| `Shift+↑/↓` (Stem/beam direction) | ✅ Implemented |
| `Ctrl+Shift+↑/↓` (Move pitch) | ✅ Implemented (notes > other elements > rests > barlines; barlines cycle style) |

---

# Sources & Limitations

**Compiled from**:
- NWC FAQ pages (faq1.md, faq3.md, faq4.md, faq5.md, faq8.md, faq9.md, faq15.md, faq30.md, faq34.md, faq38.md, faq41.md, faq52.md, faq80.md, faq88.md, faq95.md, faq98.md, and others)
- NWC product info and history pages
- NWC help system overview

**Limitations**:
- The official *Keyboard Guide* PDF (257 KB) is the authoritative source. It is not available as HTML and could not be scraped.
- Some shortcuts may be missing or partially described above.
- NWC has context-dependent shortcuts that change based on selection state, active staff, and edit mode.
- For the definitive list, open NWC and go to **Help → Keyboard Reference**.

---

*Source: noteworthycomposer.com FAQ and help pages (web-scraped 2026-11-22)*
