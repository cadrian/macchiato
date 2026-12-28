---
type: NWC Reference
title: "NWC vs Macchiato-gui — Honest Feature Gap Analysis"
description: "This is an unflinching comparison between NoteWorthy Composer 2.75a's full feature set and Macchiato-gui's current capabilities. "
---


This is an unflinching comparison between NoteWorthy Composer 2.75a's full feature set and Macchiato-gui's current capabilities. The goal is not shame but clarity: to know exactly what exists, what's stubbed, what's partially done, and what's entirely absent.

**Assessment date**: 2026-12-28
**NWC reference version**: 2.75a (current as of 2026)

---

# Legend

| Symbol | Meaning |
|---|---|
| ✅ | **Implemented** — works in current code |
| 🟡 | **Partial** — parsed or partially working, gaps remain |
| ❌ | **Missing** — not implemented at all |
| 📋 | **Planned / Roadmap** — noted in backlog or agent discussions |
| 🚫 | **Out of scope** — intentionally not pursuing (or incompatible with FOSS goals) |

> **Criterion updated 2026-11-23**: a feature keeps ✅ only when both its
> rendering/parsing **and** its editing path work. Render-only features are now
> 🟡 even when the notation itself renders correctly, with the missing edit
> action named in the notes.

---

# 1. Notation Elements

## Notes & Rests

| Feature | NWC | Macchiato-gui | Notes |
|---|---|---|---|
| Basic notes (whole to 64th) | ✅ | ✅ | All durations render; `Enter` directly inserts a note from toolbar/cursor context |
| Dotted notes (single, double) | ✅ | ✅ | Parsed/rendered; `.` cycles, toolbar buttons and selection edits toggle dots (double-dot rendering fixed 2026-12-28) |
| Grace notes | ✅ | ✅ | Layout (zero written time) + small rendering + playback + toggle/entry toolbar button (2026-12-28) |
| Stem direction (up/down/auto) | ✅ | ✅ | Rendering rule matched; `Shift+Up/Down` and toolbar buttons toggle selection or global insert direction |
| Notehead shapes (X, diamond, blank) | ✅ | ❌ | Only standard noteheads rendered |
| Split-stem chords | ✅ | ❌ | Not implemented |
| Ties | ✅ | ✅ | Parse/render/playback (2026-09-02) + edit (selection toggle, next-note arm, chord-member per-notehead ties, 2026-11-23). Partial chord ties handled; undo snapshots per-notehead state. |
| Slurs | ✅ | ✅ | Parse/render/playback (2026-09-02) + edit (selection toggle, next-note arm, chord-level slur, 2026-11-23). nwctxt slur is whole-chord, so no per-member slur. |
| Beam groups | ✅ | 🟡 | Rendering complete; beam edit (`Ctrl+B`) still a stub. |
| Tuplets | ✅ | 🟡 | Parsed and rendered; extreme cases may need tuning |
| Multi-measure rests | ✅ | ✅ | Parsed, rendered, insert (`M`/dialog) and Properties edit |
| RestChords | ✅ | ❌ | Stubbed in parser |
| Muted notes | ✅ | 🟡 | Parsed; indicator in bar number panel done; playback muting unclear |
| Hidden notes/items | ✅ | 🟡 | Parsed; editor display in inactive color — not done |

## Accidentals

| Feature | NWC | Macchiato-gui | Notes |
|---|---|---|---|
| Sharp, flat, natural | ✅ | ✅ | |
| Double sharps / double flats | ✅ | ❌ | Not parsed / not rendered |
| Courtesy accidentals | ✅ | ❌ | NWC v2.75a feature; not implemented |
| Hidden accidentals for tied notes | ✅ | ❌ | |
| Key-change cancel naturals | ✅ | ✅ | Fixed 2026-08-29; natural only if previous had accidental and current doesn't |
| Accidental collision avoidance | ✅ | ✅ | `ChordLayout` handles this |

## Articulations & Expressions

| Feature | NWC | Macchiato-gui | Notes |
|---|---|---|---|
| Staccato, accent, tenuto | ✅ | ✅ | Parsed, rendered, played; toolbar buttons and shortcuts `,` `_` `!` toggle selection/entry state (2026-12-28); Staccatissimo/Marcato rendered+played but no dedicated edit action yet |
| Marcato | ✅ | 🟡 | Parsed, rendered, and played (velocity 3/2); no dedicated toolbar/edit action yet |
| Fermata | ✅ | ❌ | Parsed (in tempo variance), not rendered |
| Breath mark | ✅ | ❌ | Not implemented |
| Caesura | ✅ | ❌ | Not implemented |
| Crescendo / decrescendo (hairpins) | ✅ | ✅ | Parsed from note `Opts`, rendered as wedges, toolbar/global state + `<`/`>` shortcuts, MIDI ramps |
| Dynamics (p, f, mf, etc.) | ✅ | ✅ | Rendered/played; custom note velocity and channel-volume overrides via dialog |
| Tempo marks | ✅ | ✅ | Parsed, rendered, saved; insert/edit via `TempoDialog`; playback tempo changes |
| Tempo variance (rit., accel., fermata, caesura) | ✅ | 🟡 | Parsed/rendered/editable; linear tempo ramps between surrounding tempos; pause playback delay pending (2026-12-28) |
| Custom text expressions | ✅ | ✅ | Parsed/rendered with Page Setup fonts, scale/justify/placement/preserve width; insert `X` + Properties edit (2026-12-28) |
| Text "Preserve Width" | ✅ | ✅ | `Wide` model + Placement tab/anchor mode implemented (2026-12-28) |
| Expression anchor symbols | ✅ | ❌ | Not implemented |
| Sustain pedal (down/up) | ✅ | ✅ | Parse/render (SMuFL pedal glyphs) + playback CC64 (2026-07-06) + insert/edit via `U` dialog (2026-12-28) |
| Lyricist field | ✅ | ❌ | Not implemented |
| Predefined instrument trees (.nwcitree) | ✅ | ✅ | Bundled General MIDI default or globally selected user `.nwcitree`; `Change List…` file browser in configured folder; recursive-descent parser; shared Instrument panel applies templates to editable fields (2026-12-28) |

---

# 2. Staff & System Features

| Feature | NWC | Macchiato-gui | Notes |
|---|---|---|---|
| Staff name | ✅ | ✅ | Rendered and editable via Staff Properties (Ctrl+E/Alt+Enter with no selection) |
| Staff abbreviated label | ✅ | ✅ | Rendered and editable via Staff Properties |
| Number of staff lines (not 5) | ✅ | ✅ | 1-6 lines rendered and editable via Staff Properties, with matching geometry/barlines |
| Upper / lower boundaries | ✅ | 🟡 | Parsed; used for height calculation (2026-07-03). **Boundary Change/Collapse/Gap objects**: not rendered. |
| Force system break | ✅ | ❌ | No page/system concept |
| Staff line color | ✅ | ❌ | |
| Custom staff size / print size | ✅ | ✅ | Page Setup Fonts tab `StaffSize` drives notation base size |
| Orchestral bracket | ✅ | ✅ | Rendering done 2026-09-04; editable via Staff Properties System Connections |
| Grand Staff brace | ✅ | ✅ | Rendering done 2026-09-04; editable via Staff Properties System Connections |
| Connected bars across staves | ✅ | ✅ | Rendering done 2026-09-04; editable via Staff Properties System Connections |
| Layer with Next Staff | ✅ | ✅ | Rendered; editable via Staff Properties System Connections (layering tool separate) |
| System separator mark | ✅ | ❌ | |
| Treble, Bass, Alto, Tenor clefs | ✅ | ✅ | Rendered including octave shifts; insert (`C`) and edit via `ClefDialog` |
| Percussion clef | ✅ | ❌ | |
| Common time / alla breve | ✅ | ✅ | Rendered; insert (`G`) and edit via `TimeSignatureDialog` |
| Transpose function | ✅ | ❌ | |
| Audit accidentals / enharmonic spelling | ✅ | ❌ | |

---

# 3. Bar Lines & Repeats

| Feature | NWC | Macchiato-gui | Notes |
|---|---|---|---|
| Standard, double, section close bars | ✅ | ✅ | Rendered; `Tab` inserts standard bar, decorated bar dialog inserts styled bars, Properties edits; Ctrl+Shift cycles BarStyle |
| Ending bar styles | ✅ | 🟡 | Rendering done; no edit UI |
| Transparent bar line | ✅ | ❌ | |
| Repeat signs (start, end) | ✅ | 🟡 | Bar styles parsed; **playback repeat logic**: not implemented |
| Special endings (1st/2nd time) | ✅ | 🟡 | Rendered + insert/edit (`S` / `Alt+Enter` / `Ctrl+E`); playback iteration logic deferred |
| Force system break on bar | ✅ | ❌ | No page concept |
| Bar number panel | ✅ | ✅ | Measure numbers rendered in header; muted note indicator done |
| Exclude bar from measure counter | ✅ | ❌ | |

---

# 4. Lyrics

| Feature | NWC | Macchiato-gui | Notes |
|---|---|---|---|
| Lyric text (up to 8 lines) | ✅ | ✅ | Parsed, attached with NWC rules, rendered above/below, saved, and editable via `Ctrl+L` / Lyrics dialog (2026-12-28) |
| Syllable spacing | ✅ | ✅ | Lyric widths reserve horizontal spacing; hyphen spacing supported (2026-12-28) |
| Syllable alignment | ✅ | ✅ | Standard Rules and Start of Accidental/Note (2026-12-28) |
| Underscore-to-space translation | ✅ | 🟡 | Standalone `_` skips a note; optional shown-as-space toggle not implemented |
| Vertical sizing for lyrics | ✅ | ✅ | Staff height/origin reserves room for lyric lines (2026-12-28) |
| Note-to-syllable attachment control | ✅ | ✅ | Default rules plus Note/Rest `Default`/`Always`/`Never` (2026-12-28) |

---

# 5. MIDI & Playback

| Feature | NWC | Macchiato-gui | Notes |
|---|---|---|---|
| Playback via sound card | ✅ | ✅ | javax.sound.midi |
| Playback via external MIDI | ✅ | ✅ | |
| Note chase / highlight during play | ✅ | ✅ | Dirty-rect optimization done 2026-08-31 |
| MIDI keyboard input (recording) | ✅ | ❌ | |
| MIDI echo | ✅ | ❌ | |
| Import Standard MIDI | ✅ | ❌ | |
| Export Standard MIDI | ✅ | ❌ | |
| Karaoke (*.kar) import | ✅ | ❌ | |
| MPC (Multi-point Controller) | ✅ | ❌ | Stubbed in parser |
| Pitch Bend Range | ✅ | ❌ | |
| Mute individual notes | ✅ | 🟡 | Parsed; playback muting unclear |
| Mute staves | ✅ | 🟡 | UI toggle exists; playback wiring unclear |
| Tempo variance playback | ✅ | 🟡 | Linear tempo ramps implemented between surrounding Tempo marks; pause-mark delay pending |
| Note chase disable option | ✅ | ❌ | Always chases |
| Start point configuration | ✅ | ✅ | Midi options Play combo: beginning / insertion point / current measure / 1-3 measures back (2026-12-28) |
| Start countdown | ✅ | ✅ | Midi options Start Countdown seconds (0 = off), 2026-12-28 |
| Play notes on entry | ✅ | ✅ | Keyboard note/chord preview, disabled under While Playing port usage, 2026-12-28 |
| MIDI port usage policy | ✅ | ✅ | While Active / While Playing / Always via MidiPortManager, 2026-12-28 |
| Mid-staff instrument change | ✅ | ✅ | Parsed, rendered, saved, editable; bank/program events at change timestamp; 2026-12-28 |

---

# 6. User Tools, Scripting & Plugins

| Feature | NWC | Macchiato-gui | Notes |
|---|---|---|---|
| Lua user tool scripting | ✅ | 🚫 | No plans; Macchiato has its own DSL (`Macchiato/` module) |
| Built-in tools (Retrograde, etc.) | ✅ | 🚫 | |
| Object Plugin API | ✅ | 🚫 | |
| Marker object | ✅ | ❌ | Stubbed in parser |
| PCRE Find/Filter | ✅ | ❌ | |
| Clipboard text (nwctxt) | ✅ | 🟡 | Parser reads nwctxt; clipboard integration not implemented |

---

# 7. Editor & UI

## Navigation & Editing

| Feature | NWC | Macchiato-gui | Notes |
|---|---|---|---|
| Arrow key navigation | ✅ | ✅ | |
| Page Up/Down staff nav | ✅ | ✅ | Via action system |
| Home/End | ✅ | ✅ | |
| Element selection (Shift+←/→, Ctrl+Shift+←/→, Shift+Home/End) | ✅ | ✅ | Done 2026-11-21; anchor→cursor index range, excludes synthetic start bar |
| Persistent selection across staff change | ✅ | ✅ | Done 2026-11-21; position-based preservation on Page Up/Down |
| Ctrl+Shift+↑/↓ move pitch | ✅ | ✅ | Moves selected elements by priority notes > other elements > rests > barlines; bars cycle BarStyle (2026-12-28) |
| Ctrl+Enter chord member | ✅ | ✅ | |
| Ctrl+Backspace remove chord | ✅ | ✅ | |
| Alt+Enter edit properties | ✅ | 🟡 | Dialogs for all currently rendered element types, with Placement/Visibility tabs where applicable; unimplemented NWC elements have none; Ctrl+E with no selection edits staff properties |
| Right-click notehead context | ✅ | ❌ | |
| Find (Ctrl+F) / Find Next (F3) | ✅ | ❌ | |
| Filtered Properties (Ctrl+F3) | ✅ | ❌ | |
| Select whole staff | ✅ | 🟡 | Possible via Shift+Home/Shift+End; no single select-all or mouse-drag |

## Display

| Feature | NWC | Macchiato-gui | Notes |
|---|---|---|---|
| Zoom in/out | ✅ | ✅ | NWC 1–25 levels (33–833%), Ctrl+wheel, View menu Zoom In/Out/Zoom…/Reset Zoom, Editor Zoom dialog (2026-12-28) |
| Print Preview | ✅ | ❌ | |
| Print whole score / selected staves | ✅ | ❌ | |
| Page setup (margins, fonts, etc.) | ✅ | 🟡 | Contents/Fonts/Options/Margins dialog implemented with bundled fonts; printing and Preview out of scope (2026-12-28) |
| Staff labels in editor | ✅ | ✅ | |
| Color highlighting | ✅ | 🟡 | Playback highlight colors exist; no general color support |
| Active staff boundary lines | ✅ | 🟡 | Cursor exists; active staff indication basic |
| Cross hair / insertion point | ✅ | 🟡 | Edit cursor done (2026-10/11); no crosshair on mouse |
| Viewer Mode | ✅ | 🟡 | Toggle exists; full in-place editing not complete |
| Bar Number Panel | ✅ | ✅ | Top header with measure numbers, sticky |
| Position indicator with leger lines | ✅ | ❌ | |
| Multiple document tabs | ✅ | ✅ | Swing JTabbedPane |
| File changed indicator | ✅ | ❌ | |

## Toolbars

| Feature | NWC | Macchiato-gui | Notes |
|---|---|---|---|
| Customizable toolbars | ✅ | ❌ | Fixed toolbar layout |
| Notes toolbar (accidentals + durations) | ✅ | 🟡 | Accidentals, durations, dots, note attributes, stem direction implemented; item color/notehead selectors remain |
| Fast insert toolbar | ✅ | ❌ | |
| On-screen piano | ✅ | ❌ | |

---

# 8. File Management

| Feature | NWC | Macchiato-gui | Notes |
|---|---|---|---|
| Open *.nwc | ✅ | ❌ | Only *.nwctxt |
| Open *.nwctxt | ✅ | ✅ | |
| Save *.nwc | ✅ | ❌ | |
| Save *.nwctxt | ✅ | ❌ | |
| Export *.mid | ✅ | ❌ | |
| Import *.mid | ✅ | ❌ | |
| Clipboard nwctxt | ✅ | ❌ | |
| Automatic save/recovery | ✅ | ❌ | |
| BAK files | ✅ | ❌ | |
| Read-only open | ✅ | ❌ | |
| File history | ✅ | ✅ | History dialog with open/clear; persisted MRU paths (2026-12-28) | |
| Templates (General/Custom/Rhythm) | ✅ | ❌ | |

---

# 9. Page & Score Layout

| Feature | NWC | Macchiato-gui | Notes |
|---|---|---|---|
| Page-based layout (systems, margins) | ✅ | ❌ | Infinite horizontal scroll only |
| System breaks | ✅ | ❌ | |
| Page margins | ✅ | ❌ | Model has `Margins` but not used for layout |
| Justify printed systems vertically | ✅ | ❌ | |
| Right-align last system | ✅ | ❌ | |
| Print 1 staff of a song | ✅ | ❌ | |
| Fit more on printed page | ✅ | ❌ | |
| Change print staff size | ✅ | ❌ | |
| Print to PDF | ✅ | ❌ | |

---

# 10. Keyboard Shortcuts Parity

| Feature | NWC | Macchiato-gui | Notes |
|---|---|---|---|
| Number keys for duration | ✅ | ✅ | Via `SelectNoteDurationAction` |
| Arrow keys for navigation | ✅ | ✅ | Via `CursorMoveAction` |
| Shift+←/→ / Ctrl+Shift+←/→ / Shift+Home/End selection | ✅ | ✅ | Via `Select*Action` (2026-11-21) |
| Ctrl+Enter / Ctrl+Backspace | ✅ | ✅ | Chord add/remove |
| F2 staff properties | ✅ | 🟡 | Ctrl+E/Alt+Enter with no selection opens Staff Properties; F2 menu stub not wired |
| F3 Find Next | ✅ | ❌ | |
| F5 Play/Pause | ✅ | ✅ | |
| F6 / Esc Stop | ✅ | ✅ | |
| F11 Viewer Mode | ✅ | ✅ | Via toggle action |
| Alt+Enter edit | ✅ | 🟡 | All currently rendered element types; unimplemented elements have none; Ctrl+E with no selection edits staff properties |
| Ctrl+F Find | ✅ | ❌ | |
| Ctrl+L Lyrics | ✅ | ✅ | Opens LyricsDialog with Configuration + Lyric 1..8 tabs (2026-12-28) |
| Most note entry via keyboard | ✅ | 🟡 | Numbers + accidentals (7-9) done; not full NWC parity |

---

# Summary by Category

| Category | NWC Features | Macchiato Done | % Complete |
|---|---|---|---|
| Basic notation (notes, rests, bars, clefs, keys, time) | ~15 | ~14 | 93% |
| Chords & beams | ~8 | ~7 | 88% |
| Articulations & expressions | ~15 | ~3 | 20% |
| Ties, slurs, tuplets | ~5 | ~4 | 80% |
| Staff features (names, labels, groups, connections) | ~10 | ~7 | 70% |
| Lyrics | ~6 | ~1 | 17% |
| MIDI & playback | ~14 | ~6 | 43% |
| Editor interaction (shortcuts, find, edit) | ~20 | ~9 | 45% |
| File I/O (open/save/export/import) | ~12 | ~1 | 8% |
| Page layout & printing | ~10 | ~0 | 0% |
| Scripting & plugins | ~6 | ~0 | 0% |

---

# What Macchiato-gui Does Better Than NWC

- **FOSS**: Open source, cross-platform (Linux), no license cost
- **Modern Java**: Runs on Java 21, not Windows-only
- **SMuFL/Bravura**: Uses industry-standard music font with proper glyph positioning
- **Constraint-based layout**: Sophisticated automatic spacing (when it works)
- **Dirty-rect playback**: Optimized repaint during MIDI playback (2026-08-31)
- **Sticky clef/key reminder**: Overlay on scroll keeps context visible (2026-08-31)
- **FlatLaf look & feel**: Modern UI theming

# What Requires Significant Effort (No Near-Term Priority)

These are large features that need dedicated design and implementation cycles. Nothing here is technically impossible — it's just work.

- **Page-based score layout** (systems, margins, print justification, vertical justification) — requires rearchitecting the infinite horizontal model
- **Save / write back to nwctxt** — needs edit→model serialization, file I/O wiring
- **MIDI import/export** — SMF parsing and generation, track mapping
- **Full print pipeline** — Java2D print API, page geometry, print preview
- **Recording from MIDI keyboard** — real-time MIDI input handling, quantization
- **NWC binary (*.nwc) read support** — reverse-engineering or using a converter

# Lua Plugins / Scripting

NWC's Lua user tool and Object Plugin API ecosystem is extensive. Macchiato-gui doesn't have a near-term path to emulate it directly, but two strategies exist:

1. **Compatibility layer**: Embed a Lua runtime (e.g. LuaJ) and implement NWC's plugin API surface — large effort, questionable value given NWC-specific APIs
2. **Conversion / bridge**: Provide a tool that runs NWC Lua plugins externally and translates results into Macchiato's native format or annotations

**Status**: Acknowledged as a future goal, not a current priority.

---

*Sources: NWC version history, FAQ, product pages; Macchiato-gui gap-analysis.md, roadmap.md, log/*.md, source code*
