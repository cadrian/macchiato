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

| # | Button | Icon | Macchiato-gui status |
|---:|---|---|---|
| 13 | Notehead glyph selector | quarter note with red notehead + dropdown arrow | Not implemented; only standard noteheads rendered |
| 14 | Item Color (notehead/item color) | dashed box + dropdown arrow | Not implemented as toolbar control; model has item color |

## Group 4 — Note attributes

| # | Button | Icon | Macchiato-gui status |
|---:|---|---|---|
| 15 | Dotted | note + red single dot | No toolbar button; model/rendering support exists |
| 16 | Double dotted | note + two red dots | No toolbar button; model/rendering support exists |
| 17 | Slur | note + red slur below | Toolbar button exists |
| 18 | Tie | note + red arc to the right | Toolbar button exists |
| 19 | Staccato | note + red dot above | No toolbar button; model/rendering/playback support exists |
| 20 | Tenuto | note + red line above | No toolbar button; model/rendering/playback support exists |
| 21 | Accent | note + red accent above | No toolbar button; model/rendering/playback support exists |
| 22 | Grace note | small red flagged note beside normal note | No toolbar button; model/rendering/playback support exists |

## Group 5 — Stem / beam direction

| # | Button | Icon | Macchiato-gui status |
|---:|---|---|---|
| 23 | Stem Up | black notehead + red arrow up | Toolbar button and `Shift+Up` implemented |
| 24 | Stem Down | black notehead + red arrow down | Toolbar button and `Shift+Down` implemented |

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

The screenshot covers the five middle groups: accidental buttons, duration
buttons, the two selectors, note attributes, and stem direction. The config
also has a leading single-button group `[216]` before the accidentals and a
trailing two-button group `[230, 231]` after the stem buttons, both outside the
captured crop.

# Not In This Screenshot

- Persistent Note Tools, Accidental selector, Duration selector, Beam (`Ctrl+B`),
  and Triplet (`Ctrl+T`) are absent from the captured five middle groups.
- The config's leading `[216]` group and trailing `[230, 231]` group are not
  shown in the screenshot crop.
