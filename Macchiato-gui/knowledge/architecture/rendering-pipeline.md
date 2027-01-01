---
type: Architecture
title: "Macchiato-gui — Rendering Pipeline"
description: "Paint path from Swing repaint through staff content, positioned elements, headers, and viewport overlays, with clipping and dirty-rect updates."
---

# Paint overview

Rendering is immediate-mode Swing painting on the event dispatch thread. The
`ScoreEditor` paints the visible clip through layered passes; the enclosing
`ScoreReminderViewport` paints the sticky clef/key reminder overlay after the
score; the bars header and staves header are column/row header components of
the `JScrollPane`.

```mermaid
flowchart TD
    REPAINT["repaint() or repaint(dirtyRect)"] --> EDT["Swing EDT calls ScoreEditor.paintComponent"]
    EDT --> BACKGROUNDS["StaffEditor.drawBackground"]
    BACKGROUNDS --> GROUPINGS["drawStaffGroupings: braces, brackets, connected bars"]
    GROUPINGS --> CONTENT["StaffEditor.drawContent per staff"]
    CONTENT --> STAFF_LINES["drawStaff"]
    STAFF_LINES --> SELECTION["Selection band fill"]
    SELECTION --> ELEMENTS["Element.draw with clip culling"]
    ELEMENTS --> HAIRPINS["Hairpins and lyrics"]
    HAIRPINS --> CURSOR["Cursor.draw"]
    CURSOR --> VIEWPORT["ScoreReminderViewport.paint"]
    VIEWPORT --> OVERLAY["paintReminderOverlay using ClefKeyCache"]
    GROUPINGS --> HEADERS["Bars header + staves header paint"]
```

# Layout and paint handoff

`ScoreEditorLayoutScheduler` owns the single daemon layout executor, coalescing
flags (`layoutRunning` / `layoutDirty`), compute lock, and warm-up wait.
`ScoreEditor` remains responsible for the EDT-side layout apply hook and
consults `ViewportAnchorController` for the viewport snapshot/restore:

```mermaid
flowchart TD
    START["EDT: computePreferredSize"] --> SNAP["ScoreEditor.snapshotLayoutState (viewport anchor + viewer mode + zoom)"]
    SNAP --> WORKER["LAYOUT_EXECUTOR: createLayout + ScoreLayout.solve"]
    WORKER --> APPLY["EDT: ScoreEditor.applyLayoutResult"]
    APPLY -->|viewer mode or zoom changed| DROP["Discard stale result; rerun if dirty"]
    APPLY -->|still current| PAINT["Apply layout + sizes, revalidate, restore viewport anchor, repaint"]
    PAINT --> LOG["Log EDT dispatch / worker / EDT apply timings"]
```

Edits arriving while a solve is in flight set `layoutDirty` and trigger one
follow-up solve after the current EDT apply completes. `lockCompute()` defers
requests until `unlockCompute()`; `warmUpLayout()` runs the initial pass from a
worker thread and waits for settlement.

# ScoreEditor paint passes

`ScoreEditor.paintComponent` enables antialiasing and text antialiasing,
fills the clip background, and then:

1. Draws each visible staff's background band when it intersects the clip.
   The focused staff gets the active background and left accent bar in edit
   mode; other staves get the inactive background. Layering mode suppresses
   redundant fills for layered staves.
2. Computes `StaffGrouping` and draws braces, brackets, and connected barlines
   in their assigned left-hand columns. Connected barlines stretch the barline
   glyph across staff gaps, including dashed barline tiling.
3. Creates one `ScoreDrawContext` scratch map for the paint pass and calls
   `StaffEditor.drawContent` for each staff intersecting the clip.
4. Draws the cursor last. In viewer mode the cursor is hidden.

# Staff content

```mermaid
flowchart TB
    START["StaffEditor.drawContent"] --> CLIP["Read Graphics2D clip bounds"]
    CLIP --> BAND["Optional selection band behind elements"]
    BAND --> LOOP["Walk elements in position order"]
    LOOP --> CULL{"PlayHighlight.elementNeeded?"}
    CULL -->|no, can break| STOP["Stop scanning off-screen right"]
    CULL -->|no, maybe spanning group| SKIP["Skip element, keep scanning"]
    CULL -->|yes| DRAW["elt.draw(...)"]
    DRAW --> LOOP
    LOOP --> EDGE["Draw hairpins and lyrics"]
```

`StaffEditor` holds the staff bounds (`x`, `y`, width, height), the element
list, hairpins, lyrics, and the current clef/key cache instance. `StaffGeometry`
computes line count/glyph name, staff top/bottom/center/origin, position Y,
lyrics extra height, and group-indent/left-margin geometry, and tiles the staff
line glyphs with clip-based start/end culling; `StaffEditor` keeps public
delegating accessors for layout and drawing callers. Drawing includes staff
lines, selection band, elements, hairpins, and lyric lines/hyphens. Culling
uses `PlayHighlight.elementNeeded` and `canBreak`; spanning elements such as
beams and multi-bar rests use their group span so partly visible groups still
draw.

# Positioned musical elements

`PositionedMusicalElement` is the main timed view element. It contains
`PositionedMusicalItem`s (noteheads, rests, articulations) split into up-stem,
down-stem, and rest groups. Before drawing it calls `refreshLayout(zoom)`,
which lazily recomputes its internal geometry for the current zoom via the
compute-only `PositionedMusicalElementConstraintsSolver` and `ChordLayout`
(deterministic stem/accidental/notehead layout, no iterative solve pass).
Accidentals are drawn left of the element anchor; `getLeftOverhang` reports
that extent so layout reserves space instead of letting accidentals collide
with preceding rests, text, or chords. `NoteHeadItem` renders all five
`Accidental` glyphs plus parenthesized courtesy accidentals; a tied
continuation with no stored accidental has no accidental to draw, while an
explicit accidental on a tied note is drawn normally (there is no hidden
accidental display mode). It also maps `NoteheadShape` to SMuFL glyph variants:
standard duration heads, X, open-diamond harmonic, slash non-pitched, diamond,
and Aikin 7-shape noteheads 1-7; `BLANK` suppresses the glyph draw while keeping
its layout width/stem. Drawing then proceeds through:

1. Ledger lines for the chord.
2. Noteheads/rests on each side at their solver offsets.
3. Stems with flags and beam geometry (`MusicalElementsGroup` from the editor
   builder; viewer mode counts only visible members so hidden notes do not
   break beam/tuplet completion).
4. Articulations, tuplets (bracket/number from group bounds across notes/chords/rests, or beam-aligned number when the tuplet matches a beam group; glyph uses the written count, e.g. `2` for a duplet or `3` for a triplet), slurs/ties, and grace-note geometry.
5. Selected or playing color override (`ThemeColor.PLAY_HIGHLIGHT` while
   playing).

Visibility is resolved by pure `VisibilityResolver` using viewer mode, staff
index, and staff count: editor mode always paints elements, using
active/inactive hidden-notation colors for `NEVER` or contextually non-printable
items so they remain selectable/editable; viewer/print mode omits non-printable
items and returns zero preferred width. `TOP_STAFF` is staff index 0,
`SINGLE_STAFF_PRINTS` approximates single-staff print with `staffCount == 1`,
and `MULTI_STAFF_PRINTS` requires multiple staves. Hidden styling takes
precedence over per-notehead custom color overrides, and auxiliary group
rendering ignores hidden members in viewer mode.

Other element classes render timeless notation and expression marks: bars,
clefs, key/time signatures, multi-bar rests, tempo and tempo variance, dynamics
and dynamic variance, hairpins, endings, text, sustain pedals, instrument
changes, MPC objects, and `UserObjectElement` for `|User|` objects.

`UserObjectElement` delegates width and drawing to `PluginRuntime` and cached
`UserObjectElement` state. `setStaff` computes the plugin width once for the
render target (`edit`/`view`/`print`) and caches it per element; layout and
`getPreferredWidth` never enter Lua. Drawing runs through the `nwcdraw` host
bridge in edit/view/print targets, including page-level `PageRenderContext`
geometry for `PageTxt`/`PageTxtMaestro` and StaffSig/Span auto-inserted copies
on later systems. Edit mode draws the tear-drop anchor and, when width is
reserved, a dashed width line; viewer/print omit both. Timed-out plugin draws
fall back to the editor placeholder/no ink and cache the timeout on the element
until rebuild; script errors and missing/disabled plugins use the same safe
placeholder path without throwing through paint. NWC-compatible plugins map
`StaffSymbols`/`StaffCueSymbols` glyphs through `NwcSymbolMap` to bundled
Bravura SMuFL; incompatible plugins skip symbol translation.

`ClefElement` and `KeySignatureElement` also support the reminder overlay
drawing paths.

# Overlays and headers

- **Sticky clef/key reminders**: `ScoreReminderViewport.paint` calls
  `ScoreEditor.paintReminderOverlay` after the viewport paints the score, so
  the overlay stays viewport-fixed and is not copied by the viewport's
  backing-store blit scroll. `StaffEditor.drawReminderOverlay` uses the
  per-staff `StaffClefKeyCache` (binary search over clef/key change positions,
  invalidated after layout/edits) and draws translucent clef/key copies when
  the real ones have scrolled off-screen left.
- **Bars header**: `ScoreEditorBarsHeader` derives bar lines, bar models, and
  measure numbers directly from the focused staff's `StaffEditor.getBars()`
  using the shared `MeasureCounter` (skipping the leading dummy entry rule and
  excluded bars). It refreshes via `updateForStaff(StaffEditor)` on every focus
  change (`ScoreEditor.focusStaff`, covering keyboard navigation, mouse clicks,
  and initial/restored focus) and after layout apply before the viewport anchor
  is restored. Staves with misaligned measures therefore keep independent
  header layouts. The editor header always draws measure numbers;
  `PageSetup.BarNumbers` selects the optional plain/circled/boxed decoration
  and controls printed measure numbers.
- **Staves header**: `ScoreEditorStavesHeader` paints staff labels, selecting
  the full label or abbreviation to fit the header width. Both headers are
  JScrollPane headers and paint only their intersecting clip band.

# Viewport overlay

`ScoreEditor.paintReminderOverlay` is invoked by `ScoreReminderViewport` after
the score paint pass and is viewport-fixed across scrolling. It draws sticky
clef/key reminders, the translucent active-staff position indicator with ledger
lines, and the optional View > Show Crosshair guide at the edit cursor position;
the indicator and crosshair use `ThemeColor.CURSOR_GUIDE`.

# Drawing geometry and flag records

Private drawing helpers use named geometry/flag records instead of long
primitive parameter lists: `ViewportBounds` clamps `PlayHighlight.clampView`;
`StaffGroupGraphics` carries the brace/bracket column context;
`InsertChoices.PreviewFrame` carries dialog preview graphics/dimensions/colors;
`PositionedMusicalElement` uses `StemGeometry`/`StemFlags`,
`ArcDrawRequest`, and a record `BeamPosition`, while `StemSide` and
`StemPresence` replace boolean stem/articulation flags.

# Fonts and glyphs

`MusicFont` loads the bundled Bravura SMuFL font and its metadata
(`glyphnames.json`, Bravura metadata), providing glyph lookup, glyph bounding
boxes, advance widths, and engraving defaults at a given zoom. `ScoreFonts`
resolves page-setup font styles to AWT fonts, preferring bundled Linux Libertine
O and EB Garamond files before falling back to system families. Zoom combines
page setup staff size (`baseZoom`) with the editor zoom level.

View elements no longer depend on the whole `ApplicationContext` where only the
music font is needed. The positioned note/rest family
(`PositionedMusicalElement`, `AbstractPositionedMusicalItem`, `NoteHeadItem`,
`RestItem`) and the timeless notation/expression family (`BarElement`,
`ClefElement`, `KeySignatureElement`, `TimeSignatureElement`, `TempoElement`,
`DynamicElement`, `TempoVarianceElement`, `DynamicVarianceElement`,
`MpcElement`, `SustainPedalElement`, `TextElement`, `EndingElement`,
`InstrumentChangeElement`, `MultiBarRestEndElement`) take a `MusicFont`
directly. Ties are linked by `SlurTieLinker` only when source and target have matching
staff positions; all-position legacy ties still require matching anchors, and
clefs between source and target produce broken tie stubs. Tie direction and
per-pitch pairing live in `PositionedMusicalElement.drawSlurTies` /
`SlurTieArc`, with tests covering same-pitch, mismatched, and broken cases.

`NoteEditorBuider` and `StaffEditor` remain the composition points
and pass their `MusicFont`; text fonts and theme colors are still resolved
through the staff/theme collaborators. `MultiBarRestStartElement` still takes
`ApplicationContext` because it consults viewer-mode toolbar state and builds
nested multi-bar view elements; other remaining uses are app-scoped rather
than mechanical constructor churn.

Element construction metadata is also named instead of positional:
`ElementStyle` groups `color`/`visibility`/`wide` for element superclass
construction, `PositionedMusicalElement.LayoutSpec` groups stem/layout extras,
`NoteHeadSpec` (via its builder) replaces the long notehead constructors,
`AccidentalMark` encodes none/normal/courtesy display, `GraceKind` replaces
normal/grace booleans, and `ArcPlacement` names forced slur/tie direction.

Toolbar note icons share `NoteGlyph` geometry: 26x32 icon, 18pt
`noteQuarterUp` on the same 20x26/baseline-20 grid as the duration, slur/tie,
and stem-direction icons; notehead center `y+22`, stem top `y+7.5`, and a
`0.75f` notehead stem. `NoteheadIcon` renders each `NoteheadShape` (including
double-notehead Non-pitched/Diamond, dashed Blank contour, and stem-down alt
fa) and is shared by `NoteheadButton` and `NoteheadMenu`.
Non-preserve-width elements additionally draw edit-mode anchors using the
hidden-notation color; `Editor` options control the custom right-arrow
expression pointer and expression/object anchor sizes, while viewer mode omits
anchors. Song metadata (`SongInfo`) is edited through the Ctrl-I File Info
dialog and is not painted into the score canvas.

# Printing and page rendering

Printing/PDF use a detached reader-mode view built through the same element
renderers but a fixed `ScoreViewContext` (`PrintViewContext`): print zoom,
fixed `PrintColorPalette`, printed-staff visibility/index, no editor state.
`PageRenderer.paintPage(Graphics2D, PrintPage, PrintSettings)` paints complete
paper pages (white page, staff lines/groupings/barlines, solved events,
hairpins/lyrics, bar/page numbers, title block, separators, cross-system
stubs); `PrintPreviewDialog`, `PrintDocumentPrintable` and `PdfExporter`
consume this single page renderer. See
`architecture/printing-and-page-layout.md` for the full pipeline, layout
records, coordinate model and output adapters.

# Repaint and scrolling performance

- Only dirty rectangles are repainted for selection, playback, cursor, and
  focus changes; `PlayHighlight` provides union/dirty-rect helpers and group
  spans.
- **Out-of-staff and page clipping**: `StaffEditor.drawContent` and
  `ScoreEditor.paintComponent` paint elements extending outside the staff band
  using `getVerticalDrawExtent`/`getVerticalPaintBounds`, and `PlayHighlight`
  dirty-rect unions include those extents. `PageRenderer` uses a full-page clip
  plus `PageRenderContext` so out-of-staff and page-level plugin drawing are not
  clipped to system bands. Rebuilds suppress cursor/selection repaints until
  layout apply and discard stale worker results so plugin width changes remain
  stable during repaint. Playback timestamps are queued by `PlaybackHighlightController`, which
  flushes one EDT pass per batch, unions `StaffEditor.applyPlayingAt` dirty
  rectangles, optionally advances the viewport in the jump zone, and clears
  dirty state via `StaffEditor.stopPlaying` on stop.
- The score uses `JViewport.BACKINGSTORE_SCROLL_MODE` (blit scrolling) and
  clip-based culling rather than a full-score bitmap.
- Zoom, viewer mode, and layout changes trigger coalesced relayout;
  `ViewportAnchorController` snapshots the focused staff, vertical position in
  staff, and pinned bar X on the EDT before the solve, then restores them on
  the EDT apply together with mouse-anchored zoom points and cursor/focused
  staff visibility scrolling.
- On score load/editor realization, `ScoreEditor` requests a pointer reveal
  after layout; `ViewportAnchorController.revealPointer` scrolls the viewport
  so the cursor and focused staff are visible and flash-highlights the cursor.
  Saved UI caret positions are restored exactly before the initial solve so
  the reveal lands on the loaded pointer, and initial editor construction
  suppresses `addStaff` focus scheduling so restored focus/caret are not
  overwritten. For NWC `.nwctxt` loads, the model `Editor` metadata
  (`ActiveStaff` 1-based, `CaretIndex` clamped view element index, `CaretPos`)
  initializes the focused staff/caret after layout; initial focus is set before
  the first solve and the bars header is refreshed from the focused staff after
  layout apply.
- `SelectionManager` derives selection membership from indices (no per-element
  flags), keeping selection changes constant-time; see
  `architecture/selection-model.md`.
