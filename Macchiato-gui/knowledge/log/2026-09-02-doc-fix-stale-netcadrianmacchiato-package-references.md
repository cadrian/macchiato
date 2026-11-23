---
type: Log
title: "2026-09-02 — Doc fix: stale net.cadrian.macchiato package references"
description: "ARCHITECTURE.md, AGENTS.md, and gap_analysis.md still referenced the pre-rename Java package net.cadrian.macchiato. "
---


# Problem
`ARCHITECTURE.md`, `AGENTS.md`, and `gap_analysis.md` still referenced the pre-rename Java package `net.cadrian.macchiato.*` (no `gui`) for Macchiato-gui source. Commit `43853aa` ("Renamed Macchiato-gui parent package to avoid conflicts with Macchiato", 2026-08-29) moved the real package to `net.cadrian.macchiatogui.*`. Verified on disk: 160 files under `.../net/cadrian/macchiatogui/`, 0 under the old path.

# Fix
- `ARCHITECTURE.md`: package-tree header and the `exec:java -Dexec.mainClass=...` command now say `net.cadrian.macchiatogui`. Left the Maven `<groupId>net.cadrian.macchiato</groupId>` line untouched — the Maven artifact coordinates were never renamed, only the Java package.
- `AGENTS.md`: main-entry path and the two `src/.../net/cadrian/macchiato*/` rows in the Quick Reference table updated to `macchiatogui`.
- `gap_analysis.md`: four `file://` links to `NoteEditorBuider.java`, `ChordLayout.java`, `Chord.java`, `NoteHeadItem.java`, `ScoreEditor.java`, `StaffEditor.java` updated to the `macchiatogui` package **and** the correct absolute path prefix (`/home/cadrian/Workspace/Dev/Macchiato/macchiato/...`; the old links pointed at a non-existent `/home/cadrian/Workspace/Macchiato/...` without the `Dev` segment).

# Explicitly left unchanged (correct as-is, not stale)
- `docs/superpowers/plans/2026-07-12-chord-placement.md` and all `Macchiato-gui/peon-plan/overview-done-*.md` / `plan-request.md` files: dated historical plan records authored before the rename — they accurately describe the package layout at the time and should not be rewritten retroactively.
- This file (`design.md`) itself, lines 195–197 (thread-dump excerpt from the 2026-07-02 investigation): a literal quote of a captured stack trace predating the rename; rewriting it would misrepresent the evidence.
- The Maven `groupId` in `ARCHITECTURE.md` / `pom.xml` (`net.cadrian.macchiato`): unrelated to the Java package rename, still correct.

# Verification
`grep -rn "net\.cadrian\.macchiato\b" --include="*.md"` across the repo shows only: the intentionally-historical files above, the Maven groupId lines, and the newly-authored root `macchiato/AGENTS.md` (which documents this exact history and correctly uses the bare `net.cadrian.macchiato` package only when referring to the separate `Macchiato/` MIDI-filter project or narrating the stale-doc history). No live Macchiato-gui doc left pointing at the wrong package.
---
