---
type: Log
title: "Architecture docs refactored general-to-detailed with Mermaid diagrams"
description: "Status: DONE — 2026-12-29 (Macchiato-gui architecture pages and doc exporter Mermaid support)"
---

**Status: DONE — 2026-12-29**

# What changed

- Refactored `Macchiato-gui/knowledge/architecture/` to read from general to
  detailed and moved class inventories to the end:
  - `overview.md`: system context, layered architecture, runtime model,
    threading, and main load/edit/save/playback flows.
  - `parsing-pipeline.md`: nwctxt import, native `.mgz` load/save, model shape,
    model-to-editor build, incremental vs rebuild edit sync.
  - `layout-engine.md`: time slices, intra/inter-slice constraint relaxation,
    deterministic positioned-element layout, staff geometry, solver guards.
  - `rendering-pipeline.md`: paint passes, staff content, positioned elements,
    headers, sticky overlays, fonts, dirty-rect repaint.
  - `playback-pipeline.md` (new): start-tick resolution, port policy, MIDI
    message generation, automation planners, sequencer setup, play highlight.
  - `action-system.md`: registry-based action architecture, menu/keybinding
    wiring, action kinds, command groups, dialogs.
  - `selection-model.md`: `SelectionManager` range state, boundary semantics,
    painting, keyboard selection, cross-staff preservation.
  - `package-map.md`: package architecture and responsibilities first, detailed
    package tree, key-class inventory last.
- Replaced hand-written ASCII with Mermaid diagrams throughout the architecture
  pages and removed the old class-first opening from `package-map.md`.
- Updated `Macchiato-gui/knowledge/_index.md` architecture reading order to
  general-to-detailed and added the playback page.
- Hardened `Macchiato-doc` exporter Mermaid support:
  - recognizes any fenced `mermaid` code block regardless of extra code/pre
    attributes;
  - emits `<div class="mermaid">` instead of `<pre class="mermaid">`;
  - responsive diagram CSS (`max-width: 100%`, horizontal overflow fallback);
  - Mermaid initialization uses `securityLevel: 'strict'`.

# Verification

- `./bin/export_doc.sh` succeeded.
- Generated architecture pages contain Mermaid `<div class="mermaid">` blocks,
  load `../../assets/mermaid.min.js`, and carry the updated initialization
  script; `docs/html/Macchiato-gui/architecture/index.html` lists the new
  playback page and the general-to-detailed order.
