---
type: Log
title: "2026-12-31 — RestChord stem applies to primary rest group"
description: "RestChord renders the rest above for Stem=Up and below for Stem=Down; the secondary chord uses the opposite stem."
---

**Status: DONE — 2026-12-31**

- `RestChordElement` treats `Stem=Up` as rest above the secondary chord
  (`Stem=Down` below), using the opposite stem direction for the chord group.
