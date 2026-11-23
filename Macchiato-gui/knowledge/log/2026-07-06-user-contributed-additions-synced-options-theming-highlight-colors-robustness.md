---
type: Log
title: "2026-07-06 — User-contributed additions synced (options, theming, highlight colors, robustness)"
description: "User implemented this round entirely themselves — a much larger set of changes than the left-bar-thickness fix discussed just before, but all coherent. "
---


User implemented this round entirely themselves — a much larger set of
changes than the left-bar-thickness fix discussed just before, but all
coherent. Compared their upload against my sandbox file by file and synced
to match exactly (source trees now identical). Documenting for the record.

**Left margin / active-staff marker (resolves the two open items from the
previous exchange):**
- `LEFT_MARGIN_FACTOR` tuned from `0.5` down to `0.3` after visual testing.
- The unconditional "system start line" I'd added is removed — replaced
  with a real leading `BarElement` added to every staff in
  `NoteEditorBuider.fillEditor()` (`new Bar(); startBar.setExcludeFromBarCount(true);`),
  giving each staff a proper model-backed opening bar-line instead of a
  decorative one.
- `StaffEditor.drawBackground()`: the active-staff marker is now a thick
  left-edge bar (`4 * zoom / DEFAULT_ZOOM` wide) drawn only when `focused`,
  exactly as discussed — plus a background fill for the *inactive* case too
  (`ThemeColor.EDITOR_INACTIVE_BACKGROUND`), which wasn't part of the
  original ask but fits naturally with the new theming system below.

**New: full options/theming system:**
- `ApplicationOptions` (new): loads/saves a `Properties` file in the OS's
  standard config directory (`%APPDATA%` on Windows, `$XDG_CONFIG_HOME` or
  `~/.config` elsewhere), layered under a bundled `application.properties`
  default. Owned by `ApplicationContext`, exposed via `getOptions()`.
- `ThemeColor` (new, `gui.main`): an enum of every themable color (staff
  highlight, active/inactive backgrounds, active/inactive staff, 7 numbered
  highlight colors, etc.), each with light/dark defaults sourced directly
  from FlatLaf's own theme defaults where sensible. Colors are stored in
  `UIManager` (so they participate in the existing theme system) and
  persisted via `ApplicationOptions`. `ThemeColor.get(name)` also resolves
  NWC's own named colors (e.g. `"Highlight1"`) via `ThemeColor.highlight()`.
- `gui.options` package (new): `OptionsDialog` plus seven tabbed panels
  (`ColorOptionsPanel`, `MidiOptionsPanel`, `RecordOptionsPanel`,
  `ImportOptionsPanel`, `FoldersOptionsPanel`, `EditorOptionsPanel`,
  `FileOptionsPanel`) — a full preferences UI. Wired up: `MainFrame` gets a
  `ToolsActionsImpl` whose `showOptions()` opens it; `ToolsMenu`'s
  previously-disabled "Options…" item is now enabled. (`showMuteList()`/
  `showTransposeStaff()` remain TODO stubs, correctly not yet implemented.)

**New: per-element highlight-color support from the nwctxt `Color:`
property** — threaded through the whole element hierarchy:
- `AbstractMusicalElement`/`AbstractTimedMusicalElement`/
  `AbstractTimelessMusicalElement`: constructors now take a `color` String,
  stored and exposed via `getColor()`.
- Every concrete element (`BarElement`, `ClefElement`, `KeySignatureElement`,
  `MultiBarRestStart/EndElement`, `TimeSignatureElement`,
  `PositionedMusicalElement`) passes its model object's `getColor()` through,
  and in `draw()`, if non-null, sets `g2.setColor(ThemeColor.highlight(color).getColor())`
  before drawing — same pattern in each, consistently applied.
- `NoteEditorBuider`: `PositionedMusicalElement`'s constructor call sites
  updated to pass `chord.getColor()`/`note.getColor()`/`rest.getColor()`.
- `NwcModelBuilder`: `Color` property parsing changed from `getSpecial()` to
  `getBigDecimal(color).toString()` — suggests these values are numeric/hex
  codes in practice, matching `ThemeColor`'s ARGB `BigInteger` parsing.

**Other robustness/correctness fixes:**
- `PositionedMusicalElement.refreshLayout()`: the third previously-unguarded
  `while (solver.solve())` loop (`PositionedMusicalElementConstraintsSolver`,
  used for accidental positioning) now has an iteration cap (100, with a
  `LOGGER.warn("Too many changes")` if exhausted) — the defense-in-depth
  item flagged as still-open earlier in this document. `ScoreLayout`'s
  `timeSlicesSolver` loop remains unguarded (still open, not addressed this
  round).
- `NoteEditorBuider`: beam `MIDDLE` case now creates a new beam group if
  `currentBeamGroup` is somehow `null` (defensive — avoids an NPE on a
  `Middle` with no preceding `First`), instead of assuming a group is always
  already open.
- `MainFrame`: file-open now catches `RuntimeException` in addition to
  `IOException`, and shows a proper `JOptionPane` error dialog instead of
  only logging — real user-facing feedback on a bad/unsupported file
  instead of a silent failure.
- **Bug fix:** `HelpMenu` was calling `super("Tools")` instead of
  `super("Help")` — a pre-existing copy-paste bug meaning the Help menu's
  title was literally "Tools". Fixed.
- `NwcModelBuilder`: two more recognized (stubbed) element types,
  `SustainPedal` and `TempoVariance`; `Muted` note option now parsed
  (`SoundingElement.setMuted()`, new field); `XNoteSpace` changed from `int`
  to `float` for finer control.
- `ScoreLayout`: verbose `LOGGER.debug` tracing removed from the solve loop;
  the last remaining `System.err` diagnostic print (the 200-iteration
  bail-out warning) replaced with a proper `LOGGER.warn`.
- Minor Java 21 modernization pass in `NoteEditorBuider` (arrow-style
  `switch` expressions for beam/tuplet handling, pattern-matching
  `instanceof`).

Verified no conflicts with prior session work — all changes build on top of
it cleanly. Full file list synced: `ApplicationContext.java`,
`ApplicationOptions.java` (new), `ScoreEditor.java`, `StaffEditor.java`,
`MusicalEventsConstraintsSolver.java`, `TimeSlicesConstraintsSolver.java`,
`AbstractMusicalElement.java`, `AbstractTimedMusicalElement.java`,
`AbstractTimelessMusicalElement.java`, `BarElement.java`, `ClefElement.java`,
`KeySignatureElement.java`, `MultiBarRestEndElement.java`,
`MultiBarRestStartElement.java`, `PositionedMusicalElement.java`,
`TimeSignatureElement.java`, `ScoreLayout.java`, `TimeSlice.java`,
`MainFrame.java`, `NoteEditorBuider.java`, `ThemeColor.java` (new),
`HelpMenu.java`, `ToolsMenu.java`, `gui/options/*` (new package, 8 files),
`SoundingElement.java`, `NwcModelBuilder.java`, `pom.xml`.

# Implemented (user confirmed) — last unguarded loop closed

Added the same iteration cap (200, `LOGGER.warn` on bail-out) to
`ScoreLayout`'s `timeSlicesSolver` loop, matching the other two loops
(`musicalEventsSolver` here, and `PositionedMusicalElementConstraintsSolver`
in `PositionedMusicalElement.refreshLayout()`, both already guarded). All
three of the layout engine's originally-unbounded fixpoint loops (flagged
back at the very start of the beam-rendering investigation) are now capped.

Patch: `timeslices-iteration-cap.patch` (`ScoreLayout.java` only).

On the `Color:` parsing question raised last round: user notes NWC's own
color scheme isn't internally coherent, so the current `getBigDecimal()`
handling is a reasonable pragmatic choice rather than a bug to chase further.

---
