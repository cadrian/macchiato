---
type: Log
title: "2026-09-04 — Staff groupings: orchestral bracket, grand staff brace, connected bars"
description: "The WithNextStaff flags (Bracket, Brace, ConnectBars, Layer) were parsed since the staff-properties work but only Layer was consumed. "
---


The `WithNextStaff` flags (`Bracket`, `Brace`, `ConnectBars`, `Layer`) were parsed since the staff-properties work but only `Layer` was consumed. This change surfaces the other three in the score rendering (per the agreed scope: display only — the Staff menu checkboxes stay disabled, no music modification).

# Design decisions
- **`StaffGrouping`** (new, `gui.editor`): pure computation from per-staff flags — a flag on staff `i` links it to `i+1`; consecutive flags chain, so a group is `i..j` where staves `i..j-1` all carry the flag (a flag on the last staff is ignored). Groups are also described in *band* terms (a band = maximal run of staves layered on the same vertical area; in edit mode every staff is its own band, so the computation is mode-transparent via `isLayeredWithNext`). Unit-testable without Swing (`compute(boolean[], boolean[], boolean[], boolean[])`).
- **Column assignment for symbol X positions**: braces are assigned first (so a brace is always innermost, closest to the staves), brackets after; a group gets the smallest column ≥1 not used by an already-placed *overlapping* group (overlap on band ranges, inclusive). This makes both nesting and the (strange but tolerated) **interleaved** case — e.g. bracket 0-1, brace 1-2, bracket 2-3 — render without collisions: every vertically-overlapping symbol gets its own horizontal slot. Disjoint groups may share a column.
- **Layered-stave semantics**: a group's pixel extent is `min(topY) .. max(bottomY)` over its member staves, so a group that starts or ends inside a layered band spans the whole band; two staves layered into one band connected by a brace produce a brace around the shared band. For `ConnectBars`, the connector is only drawn across *distinct* bands (between staff `k`'s bottom line and staff `k+1`'s top line when they are not layered together) at each barline X of the upper staff (`StaffEditor.getBarPositions`, from `BarElement` positions).
- **Left indent**: `ScoreLayout` reserves `maxColumn * 2.3 staff spaces` (`GROUP_COLUMN_WIDTH`) of extra left margin (set on each `StaffEditor.groupIndent`, added to `drawStaff`'s margin start and to `setMinSlicePositions`' initial X) so symbols sit left of the clef instead of colliding with content.
- **Rendering** (`ScoreEditor.paintComponent`, new `drawStaffGroupings` pass before content): brace = Bravura `brace` glyph scaled *proportionally* (both dimensions, per SMuFL implementation notes) to the group height around its baseline; bracket = `bracketTop`/`bracketBottom` terminals (drawn so the curled tip lands at the group's outer staff line, verified against Bravura's wedge-shaped terminals) joined by a stroked vertical line (0.16 space thick); connectors = 0.16-space vertical lines at barline positions. Clip-rect culled like the other passes.
- **Grand staff brace labels** (user rule): if more than one staff of a brace group has a label, only the *first* one is kept and it is drawn **vertically centered on the brace**. `ScoreLayout.setSizes` now runs a dedicated label pass after geometry: it computes the first labeled staff of each brace group, sets a `labelYOverride` on it (brace midpoint), and calls the new `ScoreEditorStavesHeader.clearLabel` for the suppressed staff entries (needed also to erase stale entries from a previous layout).

# Verification
- `TestStaffGrouping` (new): chains of 2+ staves, last-staff flag ignored, brace+bracket coexistence (brace col 1 / bracket col 2), interleaved groups, layered-band collapse, group ending on a layered staff spanning both bands, braceGroupOf, connectBars independence. 10 tests.
- Headless render checks (temporary harnesses, not committed): pixel probing of `/tmp` PNGs confirmed bracket stem + terminals at the expected X column and Y extent, brace ink in the innermost column stretched over the group, barline connectors drawn in the inter-band gaps only, label centered at the brace midpoint (222.7 = (167.6+277.8)/2) with the second label suppressed, and correct band/column computation in viewer mode with layered staves.
- `mvn -pl Macchiato-gui test`: 170 tests, 0 failures.

# Known limitations / future work
- Bracket `bracketTop`/`bracketBottom` placement assumes the terminal curl tip at the outer staff line (verified on Bravura 3.x metadata bboxes); a font with mirrored terminals would need `reversedBracketTop/Bottom`.
- Barline connectors use the upper staff's bar positions only (staves are on a shared time grid, so they coincide).
- Symbol color is the score foreground; per-staff colors are not mixed into multi-staff symbols.
- Menu actions (toggle bracket/brace/connectBars on the focused staff) deliberately not wired: no music modification for now.

# Follow-up (same day): brace label centering + seamless bar connectors
User feedback on the first pass: the brace label sat too low, and the ConnectBars connectors showed visible seams against the staves' barlines.

- **Label centering**: `ScoreEditorStavesHeader.drawLabel` drew the text baseline at `labelY + ascent`, which pushes the glyph block half a line below the target. The baseline is now `labelY + (ascent - descent) / 2`, i.e. the glyphs' visual block is truly centered on the label Y (the brace midpoint for grouped labels, the staff midline for plain labels — both were previously too low by `(ascent+descent)/2`). Measured headlessly: "Piano" label ink center 222.5 px vs brace midpoint 222.7 px.
- **Seamless connectors**: the old connector was a stroked `Line2D` at the unrounded bar X with an arbitrary 0.16-space width — up to half a pixel off the barline's actual ink and of different thickness. Now `BarElement.getVerticalStrokes(zoom)` rasterizes the barline glyph (cached per font+glyph string) and scans for columns whose ink covers ≥90% of the staff height (the tolerance absorbs the antialiased top/bottom edges; repeat dots at 2 short runs stay far below it). The connector is then a filled rect per detected stroke, at the exact same `posx` rounding as `BarElement.draw`, overlapping 1px into each staff so the antialiased edges fuse. Repeat/final bars connect every vertical stroke (dots excluded); dashed/dotted bars fall back to prolonging a thin solid line at the origin. Connectors also honor the bar's play-highlight color. Verified: at the connected barline X, the strip from staff 0's top line to staff 1's bottom line is one continuous ink column (rows 17..127), single-pixel wide exactly like the glyph.
- `TestBarElementStrokes` (new): single bar = one stroke at the glyph origin; final bar = thin + thicker stroke separated by a gap; repeat bars = 2 strokes, dots excluded. `mvn -pl Macchiato-gui test`: 173 tests, 0 failures.

# Follow-up 2 (same day): brace/bracket extend over layer chains in edit mode
User feedback: when layered staves are *displayed separately* (edit mode, layers not visually collapsed), a brace or bracket reaching into a layer chain must still span the whole chain — layered staves "belong" to the same group.

`StaffGrouping.compute` now distinguishes two layer notions: `bandLayer` (mode-aware, from `isLayeredWithNext`, used for band computation and column overlap) and `chainLayer` (the raw `WithNextStaff:Layer` flag, new `StaffEditor.isLayerWithNext()` accessor). After raw flag chaining, each brace/bracket group is expanded through the chain both directions (`expandLayerChains`): while the staff above the group's first staff carries Layer, extend up; while the group's last staff carries Layer, extend down. In viewer/layering mode this is a no-op pixel-wise (chain staves already share a band); in edit mode it makes the symbol span the visually separate staves. `ConnectBars` groups are deliberately NOT expanded (it is a purely visual link between displayed bands). Verified headlessly in edit mode: bracket group over a Layer-flagged pair plus a third staff renders a continuous stem from the first staff's top line to the last staff's bottom line (rows 17..202). `mvn -pl Macchiato-gui test`: 176 tests, 0 failures (3 new/updated layer-chain tests).

# Follow-up 3 (same day): brace width capped when layers are open
User feedback: with layers displayed open, the brace spanning several staves becomes "too imposing" — it was scaled *proportionally* (both dimensions, per the SMuFL implementation note), so a 2.4-staff-high group produced a 2.4× wide, 2.4× bold brace.

`drawBrace` now stretches the glyph vertically to the full group height but caps the horizontal scale at `BRACE_MAX_WIDTH_SCALE` (1.5×): engraved braces keep a modest width regardless of system height. The layered (collapsed) case is unaffected — its height is ~1 staff, below the cap. The brace's right edge stays pinned at the same gap from the staves, so only the drawn width shrinks.

# Follow-up 4 (same day): brace width tuned
The 1.5× width cap was too tight (user). The width now grows proportionally up to a **2-staff** system (`BRACE_MAX_WIDTH_SCALE = 2.0`) — the normal grand-staff appearance — and only the vertical stretch continues beyond that.

# Follow-up 5 (same day): truly seamless bar continuation
User still saw fuzziness at the connector junctions. Root cause: the connector was a *filled rect* approximating the stroke, rasterized without the live paint's rendering hints (TEXT_ANTIALIAS/RENDER_QUALITY), so its antialiasing profile never matched the real barline glyph's. The junction rows blended two different AA profiles.

The connector is now drawn as **the barline glyph itself**: `drawConnectBars` stretches the glyph vertically over the two staves (translate to the lower staff's bottom line, scale y by span/4-spaces, X untouched at the same `posx` as `BarElement.draw`), clipped to (a) the gap rows ±2px and (b) each detected stroke's X extents. Since it is the same glyph, at the same X, under the same rendering hints, the continuation's antialiasing is by construction identical to the barlines it joins — verified headlessly: the luminance profile across the connected barline is byte-identical inside the staves and across the gap (core 0, AA neighbor ~180 at every row). Repeat dots stay excluded by the stroke-column clip; the stroke probe (`BarElement.getVerticalStrokes`) now sets the same rendering hints and caches per zoom. `mvn -pl Macchiato-gui test`: 176 tests, 0 failures.

# Follow-up 6 (same day): broken (dashed/dotted) barline continuation
Answering "how will broken barlines show?": they previously fell back to a *solid* thin connector (no full-height stroke to prolong). Now:

- `BarElement.isBrokenBarline(zoom)` (new, from the stroke-detection cache): true when no full-height stroke column exists. Detection was also refined to use the **longest contiguous ink run** per column instead of total ink: Bravura's `barlineDashed` has 1px gaps that made its coverage 32/36 rows — exactly at the 90% tolerance — so a dashed bar was misdetected as solid. With the run criterion, dashes (11px runs) and repeat dots are clearly excluded while solid barlines (34+ contiguous rows) still pass.
- `drawConnectBars` for broken bars: the glyph is **repeated at its natural size** (no stretching — stretching would distort the dash pitch), anchored on the upper staff's barline baseline and tiled at 4-space intervals, clipped to the gap ±2px. The dash pattern therefore continues through the gap at exactly the same pitch as the upper staff's bar. Verified headlessly: the vertical strip across the connected broken bar shows the dash gaps continuing uninterrupted from the staff into the gap.
- New test `brokenBarIsDetected` (BROKEN_SINGLE/BROKEN_DOUBLE broken; SINGLE/final/repeat not). `mvn -pl Macchiato-gui test`: 177 tests, 0 failures.

# Follow-up 7: show every staff label in grouped staves

User observed a missing staff label in Macchiato on `Symphoman-0-TEST.nwctxt`
("Left Hand" was absent while NWC showed both "Right Hand" and "Left Hand").
Root cause: the earlier brace-label rule suppressed every label in a brace
group except the first and centered that one on the brace. `ScoreLayout` now
calls `ScoreEditorStavesHeader.setLabel` for every staff; each label stays on
its own staff midline (removed the brace-center override). Added
`TestStaffLabels` for a braced two-staff score.

Verification: `mvn -pl Macchiato-gui -am test` → `Tests run: 315, Failures: 0,
Errors: 0`.

# Follow-up 8: single-label group centering

If a brace or bracket group has exactly one labeled staff, that single label is
centered on the whole group again. Multiple labels in the same group remain on
their individual staves. Added brace and bracket single-label layout tests to
`TestStaffLabels`.

Verification: `mvn -pl Macchiato-gui -am test` → `Tests run: 317, Failures: 0,
Errors: 0`.
