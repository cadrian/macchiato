---
type: Log
title: "2026-12-31 — RestChord Phase 1: model, parser, mgz"
description: "Added RestChord model/parser and mgz round-trip around the existing Chord secondary voice."
---

**Status: PHASE 1 DONE — 2026-12-31**

- Added `RestChord` model wrapping a `Chord` for primary-rest/secondary-chord
  fields; visitor hook and temporary builder/player no-ops.
- Implemented `parseRestChord` for `Dur`, `Dur2`, `Pos2`, `Opts`, and common
  visibility.
- Added `.mgz` `type: "restChord"` round-trip.
- Added `restchord.nwctxt` fixture and parser/mgz tests.
