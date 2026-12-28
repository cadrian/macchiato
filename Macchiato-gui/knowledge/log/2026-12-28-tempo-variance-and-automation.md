---
type: Log
title: "2026-12-28 — TempoVariance and tempo automation"
description: "Implemented TempoVariance model/parser/save/render/edit plus linear tempo ramps through the shared automation framework."
---


**Status: DONE — 2026-12-28**

- Model/parser/save: `TempoVariance`, `TempoVarianceStyle` (Breath Mark, Caesura, Fermata, Accelerando, Allargando, Rallentando, Ritardando, Ritenuto, Rubato), Pause, Justify, Placement; nwctxt parser now accepts `Base` duration values; `.mgz` codec round-trip.
- UI/rendering: `TempoVarianceElement` draws SMuFL glyphs for Breath/Caesura/Fermata and configured-font labels for tempo styles; `TempoVarianceDialog`, `InsertTempoVarianceAction` (`E`), Properties editing, undo/rebuild.
- Automation: `TempoAutomationPlanner` emits linear `AutomationTarget.TEMPO` curves from the previous to next surrounding `Tempo`, supporting both small/tempo base conversions to quarter BPM. `ScoreAutomationPlanner` merges dynamic and tempo plans and is the extension point for future MPC curves. Pause delay metadata is parsed/saved/rendered; actual pause playback delay remains pending.
- Tests: parser/mgz, linear ramp values, missing-side no-op, pause styles no ramp, base-duration conversion. Verification: `mvn -pl Macchiato-gui -am test` → `Tests run: 358, Failures: 0, Errors: 0`.
