---
type: Log
title: "Mermaid diagram readability: natural sizing and narrower layouts"
description: "Status: DONE — 2026-12-29 (stop scaling wide Mermaid diagrams down to unreadable text)"
---

**Status: DONE — 2026-12-29**

# Problem

Some generated Mermaid diagrams, notably the playback pipeline overview,
rendered with very small text because Mermaid emitted responsive SVG widths and
the exporter CSS forced `max-width: 100%` inside the 60rem page column. Wide
left-to-right flowcharts were scaled down instead of kept readable.

# What changed

- `Macchiato-doc` `DocExporter`:
  - Mermaid `flowchart` and `sequence` config now sets `useMaxWidth: false`;
  - diagram CSS uses `max-width: none !important` on SVG while the container
    scrolls horizontally when needed;
  - diagram font size is fixed at 16px and flowchart spacing is tightened.
- Architecture diagrams with long horizontal chains now use top-to-bottom
  layouts: playback overview, overview runtime flows, parsing load/edit flows,
  rendering staff-content flow, and action overview.
- Playback overview is grouped into startup, MIDI build, and playback/UI
  stages.

# Verification

- `./bin/export_doc.sh` succeeded.
- Generated architecture pages contain the new Mermaid initialization options
  (`useMaxWidth: false`, 16px font size) and responsive/scrollable diagram CSS.
