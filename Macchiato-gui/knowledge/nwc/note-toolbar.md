---
type: NWC Reference
title: "NoteWorthy Composer — Notes Toolbar Order"
description: "Observed left-to-right ordering of the NWC notes toolbar buttons, including controls not yet implemented in Macchiato-gui."
---

Recorded from a screenshot of NWC's notes toolbar (2026-12-28), cross-checked
against NWC's saved toolbar configuration. Vertical separators divide the
visible layout into five groups. Buttons not yet available in Macchiato-gui
remain listed so future toolbar work preserves this ordering.

# Toolbar Order

## Group 1 — Accidentals

| # | Button | Icon | Macchiato-gui status |
|---:|---|---|---|
| 1 | Natural | ♮ | Toolbar button exists |
| 2 | Sharp | ♯ | Toolbar button exists |
| 3 | Flat | ♭ | Toolbar button exists |
| 4 | Double sharp | x-shape | Toolbar button exists |
| 5 | Double flat | bb | Toolbar button exists |

## Group 2 — Note durations

| # | Button | Icon | Macchiato-gui status |
|---:|---|---|---|
| 6 | Whole note | open whole note | Toolbar button exists |
| 7 | Half note | half note | Toolbar button exists |
| 8 | Quarter note | quarter note | Toolbar button exists (selected in screenshot) |
| 9 | Eighth note | 8th note | Toolbar button exists |
| 10 | Sixteenth note | 16th note | Toolbar button exists |
| 11 | Thirty-second note | 32nd note | Toolbar button exists |
| 12 | Sixty-fourth note | 64th note | Toolbar button exists |

## Group 3 — Selectors

The notehead selector opens a three-section menu:

1. Standard (`S`), X (`X`), Harmonic (Open Diamond) (`H`), Blank Space (`B`)
2. Non-pitched (`N`), Diamond (`D`)
3. Shape 1 do (`1`) through Shape 7 ti (`7`), with Shape 4 fa (alt) (`l`) between Shape 4 and Shape 5

The accelerator letters are always underlined. Up/Down/Enter/Space/Escape and
mnemonic selection work in the popup; separators are skipped during navigation.

| # | Button | Icon | Macchiato-gui status |
|---:|---|---|---|
| 13 | Notehead glyph selector | quarter note with red notehead + dropdown arrow | Toolbar button and `Q` open the three-section notehead menu; selection/entry-default editing, shape icons, and always-underlined mnemonics |
| 14 | Item Color (notehead/item color) | dashed box + dropdown arrow | Compact dashed-button popup (Default + Highlight 1–7); selection/entry-default editing |

## Group 4 — Note attributes

| # | Button | Icon | Macchiato-gui status |
|---:|---|---|---|
| 15 | Dotted | note + red single dot | Toolbar button and `.` cycle implemented |
| 16 | Double dotted | note + two red dots | Toolbar button and `:` toggle implemented; double-dot rendering fixed |
| 17 | Slur | note + red slur below | Toolbar button exists |
| 18 | Tie | note + red arc to the right | Toolbar button exists |
| 19 | Staccato | note + red dot above | Toolbar button and `,` shortcut implemented |
| 20 | Tenuto | note + red line above | Toolbar button and `_` shortcut implemented |
| 21 | Accent | note + red accent above | Toolbar button and `!` shortcut implemented |
| 22 | Grace note | small red flagged note beside normal note | Toolbar button and `=` shortcut implemented |

## Group 5 — Stem / beam direction

| # | Button | Icon | Macchiato-gui status |
|---:|---|---|---|
| 23 | Stem Up | black notehead + red arrow up | Toolbar button and `Shift+Up` implemented |
| 24 | Stem Down | black notehead + red arrow down | Toolbar button and `Shift+Down` implemented |

## Group 6 — Dynamic hairpins

| # | Button | Icon | Macchiato-gui status |
|---:|---|---|---|
| 25 | Crescendo hairpin | `<` opening wedge | Toolbar state button and `<` shortcut implemented |
| 26 | Diminuendo hairpin | `>` closing wedge | Toolbar state button and `>` shortcut implemented |

# NWC Config Cross-Check

The NWC toolbar layout is stored in
`nwc2toolbars.dat` under the Wine user's
`Local Settings/Application Data/Noteworthy Software/nwc2/` directory. The
`Notes` section decodes into these command-ID groups:

```text
[216]
[96, 97, 98, 99, 100]
[101, 102, 103, 104, 105, 106, 107]
[86, 289]
[119, 120, 114, 121, 117, 118, 116, 225]
[111, 112]
[230, 231]
```

The updated screenshot covers the accidental buttons, duration buttons, the
two selectors, note attributes, stem direction, and the trailing hairpin state
buttons `[230, 231]`. The config also has a leading single-button group `[216]`
before the accidentals, outside the captured crop.

# Not In This Screenshot

- Persistent Note Tools, Accidental selector, Duration selector, Beam (`Ctrl+B`),
  and Triplet (`Ctrl+T`) are absent from the captured toolbar groups.
- The config's leading `[216]` group is not shown in the screenshot crop.
