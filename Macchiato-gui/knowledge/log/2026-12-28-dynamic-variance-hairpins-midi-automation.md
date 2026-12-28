---
type: Log
title: "2026-12-28 — DynamicVariance, hairpins, MIDI automation foundation"
description: "Implemented DynamicVariance and graphic hairpins with toolbar/shortcuts/graphics/parsing/save plus a reusable MIDI automation timeline designed for future MPC and tempo automation."
---


**Status: DONE — 2026-12-28**

# Model, parsing, save

- New `DynamicVarianceStyle` (`Crescendo`, `Decrescendo`, `Diminuendo`, `Rinforzando`, `Sforzando`) and `DynamicVariance` model element.
- nwctxt `|DynamicVariance|Style:...|Pos:...|Visibility:...` parsed; `.mgz` codec writes/reads `dynamicVariance` (style + common visibility/position/wide/color).
- `Dynamic` gained nullable `velocityOverride` and `volumeOverride`, with `Opts:Velocity` / `Opts:Volume` parsing and `.mgz` persistence. No sentinel values: checkbox/override presence controls behavior; unchecked velocity uses style default, unchecked volume does not change channel volume.
- `SoundingElement.hairPin` (`HairPin.CRESCENDO`/`DIMINUENDO`) parsed from note/chord `Opts:Crescendo` / `Opts:Diminuendo`, preserved by chord/NoteDialog copies and `.mgz`.

# UI, toolbar, graphics

- `DynamicDialog` now shows full dynamic names (`Pianissimo`, `Pianissimo`, etc.), with `Custom Note Velocity` and `Change Channel Volume` checkboxes/spinners in `Advanced Settings`, plus Placement and Visibility tabs.
- New `DynamicVarianceDialog` with full style names (`Crescendo`...`Sforzando`), Placement and Visibility tabs; `InsertDynamicVarianceAction` (`Y`, mnemonic `V`) replaces the stub; selected-element Properties supported.
- New `DynamicVarianceElement`: italic short labels `cresc.`, `decresc`, `dim.`, `rfz`, `sfz`, anchor/placement/visibility behavior.
- Hairpins:
  - two toolbar state buttons added after the stem separator: Crescendo wedge and Diminuendo wedge;
  - selection toggle via `<` / `>` shortcuts and global next-entry hairpin state;
  - `EditHairPin` undo/redo; inserted notes inherit armed hairpin;
  - contiguous note/chord runs span barlines, break on rests/changed/missing hairpin, drawn as clip-culled wedges at the latest Dynamic/DynamicVariance position (preceding variance position wins).

# MIDI automation foundation

- New `AutomationTarget` (`NOTE_VELOCITY`, `CONTROL_CHANGE(controller)`, `TEMPO`), `AutomationCurve` interface, `LinearAutomationCurve` default, `AutomationTimeline`, `AutomationEmitter` and shared `PlaybackTiming`.
- `DynamicAutomationPlanner` builds per-staff curves:
  - ramp start = previous dynamic effective velocity (or base velocity 64 if none) at variance/hairpin start;
  - ramp end = next dynamic effective velocity at next dynamic time; no next dynamic => zero effect;
  - style does not force direction; only Crescendo/Decrescendo/Diminuendo create MIDI ramps; Rinforzando/Sforzando are ignored for playback;
  - CC#7 channel-volume curve only when both surrounding dynamics have explicit volume overrides;
  - preceding DynamicVariance (with no intervening Dynamic) owns hairpin ramp; otherwise hairpin owns it.
- `ScorePlayerVisitor` reads ramp-interpolated note velocity, preserves articulation factor/cap/tie rules, emits static CC#7 for volume overrides when no curve covers the timestamp, and emits controller/tempo curves after each staff via `AutomationEmitter`.
- Future MPC can add `CONTROL_CHANGE` and `TEMPO` curves through the same timeline; curve shape is pluggable (linear now, future non-NWC shapes later).

# Tests

- Parser/Mgz: Dynamic velocity/volume overrides, DynamicVariance, note hairpin round trips.
- Editor: hairpin selection toggle/undo, armed native hairpin insertion, hairpin run spanning bars and variance position.
- MIDI: linear curve/timeline/emitter; variance ramp, style-direction independence, missing next dynamic, Rinforzando ignore, base-velocity fallback, volume CC7 ramp, hairpin/variance ownership and intervening dynamic split.

Verification: `mvn -pl Macchiato-gui -am test` → `Tests run: 312, Failures: 0, Errors: 0`.

# Follow-up: DynamicVariance text sizing

DynamicVariance labels were too small: font scale set to `zoom * 0.5` (initially raised to 0.6, then tuned down slightly). Also fixed
`AbstractMusicalElement.FONT_ITALIC` (`Font.BOLD & Font.ITALIC` was 0, making
italic labels plain; now true italic).

Verification: `mvn -pl Macchiato-gui -am test` → `Tests run: 312, Failures: 0,
Errors: 0`.
