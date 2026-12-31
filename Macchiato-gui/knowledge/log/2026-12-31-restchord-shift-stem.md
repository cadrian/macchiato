---
type: Log
title: "2026-12-31 — Shift-Up/Down stem direction supports RestChord"
description: "Stem direction edits now apply to RestChord as well as sounding elements, flipping rest/chord placement."
---

**Status: DONE — 2026-12-31**

- Extended `toggleStemDirectionOnSelection`/`EditStemDirection` to include
  selected `RestChord` elements and rebuild their `RestChordElement` view.
- Shift-Up/Down (registered `StemDirectionAction`) now flips RestChord stem
  state and therefore rest-above/rest-below orientation.
