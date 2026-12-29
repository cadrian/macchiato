---
type: Log
title: "Playback countdown step 3: animated overlay and scheduler"
description: "Status: DONE — 2026-12-29 (precise monotonic countdown controller, cached animated overlay, adaptive quality, playback wiring)"
---

**Status: DONE — 2026-12-29**

# What changed

- Added `CountdownController`:
  - dedicated daemon scheduler for monotonic tick/final-deadline tasks;
  - immutable latest `CountdownSnapshot` publishing with coalesced EDT updates;
  - session-token cancellation so cancelled countdowns never start playback;
  - playback-start callback invoked directly from the deadline path, with a
    generation guard checked by `PlayPauseButton` before/while starting;
  - adaptive `CountdownQuality` degradation (RICH -> REDUCED -> MINIMAL) from
    paint-duration reports and pending-EDT-frame detection;
  - hidden mode (`PlayShowCountdown = false`) that still honors the deadline
    without presenter calls.
- Added `CountdownOverlay` (glass pane; non-interactive, `contains` false):
  - giant centered theme-aware numeral fitted for large counts;
  - cached glyph sprite with layered soft shadows, accent glow, gradient fill;
  - per-tick pop/scale, gradual fade, subtle expanding ring, final fade-out;
  - cached sprite per text/size/quality/theme color; paint-duration reporting.
- Added `CountdownPresenter`, `CountdownSnapshot`, `CountdownQuality`.
- Wired `MainFrame` (glass pane overlay) and `PlayPauseButton` (tempo-based plan,
  show option, scheduler-owned deadline playback start, cancellation on
  pause/stop/focus-policy/error, thread-safe lifecycle/generation checks).
- Updated `architecture/playback-pipeline.md`, `architecture/package-map.md`,
  `context/gap-analysis.md`; moved the countdown plan to `plans/completed/` with
  Outcome; `_index.md` active note updated.
- Added `TestCountdownController` (7 tests) and `TestCountdownOverlay` (3 tests)
  covering monotonic ticks, exact deadline despite blocked EDT, coalesced
  updates, cancellation races, hidden mode, quality degradation, alpha/scale
  curves, offscreen painting and large-count fitting.

# Verification

- Focused: `TestCountdownController`, `TestCountdownOverlay` -> 10 tests,
  0 failures.
- Full suite: `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 473 tests,
  0 failures, 0 errors.
- `./bin/export_doc.sh` succeeded (active plans page generated empty; completed
  plan listed newest-first with date).
