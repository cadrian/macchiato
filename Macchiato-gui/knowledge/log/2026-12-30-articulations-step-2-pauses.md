---
type: Log
title: "2026-12-30 — Articulations Step 2: tempo-variance pause playback"
description: "Added pause-tick timing for fermata, breath mark, and caesura tempo variances in the shared playback timeline and visitor."
---

**Status: DONE — 2026-12-30**

- `PlaybackTiming.pauseDuration` converts pause-style `TempoVariance` `Pause` values from 16th-note units to playback ticks; non-pause/zero values yield 0.
- `StaffPlaybackTimeline` includes pause duration in the variance entry end and shifts subsequent entries.
- `ScorePlayerVisitor.visitTempoVariance` advances the timestamp across the pause and emits UI triggers at pause start/end.
- Tests added to `TestStaffPlaybackTimeline` and `TestScorePlayerVisitor`; 36 focused tests pass.
