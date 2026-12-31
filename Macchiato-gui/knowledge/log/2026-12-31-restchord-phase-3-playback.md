---
type: Log
title: "2026-12-31 — RestChord Phase 3: playback and timing"
description: "RestChord now plays its secondary chord voice and advances by the minimum voice duration."
---

**Status: PHASE 3 DONE — 2026-12-31**

- `ScorePlayerVisitor.visitRestChord` plays secondary-voice chord notes and
  advances by min(primary, secondary).
- `PlaybackTiming.writtenDuration` includes RestChord min-duration so timeline
  and automation timing stay aligned.
- Added `TestRestChordPlayback`.
