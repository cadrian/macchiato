---
type: Log
title: "2026-12-31 — Staff playback timeline accounts for multi-rest duration"
description: "MultiRestBar entries now advance playback time by barCount × barLength, keeping key/tempo contexts aligned with later measures."
---

**Status: DONE — 2026-12-31**

- `StaffPlaybackTimeline` previously used `PlaybackTiming.writtenDuration(MultiRestBar)`
  returning 0, compressing all following timeline timestamps and contexts.
- Multi-rest entries now advance by `barCount * current barLength`.
- Verified note/key contexts at measure 71 align with the current measure timeline.
