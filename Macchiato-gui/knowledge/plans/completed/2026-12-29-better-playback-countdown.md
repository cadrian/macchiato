---
type: Plan
title: "Better animated tempo-based playback countdown"
description: "Status: COMPLETED — replaced the fixed-seconds countdown with a first-tempo tick count, removed the 60 cap, added a show-countdown option, and added a large animated centered overlay with precise scheduling and graceful quality degradation."
---

# Status

**COMPLETED** — all three steps implemented and verified; see Outcome below.

# Goal

Make the pre-playback countdown feel musical and visible:

- Interpret the configured **Start Countdown** value as a number of countdown
  ticks driven by the **first `Tempo` element in the score** (default tempo if
  the score has none).
- Remove the current 0..60 limit on the option.
- Add a global preference to show or hide the visual countdown (the timing
  still applies when hidden; `0` ticks disables the countdown entirely).
- Show a large, beautiful countdown figure centered over the window while
  playback waits, then fade it away as playback starts.
- Keep countdown timing precise and independent of EDT paint delays; keep the
  overlay cheap enough to never become the reason playback starts late, and
  degrade visual richness gracefully if the CPU falls behind.

The existing playback semantics stay intact: `0` disables the countdown, pause
during countdown cancels it, stop cancels it, pause/resume does not run a new
countdown, and playback begins only after the countdown completes.

# Interpretation to confirm

One configured countdown unit means **one tick of the first tempo's base
beat**:

- A `Tempo` has BPM plus a base `Duration` (quarter by default, optionally
  dotted or tuplet).
- Use the same quarter-BPM/MPQN conversion already used by playback tempo
  messages, so a countdown tick lasts the same real time as one beat at that
  tempo.
- If the score has no explicit `Tempo`, use the model default (`60` BPM on a
  quarter note), which makes the default countdown of `1` still equal one
  second.
- The configured value becomes the number of ticks to display/elapse; for
  example `4` at 120 BPM quarter = four visible counts, 0.5 s each, 2 s total.
- If “ticks” was meant to be raw sequencer ticks (`NoteDuration.Tick` units)
  rather than tempo beats, only the duration resolver formula changes.

First tempo resolution: earliest `Tempo` by written start tick across all
staves (tie-break by staff order, then element order). This matches the first
tempo actually heard in playback.

# Current state

- `ApplicationOptions.getPlayStartCountdown()` / `setPlayStartCountdown()`
  clamp to `0..60` and treat the value as seconds.
- `MidiOptionsPanel` uses a spinner capped at 60 and labels it “Start
  Countdown:”.
- `PlayPauseButton` creates a one-shot `javax.swing.Timer(countdown * 1000)`;
  there is no visual countdown.
- Tempo-base-to-quarter-BPM math is duplicated between
  `TempoAutomationPlanner.quarterBpm` and
  `PlayerSequencerMessageVisitor.computeMPQN`.

# Design

## Shared countdown/tempo timing

Add named small timing types in `midi.player` rather than scattering another
copy of the dotted-base formula:

- `TempoTiming` (or equivalent) converts a `Tempo` (`tempo` BPM + base
  `Duration`, including dotted/tuplet) to quarter BPM / nanoseconds per beat.
  Refactor `TempoAutomationPlanner` and `PlayerSequencerMessageVisitor` to use
  it, preserving existing MIDI output.
- `PlaybackCountdown` / `CountdownPlan` resolves the score's first tempo
  (default when absent) and produces a plan for the configured non-negative
  tick count: tick count, nanoseconds per tick, total nanoseconds. Zero ticks
  means no plan.

## Option changes

- Remove the upper clamp in `ApplicationOptions` getter/setter while keeping
  invalid/negative values safe (negative clamps to `0`).
- Make the `MidiOptionsPanel` spinner non-negative and unbounded above (or a
  very large integer max, never 60), with clear label/tooltip explaining
  countdown ticks follow the first tempo.
- Add a new persisted global boolean option in `ApplicationOptions` (for
  example `PlayShowCountdown`, default `true`) with getter/setter and a “Show
  countdown” checkbox in the Midi Options Play Options group. When unchecked,
  the countdown timing still delays playback by the configured ticks, but no
  overlay is displayed; users who want no delay set Start Countdown to `0`.
- Keep the existing countdown option key and default value (`1`), so existing
  configs load cleanly; only the interpretation of the unit changes.

## Overlay and animation

Add a package-private Swing overlay in `gui.main`, attached to `MainFrame`'s
root pane glass pane once and hidden when inactive:

- Non-opaque, non-interactive (`contains(...)` passes clicks through; focusable
  false) so editing/playback shortcuts still work during the countdown.
- Covers the window; the figure is centered on the window center and scales
  with the available bounds (clamped to avoid absurd sizes on tiny/huge
  windows; dynamically fits multi-digit values for counts above 99).
- Render with high-quality Java2D hints; no Swing components per frame.

Visual direction (“huge figure with shadows and gradual transparency”):

- Giant centered numeral showing remaining ticks, using a strong display font
  (bold serif/sans fallback), typical size around 30% of the window's smaller
  dimension (roughly 140–360 px), fitted to width for large numbers.
- Theme-aware high-contrast fill (derived from existing `ThemeColor` accents,
  e.g. play-highlight/active-staff palette) with a soft multi-layer offset drop
  shadow: several translucent dark silhouettes at increasing offsets/alphas
  plus a faint outer glow/halo so the numeral stays legible over any score
  background.
- Optional subtle expanding/fading ring pulse behind the numeral, synchronized
  to each tick, to make the countdown feel alive without hiding the score.
- Per-tick animation: each numeral enters with a slight scale/alpha “pop” and
  gradually fades toward translucent over its tick. The final tick fades out
  smoothly in the last ~200–300 ms; the overlay is hidden exactly when playback
  starts. Shadow/glow alpha follows the numeral's fade.
- Animation frames are cheap: pre-render the numeral with its layered shadow,
  glow and outline into a cached offscreen image keyed by digit, font size and
  theme colors; per-frame paint only alpha-composites the cached sprite with a
  transform (plus the optional ring), instead of rasterizing multi-pass shadow
  text every frame. Rebuild the cache only on resize/digit/theme change.
- Adaptive quality/graceful degradation: measure paint duration / missed frame
  budget. If the EDT falls behind, first drop the ring/glow/scale-pop, then
  lower the paint cadence (rich ~60 fps -> reduced ~30 fps -> minimal only
  on tick changes + final fade). The countdown deadline and value never depend
  on paint frames succeeding, so a slow machine gets a simpler countdown, not
  a late one.

## Timing precision and EDT decoupling

Precision matters more than animation smoothness:

- Use a dedicated single-thread daemon scheduler (`ScheduledExecutorService` or
  equivalent, owned by the countdown controller) for the authoritative
  countdown timeline. It schedules tick boundaries and the final deadline from
  a monotonic `System.nanoTime()` start instant rather than accumulating Swing
  timer delays.
- The scheduler publishes an immutable/thread-safe “latest countdown snapshot”
  (remaining ticks, progress within the current tick, visibility/quality hints)
  and requests at most one repaint at a time on the EDT (coalesced pending flag).
  If the EDT is busy, it does not queue a backlog; the next paint reads the
  current snapshot and shows the right remaining value immediately.
- The final deadline triggers playback start from the scheduler path so EDT
  paint lag cannot delay audio. Lifecycle transitions (start countdown, pause,
  stop, focus-policy stop, error reset) are serialized through the countdown
  controller with a generation/session token; a cancelled session can never
  start playback after its deadline, and UI-only state changes are posted to
  the EDT.
- The overlay paints only its own lightweight component and uses an offscreen
  sprite cache; no full-window repaint, blur shader, or per-frame text layout.

## Playback wiring

- `PlayPauseButton` asks `PlaybackCountdown` for the plan when starting from
  stopped, then delegates timing/animation to the countdown controller:
  - show overlay only if tick count > 0 and the global show-countdown option is
    enabled;
  - on tick changes update the displayed remaining value from the snapshot;
  - on completion hide overlay and call `startPlayback(startTick)` as before;
  - stop/pause/focus-policy/error paths cancel the controller session, discard
    pending repaint requests and hide the overlay.
- If countdown is `0`, no overlay and playback starts immediately; if only the
  show option is off, timing still runs to the deadline without painting.
- Resume from pause remains countdown-free; stopping resets and hides overlay.
- No MIDI messages/ports are started during the countdown (same as today).

# Steps

## Step 1: tempo-based countdown timing

- Commit message: `Add tempo-based playback countdown plan`
- Add shared `TempoTiming` and `PlaybackCountdown`/`CountdownPlan` in
  `midi.player`; refactor existing tempo math callers.
- Resolve first `Tempo` across staves by earliest written tick, with default
  `Tempo` fallback; compute tick duration and total duration for configured
  count including values >60.
- Add focused tests for: explicit tempo/base/dotted/tuplet, no-tempo default,
  first-tempo selection across staves, 0 count, large count, and behavior parity
  of existing tempo planner/MIDI timing tests.

## Step 2: configure countdown visibility and remove the 60-tick cap

- Commit message: `Add countdown visibility option and remove limit`
- Update `ApplicationOptions` parsing/setting and `MidiOptionsPanel` spinner/
  label/tooltip; add persisted `PlayShowCountdown` (default true) and the “Show
  countdown” checkbox.
- Update `TestApplicationOptions` (e.g. 999 preserved, negative clamps to 0,
  default still 1, show-countdown default/round-trip/invalid values) and any
  options-panel tests.
- Update knowledge docs (`context/gap-analysis.md`, playback architecture or
  option docs) to describe ticks/first tempo/no 60 limit/show toggle.

## Step 3: precise animated countdown overlay

- Commit message: `Show animated tempo countdown overlay`
- Add the countdown controller/scheduler and `CountdownOverlay` with cached
  sprite rendering, adaptive quality, coalesced EDT repaint snapshots and
  deadline-driven playback start; wire through `MainFrame`/`PlayPauseButton`.
- Implement non-interactive glass-pane overlay, theme-aware giant numeral,
  layered soft shadow/glow, per-tick fade/pop and final fade-out; when show is
  disabled, run timing without showing the overlay.
- Ensure cancel/stop/pause/error/policy paths cancel the session, discard
  pending repaints and hide the overlay; zero count and resume paths show
  nothing.
- Add focused tests for timing plan/deadline precision with an injectable
  clock/scheduler (no EDT dependency), coalesced repaint snapshot behavior,
  cancellation races (cancelled session never starts playback), animation
  frame/alpha progression, adaptive quality degradation, large-number fitting,
  paint into an offscreen image without exceptions, lifecycle show/hide/cancel,
  show-option off, and no playback start before the deadline.
- Update `architecture/playback-pipeline.md`, overview/package map if needed,
  and append a dated log entry.

# Guardrails

- Preserve playback timing, MIDI message output, start-tick resolution, and all
  pause/stop/resume/port-policy semantics.
- Keep all Swing/overlay mutations on the EDT; use monotonic time for animation
  deadlines instead of accumulating timer intervals.
- Do not change undo/dirty semantics; the only new persisted option is the
  global show-countdown boolean (alongside the existing countdown tick value).
- Countdown display/timing must never depend on paint completion: use monotonic
  deadlines, background scheduling, coalesced repaint requests and cached
  lightweight sprites; degrade animation quality rather than timing accuracy.
- Keep implementation API-legible with small named records/classes rather than
  widening existing collaborator constructors with loose primitives.
- Verify focused tests, then
  `mvn -q -pl Macchiato-gui -Dmacchiato.test=true test`; run
  `./bin/export_doc.sh` after knowledge updates.

# Outcome

All three steps completed:

1. Added `TempoTiming` and public `PlaybackCountdown`/`CountdownPlan`
   resolving the earliest `Tempo` by written start tick across staves (default
   60 BPM quarter), with values above 60 supported and 0/negative disabled.
2. Removed the 60 cap in `ApplicationOptions`/`MidiOptionsPanel`, added
   persisted `PlayShowCountdown` (default true), and regrouped the Midi Play
   Options into aligned topic rows (countdown, play/notes, port usage);
   `OptionsDialog` packs to preferred size to prevent text truncation.
3. Added `CountdownController` (daemon monotonic scheduler, exact deadline
   playback start, coalesced latest-snapshot EDT updates, session-token
   cancellation, adaptive quality), `CountdownOverlay` (non-interactive glass
   pane, cached sprite, layered shadow/glow, ring pulse, per-tick pop/fade and
   final fade-out), `CountdownSnapshot`/`CountdownQuality`/`CountdownPresenter`,
   and wired `MainFrame`/`PlayPauseButton`. Pause/stop/focus-policy/error cancel
   and hide the overlay; zero disables it; hidden mode still honors the deadline.

Final verification: focused countdown tests (controller + overlay) pass, full
suite 473 tests, 0 failures, 0 errors; docs re-exported. Residual risk: actual
window/audio interaction needs normal manual GUI verification.
