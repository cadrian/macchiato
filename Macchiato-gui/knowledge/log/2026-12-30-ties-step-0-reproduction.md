---
type: Log
title: "2026-12-30 — Ties Step 0: action/rendering reproduction"
description: "Step 0 reproduction for `/` tie behavior: action path and basic rendering work, while legacy tie clearing and mismatched-pitch tie creation are incoherent."
---

**Status: STEP 0 DONE — 2026-12-30 (failing target tests kept for the follow-up implementation)**

- Added `TestTieStepZero` covering the real `SlurTieAction` path, single-note selection toggling, imported legacy `Opts:Tie`, mismatched-pitch selection, and partial-chord toggle behavior.
- Added `TestSlurTieDraw.tieDrawnBetweenSamePitchNoteheads`; same-pitch tie rendering draws pixels as expected.
- Passing: selected same-pitch notes produce model/projection arcs; single selected note toggles a per-notehead tie on/off; basic tie rendering works.
- Failing (expected until implementation):
  1. `importedLegacyTieIsClearedBySlash` — imported `Opts:Tie=Upward` sets the legacy whole-element `tie` flag, but `hasAnyTie`/`isFullyTied`/toggle paths only inspect per-notehead arrays, so `/` cannot clear it.
  2. `mismatchedPitchTieIsNotLeftSilentlySet` — `/` on a note whose next note has a different pitch sets a per-notehead tie flag anyway; no arc renders because positions do not match, leaving a silent model tie.
- Current partial-chord behavior also clears all members when any member is tied; this stays recorded as a rule decision for the implementation step.
