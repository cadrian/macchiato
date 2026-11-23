# Macchiato-gui Knowledge Index

This folder contains all project knowledge organized by topic. **Read this file first** when starting work on Macchiato-gui.

---

## Startup Reading Order

### 1. Project Context
- `context/vision.md` — Why this project exists, NWC spirit, goals
- `context/roadmap.md` — WIP checklist, improvement ideas, backlog
- `context/gap-analysis.md` — NWC vs Macchiato element compatibility matrix

### 2. NWC Reference (What We Emulate)
- `nwc/overview.md` — What NWC is, versions, pricing, capabilities
- `nwc/features.md` — Feature inventory by category (compatibility checklist)
- `nwc/file-formats.md` — *.nwc, *.nwctxt, *.mid formats
- `nwc/objects.md` — Score object types and their properties
- `nwc/keyboard-shortcuts.md` — NWC keyboard-centric interaction patterns
- `nwc/user-community.md` — Forum, plugins, ecosystem
- `nwc/macchiato-gap.md` — **Honest NWC vs Macchiato-gui feature comparison** (the full gap matrix)

### 3. Architecture
- `architecture/overview.md` — Technology stack, dependencies, data flow
- `architecture/package-map.md` — Package tree and key classes
- `architecture/layout-engine.md` — Constraint-solving layout engine
- `architecture/rendering-pipeline.md` — ScoreLayout → paint path
- `architecture/action-system.md` — Swing action architecture (2026-11-21 refactor)
- `architecture/selection-model.md` — range selection, boundary anchor/end, per-element `isSelected()`
- `architecture/parsing-pipeline.md` — nwctxt → parser → model → editor builder

### 4. Rules & Constraints
- `rules/working-agreement.md` — Design first, then implement
- `rules/coding-style.md` — Java 21, imports, KISS, GPL headers
- `rules/build-gotchas.md` — exec:java chaining, fonts, PMD
- `rules/solver-safety.md` — Iteration caps, monotonicity

### 5. Task-Specific Guides
- `rules/task-guides/layout-hang.md`
- `rules/task-guides/beam-rendering.md`
- `rules/task-guides/staff-clipping.md`
- `rules/task-guides/file-parsing.md`
- `rules/task-guides/drawing-perf.md`

---

## Investigation Log (`log/`)

All past and future design investigations live here as individually loadable files, sorted by ISO date prefix.

### Layout & Constraints
- `2026-07-02-layout-hang-duplicate-bar.md` — Infinite loop root cause (duplicate closing bar)
- `2026-07-02-beam-rendering-investigation-hang-discovered.md`
- `2026-07-06-multi-staff-soft-constraint.md` — Non-monotone cross-staff constraints
- `2026-07-03-staff-height-corrected-design-using-declared-staffproperties.md`

### Beam Rendering
- `2026-07-02-secondary-beam-overshoot.md`
- `2026-07-03-beam-group-stem-direction.md` — Unified stem direction per beam group
- `2026-08-29-beam-clearance-interior-octave-chords.md`

### Staff & Clipping
- `2026-07-03-staff-height-clipping.md` — Fixed height clipped extreme positions
- `2026-08-31-sticky-clefkey-reminder-overlay.md`

### Drawing Performance
- `2026-08-31-drawing-performance-dirty-rect-clip-no-full-score-bitmap.md`
- `2026-09-01-clefkey-lookup-cache.md`
- `2026-10-31-scrolling-paint-performance.md`
- `2026-10-31-cursor-contrast-and-interactive-painting.md`
- `2026-11-23-scroll-blit-scrolling.md` — robust blit scrolling (reminder overlay moved out of the blitted buffer; BACKINGSTORE scroll mode)

### Model & Parsing
- `2026-07-11-chords-not-beaming-correctly-root-cause-parser-never-read-their-opts.md`
- `2026-07-12-chord-notehead-accidental-placement.md`
- `2026-08-10-better-accidental-computation-avoid-noteheads.md`
- `2026-08-29-key-signature-cancel-naturals-fix.md`
- `2026-09-02-stale-package-references.md`
- `2026-11-22-native-mgz-format.md` — `.mgz` zipped-JSON codec/reader/writer implementation
- `2026-11-22-mgz-load-fixes.md` — `.mgz` reader tolerant of old files / position duplication
- `2026-11-22-nwctxt-round-trip-articulations-on-stem.md` — import/round-trip of `ArticulationsOnStem`, `Lyric=Never`, `Ending`
- `2026-11-22-ending-reification.md` — `EndingElement` GUI rendering of special endings
- `2026-11-22-mvc-model-as-source-save-load.md` — MVC model-as-source + `.mgz` load/save wiring
- `2026-11-22-mvc-incremental-model-sync.md` — incremental model-sync (perf fix over full rebuild)
- `2026-11-22-first-edit-warmup.md` — first-edit layout/glyph warm-up

### Playback & MIDI
- `2026-09-02-slurs-and-ties-rendering-midi-playback.md`
- `2026-09-02-rest-highlighting-during-midi-playback.md`
- `2026-09-03-articulations-display-playback-accent-staccato-staccatissimo-tenuto.md`
- `2026-09-03-grace-notes-layout-zero-written-time-rendering-small-notes-nwc-like-playback.md`

### Editing & Interaction
- `2026-10-31-edit-cursor-early-scrolling.md`
- `2026-11-01-note-insertion-positiontick-and-measure-anchoring.md`
- `2026-11-01-backspace-removes-the-element-left-of-the-cursor.md`
- `2026-11-01-cursor-placement.md` (and ctrl-left, ctrl-right, mouse variants)
- `2026-11-21-action-system-refactor.md`
- `2026-11-21-selection-keys-shift-arrow-ctrl-shift-arrow.md` — Selection model, shift+arrow and ctrl+shift+arrow key bindings
- `2026-11-22-dirty-score-flag.md` — Dirty flag, tab asterisk/red, quit & tab-close save prompt

### Build & Tooling
- `2026-07-03-build-note-not-a-code-bug-font-failed-to-load-via-bare-execjava.md`
- `2026-07-05-theme-switching-proper- quit.md`
- `2026-07-06-options-theming-highlight-colors-robustness.md`

---

## Plans

- `plans/active/` — Currently active plans awaiting implementation
- `plans/completed/` — Finished plans with full design rationale
- `plans/completed/2026-11-22-native-mgz-format.md` — `.mgz` native zipped-JSON format design (DONE)
- `plans/completed/2026-11-22-mvc-model-single-source.md` — MVC refactor: `nwc.model` as the single source of truth (DONE)

---

## Reference

- `reference/file-locations.md` — Quick lookup table
- `reference/known-issues.md` — Known limitations, debugging tips, future work
