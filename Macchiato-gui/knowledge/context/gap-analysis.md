---
type: Context
title: "NWC vs Macchiato-gui — Honest Feature Gap Analysis"
description: "Honest comparison between NoteWorthy Composer 2.75a's feature set and Macchiato-gui's current capabilities, including element compatibility and implementation gaps."
---


This is an unflinching comparison between NoteWorthy Composer 2.75a's full feature set and Macchiato-gui's current capabilities. The goal is not shame but clarity: to know exactly what exists, what's stubbed, what's partially done, and what's entirely absent.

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

# NWCTXT Object Support Matrix

| NWCTXT Object Tag | Parser Status (`NwcModelBuilder`) | Model Representation | GUI Builder (`NoteEditorBuider`) | Drawing/Layout Status |
| :--- | :--- | :--- | :--- | :--- |
| `|Note|` | ✅ | `Note` | ✅ | Renders noteheads (all shapes), accidentals, stems, flags, dots, beams, tuplets, articulations, and grace notes. Direct `Enter` entry; dots/articulation/grace toolbar+shortcuts; notehead shape selector; stem direction; Properties dialog. |
| `|Rest|` | ✅ | `Rest` | ✅ | Renders rest glyphs, including dotted/double-dotted rests. `Space` directly enters a rest with the current duration/dots and advances the cursor; Properties editing supported. |
| `|Bar|` | ✅ | `Bar` | ✅ | Renders standard, double, section close, repeat, and ending bar styles. `Tab` inserts a standard bar, decorated bar dialog inserts others, Properties edits, and `Ctrl+Shift+Up/Down` cycles bar styles. |
| `|Ending|` | ✅ | `Ending` | ✅ | Renders bracket + number over the first measure; `D` (D.S./D.C.) label muted in editor / hidden in viewer. `S` inserts and Properties edits endings. |
| `|RestMultiBar|` | ✅ | `MultiRestBar` | ✅ | Renders multi-measure rests. |
| `|Clef|` | ✅ | `Clef` | ✅ | Renders Treble, Bass, Alto, Tenor clefs, including octave shifts; insert/edit via `ClefDialog`. |
| `|Key|` | ✅ | `KeySignature` | ✅ | Renders key signatures with sharps and flats; insert/edit via `KeySignatureDialog`. |
| `|TimeSig|` | ✅ | `TimeSignature` | ✅ | Renders standard and common/cut-time signatures; insert/edit via `TimeSignatureDialog`. |
| `|Chord|` | ✅ | `Chord` | ✅ | Renders all noteheads (primary and secondary) with proper voicing offsets and accidental collision avoidance via `ChordLayout`. |
| `|Lyrics|`, `|Lyric1..8|` | ✅ | `Lyrics` | ✅ | Renders up to 8 lyric lines with Top/Bottom placement, offset, Standard/Start alignment, hyphen spacing, staff-height reservation, and `Ctrl+L` editor; attachment honors rest/grace/tie/slur and Never/Always rules. |
| `|Boundary|` | ✅ | `Boundary` | ✅ | All six NWC 2.75a styles (`Collapse`, `EndCollapse`, `Gap`, `NewSystem`, `NewSize`, `Reset`) parse/model/`.mgz` round-trip; edit-only visible markers with layout width; print layout honors forced system/page breaks, gap spacing preserving cross-staff alignment, per-system staff boundary offsets, and collapsible printed staff subsets. |
| `|Dynamic|` | ✅ | `Dynamic` | ✅ | Renders static dynamics (ppp–fff) as SMuFL glyphs; custom velocity/channel-volume overrides; insert/edit via `DynamicDialog`. |
| `|DynamicVariance|` | ✅ | `DynamicVariance` | ✅ | Renders text labels (`cresc.`, `decresc`, `dim.`, `rfz`, `sfz`); MIDI ramps between surrounding dynamics; insert/edit (`Y`/`DynamicVarianceDialog`). |
| `|Tempo|` | ✅ | `Tempo` | ✅ | Renders tempo markings (note glyph + BPM / text) using Page Setup fonts; insert/edit via `TempoDialog`; MIDI playback. |
| `|TempoVariance|` | ✅ | `TempoVariance` | ✅ | Renders text/glyph tempo variances (Accelerando, Rallentando, Fermata, Caesura, etc.) and drives linear tempo ramps between surrounding Tempo marks; pause delay metadata stored. |
| `|Text|` | ✅ | `Text` | ✅ | Renders free text expressions with Page Setup fonts, scale, justify, placement, visibility/color, and preserve-width/anchor modes; insert (`X`) and Properties edit. |
| `|SustainPedal|` | ✅ | `SustainPedal` | ✅ | Renders pedal down/up glyphs; MIDI CC64; insert/edit (`U`/`SustainPedalDialog`). |
| `|PerformanceStyle|` | ❌ | None | ❌ | Ignored. Performance/style annotations are not displayed. |
| `|Marker|` | ✅ | `Marker` | ✅ | Parses comma-separated targets (`Articulation`, `Slur`, `Triplet`), position and visibility/color; `.mgz` round-trip; edit-only marker dialog; controls articulation placement/visibility/color, slur visibility/color/curve distance, and triplet visibility/color. |
| `|MPC|` | ✅ | `Mpc` | ✅ | Renders `[mpc:XXX]` markers in invisible notation color (not printed by default, width preserved); full controller set, Absolute/Linear Sweep, Initial + Settings 2-4; MIDI controller/tempo/pitch-bend automation. |
| `|Instrument|` | ✅ | `InstrumentChange` | ✅ | Renders instrument name (hidden by default; `Visibility:Never`), saves/edits via Instrument Change dialog, and emits bank/program changes during playback. |
| `|RestChord|` | ✅ | `RestChord` | ✅ | Parses/model/round-trips `.mgz`; renders primary rest + secondary chord; layout duration is `min(Dur, Dur2)`; secondary chord plays its own duration; supports stem/rest-below/above and editing via Shift-Up/Down. |
| `|User|` | ✅ | `UserObject` | ✅ | Parser/model/.mgz preserve object type, class, ordered custom properties, and common fields; lossless nwctxt line DOM/writer preserves unknown data. Sandboxed Lua 5.2 runtime, configurable per-event timeout with cached render fallback, Windows/Wine plugin discovery, API audit, Tools > Manage Objects (`Enabled`, `NWC 2.75a compatible`), and the complete 2.75a Object Plugin API are implemented: `create`/`audit`/`spin`/`onChar`/`transpose`/`menu*`/`width`/`draw`/`play`/`span`, `nwcui`, `nwc.ntnidx`, `nwc.drawpos`, `nwcdraw`, `nwcplay`, `nwc.toolbox`, StaffSig/Span print auto-insertion, Insert Object, spec-driven Properties dialog, context menu/key hooks, and SMuFL symbol translation for compatible plugins. All 33 installed plugin scripts load and render in edit/print smoke tests; user tools (`nwcut`) run embedded/standalone/console modes with undoable apply and unknown-field safety (2026-12-31). |
| `|Flow|` | ✅ | `Flow` | ✅ | All ten flow styles parse/model/`.mgz`; rendered with SMuFL coda/segno symbols and NWC-style labels (top staff only by default); flow-aware MIDI navigation supports Segno/Coda/ToCoda/D.C./D.S./Fine. |

---

# 1. Notation Elements

## Notes & Rests

| Feature | NWC | Macchiato-gui | Notes |
|---|---|---|---|
| Basic notes (whole to 64th) | ✅ | ✅ | All durations render; `Enter` directly inserts a note from toolbar/cursor context |
| Basic rests (whole to 64th) | ✅ | ✅ | All durations render; `Space` directly enters a rest from the current duration/dot state (no dialog), advances cursor after it, undo/redo; Properties editing supported |
| Dotted notes (single, double) | ✅ | ✅ | Parsed/rendered; `.` cycles, toolbar buttons and selection edits toggle dots (double-dot rendering fixed 2026-12-28) |
| Grace notes | ✅ | ✅ | Layout (zero written time) + small rendering + playback + toggle/entry toolbar button (2026-12-28) |
| Stem direction (up/down/auto) | ✅ | ✅ | Rendering rule matched; `Shift+Up/Down` and toolbar buttons toggle selection or global insert direction |
| Notehead shapes (standard, X, harmonic, blank, non-pitched, diamond, shapes 1-7) | ✅ | ✅ | Parsed (`Opts:Notehead`), `.mgz` round-trip, `NoteDialog` combo, toolbar button + `Q` three-section menu with mnemonics; `NoteHeadItem` renders standard/X/harmonic/non-pitched/diamond/Aikin shape 1-7 SMuFL glyphs and suppresses blank glyphs while keeping layout footprint; targeted `EditNotehead` selection/undo/redo and entry default (2026-12-30) |
| Split-stem chords | ✅ | ✅ | Supported (2027-01-01): `Pos2`/`Dur2` parser/writer/`.mgz` round-trip, opposite-stem rendering with per-voice durations, minimum layout duration, secondary playback with `Dur` fallback, `Ctrl+Shift+Enter` secondary entry, opposite stem/duration auto-split, upper-voice-up auto orientation, and colliding cross-stem noteheads offset with centered stems |
| Ties | ✅ | ✅ | Parse/render/playback (2026-09-02) + editing and full rule coverage (2026-12-30): canonical per-notehead ties, legacy `Opts:Tie` compatibility, selection/armed/chord-member edits, matched-pitch arc linking, broken ties, explicit accidental overrides, layout-independent `/` shortcut, and undo snapshots. Mismatched-pitch toggles are no-ops. |
| Slurs | ✅ | ✅ | Parse/render/playback (2026-09-02) + edit (selection toggle, next-note arm, chord-level slur, 2026-11-23). nwctxt slur is whole-chord, so no per-member slur. Rest `Dur:...,Slur` tokens are tolerated on import. |
| Beam groups | ✅ | ✅ | Rendering + selection beam edit (`Ctrl+B`, 2026-12-29): toggle/split/merge normalization, grace skip, rest gaps, undo/redo. |
| Tuplets | ✅ | ✅ | Parsed/rendered/editable (`Ctrl+T`, 2026-12-29): NWC triplet `3-on-2` and non-NWC 2-on-3 duplet (2 selected -> duplet, 3 -> triplet), rest-safe grouping/brackets, chord duration2 consistency, explicit `.mgz` ratio persistence with legacy fallback. |
| Multi-measure rests | ✅ | ✅ | Parsed, rendered, insert (`M`/dialog) and Properties edit |
| RestChords | ✅ | ✅ | Supported (2026-12-31): rendering, playback, timing and stem orientation |
| Muted notes | ✅ | ✅ | Parsed/saved/editable via `NoteDialog`; muted notes/chords are silent in playback while still advancing written time, clearing grace delay, breaking ties, and emitting UI triggers (2026-12-29). Visually identical to unmuted notes (NWC parity; no editor indicator). |
| Hidden notes/items | ✅ | ✅ | Parsed/saved/editable via Visibility panel; `VisibilityResolver` implements DEFAULT/ALWAYS/NEVER/TOP_STAFF/SINGLE_STAFF_PRINTS/MULTI_STAFF_PRINTS (2026-12-29): editor shows hidden/conditional items in active/inactive hidden color and keeps them selectable, viewer omits them with zero width; hidden items remain audible. |

## Accidentals

| Feature | NWC | Macchiato-gui | Notes |
|---|---|---|---|
| Sharp, flat, natural | ✅ | ✅ | |
| Double sharps / double flats | ✅ | ✅ | Parsed (`x`/`v`), rendered, toolbar/menu actions, selection edits, `.mgz` round-trip (2026-12-30) |
| Courtesy accidentals | ✅ | ✅ | Parsed (`)`), rendered in parentheses, toolbar button + `(` hotkey, selection toggle and next-entry state (2026-12-30) |
| Tied notes across barlines / implicit accidental carryover | ✅ | ✅ | Tied continuation omits the repeated accidental from display/file; tie-aware playback carries the source pitch across bar/key changes, and an explicit continuation accidental still displays/overrides (2026-12-30) |
| Key-change cancel naturals | ✅ | ✅ | Fixed 2026-08-29; natural only if previous had accidental and current doesn't |
| Accidental collision avoidance | ✅ | ✅ | `ChordLayout` handles this |

## Articulations & Expressions

| Feature | NWC | Macchiato-gui | Notes |
|---|---|---|---|
| Staccato, accent, tenuto | ✅ | ✅ | Parsed, rendered, played; toolbar buttons and shortcuts `,` `_` `!` toggle selection/entry state (2026-12-28) |
| Staccatissimo | ✅ | ✅ | Parsed, rendered, played, toolbar/selection action and entry state (`'`, 2026-12-30) |
| Marcato | ✅ | ✅ | Parsed, rendered, played (velocity 3/2), toolbar/selection action and entry state (`^`, 2026-12-30) |
| Fermata | ✅ | ✅ | Via `TempoVariance`; rendered/editable; pause playback delay implemented in 16th-note units (2026-12-30) |
| Breath mark | ✅ | ✅ | Via `TempoVariance`; rendered/editable; pause playback delay implemented in 16th-note units (2026-12-30) |
| Caesura | ✅ | ✅ | Via `TempoVariance`; rendered/editable; pause playback delay implemented in 16th-note units (2026-12-30) |
| Dynamic variance (cresc., decresc., dim., rfz, sfz) | ✅ | ✅ | Parsed/rendered/editable via `DynamicVarianceDialog` (`Y`); MIDI velocity/volume ramps for cresc./decresc./dim.; rfz/sfz one-note velocity accents (2026-12-30) |
| Graphic hairpins (Crescendo / Diminuendo) | ✅ | ✅ | Parsed from note `Opts`, rendered as wedges, toolbar/global state + `<`/`>` shortcuts, MIDI ramps |
| Dynamics (p, f, mf, etc.) | ✅ | ✅ | Rendered/played; custom note velocity and channel-volume overrides via dialog |
| Tempo marks | ✅ | ✅ | Parsed, rendered, saved; insert/edit via `TempoDialog`; playback tempo changes |
| Tempo variance (rit., accel., fermata, caesura) | ✅ | ✅ | Parsed/rendered/editable; linear tempo ramps between surrounding tempos; pause styles shift playback in 16th-note pause units (2026-12-30) |
| Custom text expressions | ✅ | ✅ | Parsed/rendered with Page Setup fonts, scale/justify/placement/preserve width; insert `X` + Properties edit (2026-12-28) |
| Text "Preserve Width" | ✅ | ✅ | `Wide` model + Placement tab/anchor mode implemented (2026-12-28) |
| Expression anchor symbols | ✅ | ✅ | Non-wide edit anchors with hidden-notation color; Custom Expression Anchor right-arrow option, expression/object anchor sizes in Editor options (2026-12-30) |
| Sustain pedal (down/up) | ✅ | ✅ | Parse/render (SMuFL pedal glyphs) + playback CC64 (2026-07-06) + insert/edit via `U` dialog (2026-12-28) |
| Lyricist field | ✅ | ✅ | Parsed/saved in `SongInfo`; editable via File Info dialog (`Ctrl-I`) with title/author/copyright/comments (2026-12-30) |
| Predefined instrument trees (.nwcitree) | ✅ | ✅ | Bundled General MIDI default or globally selected user `.nwcitree`; `Change List…` file browser in configured folder; recursive-descent parser; shared Instrument panel applies templates to editable fields (2026-12-28) |

---

# 2. Staff & System Features

| Feature | NWC | Macchiato-gui | Notes |
|---|---|---|---|
| Staff name | ✅ | ✅ | Rendered and editable via Staff Properties (Ctrl+E/Alt+Enter with no selection) |
| Staff abbreviated label | ✅ | ✅ | Rendered and editable via Staff Properties |
| Number of staff lines (not 5) | ✅ | ✅ | 0-6 lines rendered and editable via Staff Properties; explicit `Lines:0` draws no staff lines or barlines while retaining the standard position grid; omitted `Lines` defaults to 5 (2026-12-31) |
| Upper / lower boundaries | ✅ | ✅ | Parsed and used for height calculation (2026-07-03); `NewSize`/`Reset` Boundary instructions dynamically size printed staff bands per system (2026-12-31). |
| Force system break | ✅ | ✅ | `Bar.sysBreak` parsed/`.mgz`/`BarDialog`; honored by print `SystemBreaker` (top printed staff only). `Boundary` `NewSystem` / `NewPage` forced breaks and page starts are honored too. |
| Staff line color | ✅ | ✅ | `StaffProperties.color` parsed/saved; resolved via editor theme highlights and the fixed print palette; raw NWC highlight tokens (`1`..`7`, `Highlight N`, `Default`) handled consistently |
| Custom staff size / print size | ✅ | ✅ | Page Setup `StaffSize` plus Print Preview print-time scale percentage/presets |
| Orchestral bracket | ✅ | ✅ | Rendering done 2026-09-04; editable via Staff Properties System Connections |
| Grand Staff brace | ✅ | ✅ | Rendering done 2026-09-04; editable via Staff Properties System Connections |
| Connected bars across staves | ✅ | ✅ | Rendering done 2026-09-04; editable via Staff Properties System Connections |
| Layer with Next Staff | ✅ | ✅ | Rendered; editable via Staff Properties System Connections (layering tool separate) |
| System separator mark | ✅ | ✅ | `PageSetup.printSystemSeparatorMark` draws separator marks between systems on the same page in print/PDF |
| Treble, Bass, Alto, Tenor clefs | ✅ | ✅ | Rendered including octave shifts; insert (`C`) and edit via `ClefDialog` |
| Percussion clef | ✅ | ✅ | Supported (`ClefType.PERCUSSION`, SMuFL unpitched percussion clef glyph); insert via `C`/`ClefDialog` |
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
| Force system break on bar | ✅ | ✅ | `Bar.sysBreak` parsed, saved in `.mgz`, editable via `BarDialog`, and applied by print `SystemBreaker` (top printed staff only) |
| Bar number panel | ✅ | ✅ | Measure numbers rendered in header; muted note indicator done |
| Exclude bar from measure counter | ✅ | ✅ | `XBarCnt` parsed/saved in `.mgz`; shared `MeasureCounter` skips excluded bars in editor header and printed measure numbers |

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
| MPC (Multi-point Controller) | ✅ | ✅ | Parsed, rendered, saved, editable; drives MIDI controller/tempo/pitch-bend automation |
| Pitch Bend Range | ✅ | ❌ | |
| Mute individual notes | ✅ | 🟡 | Parsed; playback muting unclear |
| Mute staves | ✅ | 🟡 | UI toggle exists; playback wiring unclear |
| Tempo variance playback | ✅ | 🟡 | Linear tempo ramps implemented between surrounding Tempo marks; pause-mark delay pending |
| Note chase disable option | ✅ | ❌ | Always chases |
| Start point configuration | ✅ | ✅ | Midi options Play combo: beginning / insertion point / current measure / 1-3 measures back (2026-12-28) |
| Start countdown | ✅ | ✅ | Midi options Start Countdown ticks at first tempo (default 60 BPM, non-negative, no 60 cap) + Show countdown toggle + animated centered overlay with shadows/fade (2026-12-29) |
| Play notes on entry | ✅ | ✅ | Keyboard note/chord preview, disabled under While Playing port usage, 2026-12-28 |
| MIDI port usage policy | ✅ | ✅ | While Active / While Playing / Always via MidiPortManager, 2026-12-28 |
| Mid-staff instrument change | ✅ | ✅ | Parsed, rendered, saved, editable; bank/program events at change timestamp; 2026-12-28 |

---

# 6. User Tools, Scripting & Plugins

| Feature | NWC | Macchiato-gui | Notes |
|---|---|---|---|
| Lua user tool scripting | ✅ | ✅ | Implemented `nwcut` object model (`nwcFile`/`nwcStaff`/`nwcItem`/`nwcNotePos`/`nwcOptGroup`/`nwcOptList`/`nwcPlayContext`), embedded plugin actions and standalone `*.nwcut.lua` tools, Tools > User Tool dialog, selection/file modes and undoable apply, external console-tool protocol (stdin/stdout/stderr, exit codes 0/1/99, prompt directives), and unknown-field rejection that disables the offending plugin/tool |
| Built-in tools (Retrograde, etc.) | ✅ | 🚫 | |
| Object Plugin API | ✅ | ✅ | Implemented `*.nwcuser.lua` User objects through the Lua 5.2 runtime and Manage Objects catalog: full 2.75a Object Plugin API hooks, nwcdraw/ntnidx/drawpos/nwcplay/nwcui/nwc.toolbox, StaffSig/Span print auto-insertion, Insert Object, spec-driven Properties dialog, context menus and key/transpose hooks, SMuFL symbol translation for compatible plugins, per-event timeout/caching and script-error containment; all 33 installed corpus scripts load and render in edit/print smoke tests. See `nwc/scripting.md` |
| Marker object | ✅ | ✅ | Parsed, editable, saved, and applied to follow-element rendering (2026-12-31) |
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
| Alt+Enter edit properties | ✅ | ✅ | All rendered model element types have properties dialogs; single selection opens the element dialog, no selection opens Staff Properties via Ctrl+E/Alt+Enter; multi-selection properties are a separate Filtered Properties gap (2026-12-30) |
| Right-click notehead context | ✅ | ❌ | |
| Find (Ctrl+F) / Find Next (F3) | ✅ | ❌ | |
| Filtered Properties (Ctrl+F3) | ✅ | ❌ | |
| Select whole staff | ✅ | ✅ | Shift+Home/Shift+End plus single-staff mouse drag selection (2026-12-30); cross-staff selection intentionally unsupported |

## Display

| Feature | NWC | Macchiato-gui | Notes |
|---|---|---|---|
| Zoom in/out | ✅ | ✅ | NWC 1–25 levels (33–833%), Ctrl+wheel, View menu Zoom In/Out/Zoom…/Reset Zoom, Editor Zoom dialog (2026-12-28) |
| Print Preview | ✅ | ✅ | Modeless dialog with page navigation, zoom/fit, page-format/scale controls, cursor-page open, background pagination, direct print and PDF export (2026-12-30) |
| Print whole score / selected staves | ✅ | 🟡 | Prints all visible staves; ad-hoc selected-staves printing intentionally omitted (use Page Setup Contents visibility to print one/some staffs) |
| Page setup (margins, fonts, etc.) | ✅ | ✅ | Contents/Fonts/Options/Margins dialog plus Print Preview page-format/scale controls; settings applied to print/PDF |
| Staff labels in editor | ✅ | ✅ | |
| Color highlighting | ✅ | ✅ | Element/staff colors via dialogs, theme highlight palette, playback highlight color, and Notes toolbar item-color selector for selection edits and entry default (2026-12-30) |
| Active staff boundary lines | ✅ | ✅ | Active background, outline, and left accent bar; focused staff follows cursor/focus |
| Cross hair / insertion point | ✅ | ✅ | View > Show Crosshair toggle (`C`) draws a cursor-position crosshair across the pane using the Cursor Guide color (2026-12-30) |
| Viewer Mode | ✅ | ✅ | Toggle hides cursor/anchors and applies print visibility; display mode only, input/editing is not blocked (2026-12-30) |
| Bar Number Panel | ✅ | ✅ | Top header with measure numbers, sticky |
| Position indicator with leger lines | ✅ | ✅ | Active-staff left-margin notehead indicator with ledger lines, hidden-notation-compatible cursor pitch indicator and dedicated Cursor Guide theme color (2026-12-30) |
| Multiple document tabs | ✅ | ✅ | Swing JTabbedPane |
| File changed indicator | ✅ | ✅ | Tab title gets `*` and dirty color via `ButtonTabComponent` dirty-change listener |

## Toolbars

| Feature | NWC | Macchiato-gui | Notes |
|---|---|---|---|
| Customizable toolbars | ✅ | ❌ | Fixed toolbar layout |
| Notes toolbar (accidentals, durations, selectors) | ✅ | ✅ | All accidental/duration/dot/articulation/grace/slur/tie/stem/hairpin controls implemented (including courtesy, staccatissimo, marcato); item-color popup selector and NWC-style notehead selector (toolbar button + `Q`) for selection/entry defaults (2026-12-30) |
| Fast insert toolbar | ✅ | ❌ | |
| On-screen piano | ✅ | ❌ | |

---

# 8. File Management

| Feature | NWC | Macchiato-gui | Notes |
|---|---|---|---|
| Open *.nwc | ✅ | ❌ | Only *.nwctxt |
| Open *.nwctxt | ✅ | ✅ | |
| Open native (*.mgz) | ❌ | ✅ | Macchiato-specific score format; NWC does not support it |
| Save *.nwc | ✅ | ❌ | |
| Save *.nwctxt | ✅ | ❌ | |
| Save native (*.mgz) | ❌ | ✅ | Macchiato-specific score format; NWC does not support it |
| Export *.mid | ✅ | ❌ | |
| Export PDF | ✅ | ✅ | Vector PDF via File → Export PDF… and Print Preview Export PDF (PDFBox 3 + Graphics2D; embedded TTF subsets / vector outlines) |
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
| Page-based layout (systems, margins) | ✅ | ✅ | Separate paged print/PDF projection with Print Preview, direct print and vector PDF; editor remains horizontal by design |
| System breaks | ✅ | ✅ | Forced breaks from `Bar.sysBreak` and top-staff `Boundary` `NewSystem` including optional `NewPage`. |
| Page margins | ✅ | ✅ | `PageSetup.margins` applied to paged layout, print/PDF and mirroring; editable in Page Setup |
| Justify printed systems vertically | ✅ | ✅ | Applied to non-final pages with ≥2 systems; final page stays top-packed |
| Right-align last system | ✅ | ✅ | `PageSetup.extendLastSystem` stretches/justifies the final system to the right margin |
| Print 1 staff of a song | ✅ | ✅ | Print scope is the visible staves; hide other staves in Page Setup Contents to print one staff |
| Fit more on printed page | ✅ | ✅ | Print Preview print-time scale presets/custom percentage; changes paginated layout/rendering without mutating `PageSetup.StaffSize` or editor zoom |
| Change print staff size | ✅ | ✅ | Page Setup `StaffSize` plus Print Preview print-time scale percentage/presets |
| Print to PDF | ✅ | ✅ | File → Export PDF and Print Preview Export PDF produce vector PDFs via PDFBox |

---

# 10. Keyboard Shortcuts Parity

| Feature | NWC | Macchiato-gui | Notes |
|---|---|---|---|
| Number keys for duration | ✅ | ✅ | Via `SelectNoteDurationAction` |
| Arrow keys for navigation | ✅ | ✅ | Via `CursorMoveAction` |
| Shift+←/→ / Ctrl+Shift+←/→ / Shift+Home/End selection | ✅ | ✅ | Via `Select*Action` (2026-11-21) |
| Ctrl+Enter / Ctrl+Backspace | ✅ | ✅ | Chord add/remove |
| F2 staff properties | ✅ | ✅ | F2 opens active staff Properties; Ctrl+E/Alt+Enter with no selection also opens it |
| F3 Find Next | ✅ | ❌ | |
| F5 Play/Pause | ✅ | ✅ | |
| F6 / Esc Stop | ✅ | ✅ | |
| F11 Viewer Mode | ✅ | ✅ | Via toggle action |
| Alt+Enter edit | ✅ | ✅ | All currently rendered element types; Ctrl+E with no selection edits staff properties; multi-selection uses Filtered Properties (missing) |
| Ctrl+F Find | ✅ | ❌ | |
| Ctrl+L Lyrics | ✅ | ✅ | Opens LyricsDialog with Configuration + Lyric 1..8 tabs (2026-12-28) |
| Ctrl+G Go to Bar | ✅ | ✅ | Prompts for measure number and moves cursor right of the target barline (2026-12-31) |
| Space rest entry | ✅ | ✅ | Direct rest entry with current duration/dots (no dialog), cursor advances after insert (2026-12-29) |
| Ctrl+B Beam | ✅ | ✅ | Selection beam toggle/split/merge with grace-skip, rest gaps, and malformed recovery (2026-12-29) |
| Ctrl+T Tuplet | ✅ | ✅ | 2 selected -> 2-on-3 duplet; 3 selected -> 3-on-2 triplet; rest-safe edit/undo (2026-12-29) |
| Most note entry via keyboard | ✅ | 🟡 | Numbers (0-6) + accidentals (7-9), +/- duration steps, dot, Enter note, Space rest, Ctrl+Enter chord member, Ctrl+Backspace remove, articulation/slur/tie/beam/tuplet shortcuts, Shift+Up/Down stems done. Missing: `h` chord-combination selector popup (not a current priority). |

---

# Summary by Category

Counts are derived from the feature tables above. `Full %` counts only ✅ features; 🟡 partial features are shown separately, 📋 planned features remain in the denominator as not yet implemented, and 🚫 out-of-scope features are excluded from the denominator.

| Category | Features | ✅ Full | 🟡 Partial | ❌ Missing | 📋 Planned | 🚫 Out of scope | Full % |
|---|---:|---:|---:|---:|---:|---:|---:|
| Notes & Rests | 15 | 13 | 0 | 2 | 0 | 0 | 87% |
| Accidentals | 6 | 6 | 0 | 0 | 0 | 0 | 100% |
| Articulations & Expressions | 17 | 17 | 0 | 0 | 0 | 0 | 100% |
| Staff & System Features | 17 | 13 | 1 | 3 | 0 | 0 | 76% |
| Bar Lines & Repeats | 8 | 4 | 3 | 1 | 0 | 0 | 50% |
| Lyrics | 6 | 5 | 1 | 0 | 0 | 0 | 83% |
| MIDI & Playback | 19 | 9 | 3 | 7 | 0 | 0 | 47% |
| User Tools, Scripting & Plugins | 6 | 3 | 1 | 1 | 0 | 1 | 60% |
| Navigation & Editing | 13 | 8 | 1 | 3 | 0 | 0 | 62% |
| Display | 13 | 12 | 1 | 0 | 0 | 0 | 92% |
| Toolbars | 4 | 0 | 1 | 3 | 0 | 0 | 0% |
| File Management | 15 | 5 | 0 | 10 | 0 | 0 | 33% |
| Page & Score Layout | 9 | 9 | 0 | 0 | 0 | 0 | 100% |
| Keyboard Shortcuts Parity | 16 | 11 | 3 | 2 | 0 | 0 | 69% |

---

# Implementation Notes and Remaining Gaps

## Detailed Notation Element Notes

- **Chord rendition**: `NoteEditorBuider` iterates both primary (`getPositionCount()`) and secondary (`getPosition2Count()`) chord positions; `ChordLayout` handles second voicing offsets and accidental collision avoidance.
- **Articulations**: Staccato, Staccatissimo, Tenuto, Accent, and Marcato are parsed, rendered via `ArticulationItem` (SMuFL glyphs, Gould stacking order, stem-side placement), and played with corresponding duration/velocity treatment. Grace notes use zero written time, small noteheads, and grace-specific MIDI duration. Editing exposes Staccato (`,`), Tenuto (`_`), Accent (`!`), and Grace (`=`); Staccatissimo and Marcato are rendered/played but lack dedicated toolbar actions.
- **Slurs and ties**: Parsed from `Opts:Slur`/`Opts:Tie` and per-pitch `^` markers, linked in `NoteEditorBuider`, and drawn as tapered Bézier arcs (`SlurTieArc`); MIDI honors slur full-value and tie merging. Editing supports selection toggles, armed next-entry state, and chord-member ties. Known limitation: no collision avoidance; arcs are skipped under clip culling.
- **Additional note/chord options**: `ArticulationsOnStem` and `Lyric=Never`/`Always` are parsed and round-tripped through `.mgz`. `ArticulationsOnStem` is stored/editable but not yet applied by rendering; lyric syllable mode is honored by `LyricPlanner`.
- **Beams and tuplets**: `Ctrl+B` (`BeamAction`) toggles/splits/merges beam groups across selected flagged notes/chords (grace notes skipped in mixed selections, rest gaps allowed; several involved groups un-beam first before a subsequent key merges). `Ctrl+T` (`TupletAction`) chooses a 2-on-3 duplet for 2 equal normal rhythmic elements or a 3-on-2 triplet for 3, with rest-safe bracket/beam-number rendering, chord `duration2` consistency, exact complete-group toggle-off, explicit `tupletTime` `.mgz` ratio persistence with legacy fallback, and shared `DurationTiming` layout/playback scaling.
- **Note attributes, stems, and entry**: `Space` directly enters a rest using the current duration and dot state (no dialog) and advances the cursor after it, matching `Enter` note entry. Single/double augmentation dots parse, render, save, play, and edit via toolbar buttons and `.`/`:` shortcuts. Grace and Staccato/Tenuto/Accent have toolbar buttons, shortcuts, armed next-entry state, and selection toggles. `Shift+Up/Down` toggles selected notes/chords or the global insert stem/beam direction; `Ctrl+Shift+Up/Down` moves selected elements by priority notes > other elements > rests > barlines (barlines cycle `BarStyle`); `Ctrl+Up/Down` moves the cursor by an octave. `Enter` directly inserts a note through `EnterNoteAction` / `ScoreEditor.enterNote()`; `NoteDialog` is for Properties editing. `Ctrl+Enter` adds chord members.
- **Properties and insert dialogs**: All currently rendered element types have Properties dialogs via `Alt+Enter` / `Ctrl+E`, with Placement/Visibility tabs where applicable; with no selection, the same action opens Staff Properties (General, Visual, Midi, Instrument tabs). Staff Properties and Instrument Change share `InstrumentPanel`, backed by one globally selected `.nwcitree` list (bundled General MIDI default, `Change List…` browser in the configured folder). Rest entry (`Space`) inserts directly without a dialog, with `RestDialog` used for Properties editing via `Alt+Enter`/`Ctrl+E`; insert actions also exist for Bar (`Tab`, decorated-bar dialog), Multi-measure Rest (`M`), Clef (`C`), Dynamic (`D`), Dynamic Variance (`Y`), Key Signature (`K`), Tempo (`T`), Time Signature (`G`), Special Ending (`S`), Sustain Pedal (`U`), and the generic element dialogs.
- **Lyrics**: Settings and up to 8 lines parse; `LyricTokenizer` handles hyphens, whitespace, `_` skip tokens, punctuation and Unicode. `LyricPlanner` attaches to eligible notes/chords with Default/Always/Never; `StaffEditor` renders above/below with layout-reserved syllable/word/hyphen widths and staff-height reservation; `Ctrl+L` / `LyricsDialog` edits with undo and `.mgz` round-trip. MIDI/karaoke lyric import/export and title-page Lyricist layout remain out of scope.
- **Dynamics and tempo markings**: `|Dynamic|`, `|DynamicVariance|`, graphic hairpins, `|Tempo|`, and `|TempoVariance|` parse, render, save, edit, and drive existing MIDI automation paths. `DynamicVariance` and hairpins drive velocity/channel-volume ramps; `TempoVariance` non-pause styles drive linear tempo ramps between surrounding `Tempo` marks. `|MPC|` parses, round-trips, edits, and drives staircase/absolute MIDI controller, tempo, and pitch-bend automation. Pause delay metadata is stored; actual pause playback delay and `Rinforzando`/`Sforzando` MIDI ramps remain follow-ups.
- **Text expressions**: `|Text|` parses (`Text`, `Font`, `Scale`, `Justify`, `Placement`, `Pos`, `Wide`, `Visibility`, `Color`), renders via `TextElement` with bundled/page fonts, saves in `.mgz`, inserts via `X`/`TextDialog`, and edits through Properties. Lyrics are handled by the dedicated lyrics system.
- **Special endings**: `|Ending|` parses and round-trips in `.mgz`; `EndingElement` renders a first-measure bracket and number with NWC label conventions (`1.2.3.4.`), closed-bracket right hook, optional non-NWC text override, and muted/hidden `D` for D.S./D.C. Insert/edit works (`S` / Properties); playback iteration filtering remains unimplemented.
- **Printing and page layout**: The editor remains an infinite horizontal canvas by design; Print Preview, direct printing and vector PDF export use a separate deterministic paged projection (`gui.print`, see `knowledge/architecture/printing-and-page-layout.md`). `Boundary` formatting objects are supported end-to-end: parsed/modeled/`.mgz`, edit-only editor markers, forced system/page breaks, shared-time gap spacing, per-system staff boundary offsets, and collapsible printed staff subsets.

## Playback, MIDI Options, and Ports

- **Start-point configuration**: `PlayFrom` supports beginning, insertion point, current measure, and 1/2/3 measures back; `ScoreEditor.getPlaybackStartTick` resolves focused cursor/measure ticks and `PlaybackStartResolver` clamps at staff start.
- **Start countdown**: `ApplicationOptions` stores a non-negative tick count (no 60 cap) and `PlayShowCountdown` (default on); `PlaybackCountdown` resolves tick timing from the first `Tempo` (default 60 BPM quarter) and `MidiOptionsPanel` exposes the tick spinner plus Show countdown checkbox. `CountdownController` uses a monotonic daemon scheduler with exact deadline playback start and coalesced EDT snapshots; `CountdownOverlay` shows a huge theme-aware numeral with cached shadow/glow sprite, ring pulse, per-tick fade and final fade-out, degrading visual quality if painting lags. Pause/stop/focus-policy/error cancel and hide it; zero disables countdown; resume continues without a new countdown.
- **Play notes on entry**: Keyboard-entered notes/chords preview via `MidiNotePreview` using focused staff device/channel, active clef/key, and current dynamic velocity. Disabled under `While Playing` port usage or when the option is unchecked.
- **Port usage policy**: `MidiPortManager` owns configured ports under `Always`, `While Active`, or `While Playing`; focus loss stops playback/releases under `While Active`; pause/stop/finish releases under `While Playing` and resume reopens at saved tick.
- **Start-state restoration**: `PlaybackStartSetup` restores bank select/program change, latest control changes, current tempo, and already-sounding notes at non-zero start tick; `PlayerSequencerMessageVisitor` filters earlier events.
- **MIDI dynamics/automation**: Dynamic overrides and `DynamicVariance`/hairpin ramps feed `AutomationTimeline`/`DynamicAutomationPlanner`; MPC objects drive controller/tempo/pitch-bend curves through `MpcAutomationPlanner`. MIDI import/export, recording/echo, and a note-chase disable option remain unimplemented.

## Page Setup, Bundled Fonts, and Text Details

- **Page Setup**: `File > Page Setup…` (`PageSetupAction`) edits a working copy with Contents, Fonts, Options, and Margins tabs; OK commits via undoable `EditPageSetup`, Cancel/Escape discards. Print Preview exposes page-format, paper/orientation/DPI, margin-aware layout and print-scale controls; page-format changes from preview commit as undoable edits on close.
- **Model/persistence**: `PageSetup` includes `allowLayering`, `notationTypeface`, `marginUnits`; all 12 font styles have bundled defaults; nwctxt parses `AllowLayering` and `Zoom`; `.mgz` round-trips all fields including `Text` and score zoom level.
- **Bundled fonts**: Linux Libertine O (Regular/Italic/Bold/Bold Italic) and EB Garamond (Regular/Italic/Bold), OFL, under `src/main/resources/fonts/text/`. `ScoreFonts` resolves bundled faces first, falls back to system families, then Linux Libertine O / serif. PDF/printing loads OTF/CFF fonts through the per-user converted-TTF cache (no modified fonts distributed).
- **Element typography**: text-bearing elements use Page Setup styles (StaffItalic for dynamic text, StaffBold for tempo/ending/header text); `StaffSize` drives notation base size; `TextElement` uses configured style, scale, justify, placement, visibility, color and preserve-width/anchor behavior.
- **Contents behavior**: hidden staff properties are persisted, excluded from editor painting/labels and omitted from the printed staff subset; `AllowLayering` gates staff layering. Printing/PDF use the printed visible staves only.

---
# What Macchiato-gui Does Better Than NWC

- **FOSS**: Open source, cross-platform (Linux), no license cost
- **Modern Java**: Runs on Java 21, not Windows-only
- **SMuFL/Bravura**: Uses industry-standard music font with proper glyph positioning
- **Constraint-based layout**: Sophisticated automatic spacing (when it works)
- **Dirty-rect playback**: Optimized repaint during MIDI playback (2026-08-31)
- **Sticky clef/key reminder**: Overlay on scroll keeps context visible (2026-08-31)
- **Animated tempo-based countdown**: First-tempo tick timing, show/hide option, precision scheduler, and degrades gracefully under load (2026-12-29)
- **Selection-aware beam/tuplet editing**: Includes non-NWC 2-on-3 duplets and rest-safe bracket rendering on the same `Ctrl+B`/`Ctrl+T` shortcuts (2026-12-29)
- **FlatLaf look & feel**: Modern UI theming

# What Requires Significant Effort (No Near-Term Priority)

These are large features that need dedicated design and implementation cycles. Nothing here is technically impossible — it's just work.

- **Save / write back to nwctxt** — needs edit→model serialization, file I/O wiring
- **MIDI import/export** — SMF parsing and generation, track mapping
- **Recording from MIDI keyboard** — real-time MIDI input handling, quantization
- **NWC binary (*.nwc) read support** — reverse-engineering or using a converter

# Lua Plugins / Scripting

NWC's Lua user tool and Object Plugin API ecosystem is extensive and valuable. It is the compatibility path for existing NWC `User` objects, `*.nwcuser.lua` plugins, and `nwcut`/console user tools, and it enables script-driven notation edits, custom rendering, and MIDI-producing objects. Macchiato implements the NWC Lua 5.2 compatibility layer: LuaJ runtime, lossless nwctxt line DOM, User object lifecycle, Manage Objects plugin manager, sandbox/timeout guards, SMuFL symbol translation, and embedded/standalone/console user tool support.

A Macchiato-to-Lua bridge or DSL interoperability layer can follow after NWC parity; it is not a substitute for the NWC-compatible runtime. It is documented as an optional follow-up, not part of NWC parity.

**Status**: Implemented (2026-12-31). API details, discovery rules, safety model, fixtures, differences, and follow-ups live in `nwc/scripting.md`; the completed implementation plan is `plans/completed/2026-12-31-lua-scripting-nwc-parity.md`.

---

*Sources: NWC version history, FAQ, product pages; Macchiato-gui roadmap.md, log/*.md, source code*
