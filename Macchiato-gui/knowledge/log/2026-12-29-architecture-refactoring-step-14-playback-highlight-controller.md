---
type: Log
title: "Architecture refactoring step 14: extract playback highlight controller"
description: "Status: DONE — 2026-12-29 (playingAt flush queue, dirty union, jump scrolling and stop-playing moved into PlaybackHighlightController)"
---

**Status: DONE — 2026-12-29**

# What changed

- Added package-private `PlaybackHighlightController` in `gui.editor`.
- Moved `playFlushScheduled`, `pendingPlayTimes`, `playingAt`, `flushPlaying`,
  `stopPlaying`, and enclosing-scroll-pane lookup out of `ScoreEditor`.
- `ScoreEditor.playingAt` and `ScoreEditor.stopPlaying` remain as public
  delegates; highlight timing, dirty-rect union, jump-zone scrolling, and
  off-EDT stop queueing are unchanged.
- Added `TestPlaybackHighlightController` covering queued timestamp flushing,
  highlight clearing, and off-EDT stop.
- Updated `architecture/rendering-pipeline.md`,
  `architecture/playback-pipeline.md`, and `architecture/package-map.md`.

# Verification

- `mvn -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestPlaybackHighlightController,TestPlayHighlight test` -> 53 tests, 0 failures.
- `mvn -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestPlayHighlight,TestStaffReminder,TestZoomLevels test` -> 92 tests, 0 failures.
- `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 427 tests, 0 failures, 0 errors.
- `./bin/export_doc.sh` succeeded.
