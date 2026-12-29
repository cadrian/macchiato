---
type: Log
title: "Order plans doc listings by date"
description: "Status: DONE — 2026-12-29 (generated active/completed plan listings now sort newest-first by ISO date prefix)"
---

**Status: DONE — 2026-12-29**

# What changed

- `DocExporter` directory listings under `plans/active/` and `plans/completed/`
  now sort dated plan files newest-first by their `YYYY-MM-DD-` filename prefix
  (ties and undated plans fall back to filename order; subdirectories remain
  first).
- Plan listings state "Ordered newest first by date." and prefix each dated
  entry with an ISO `YYYY-MM-DD` `<time>` label generated from the filename;
  plan files themselves are unchanged.
- Updated `rules/knowledge-maintenance.md` with the listing-order convention.
- Re-exported documentation.

# Verification

- `bin/export_doc.sh` succeeded; `plans/completed/index.html` now lists the
  2026-12-29 plans before older plans.
