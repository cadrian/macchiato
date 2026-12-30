---
type: Log
title: "2026-12-30 — Printing: name print output after the source file"
description: "Print jobs now use the source file base name as the Java job name so PDF printer output is <source>.pdf; added reusable default PDF filename helper."
---

**Status: DONE — 2026-12-30**

- `PrintJobRunner.printInteractive(...)` now accepts the score/source name (from `ScoreEditor.getName()` in both direct print and Print Preview) and sets `PrinterJob.setJobName(...)` to the source base name, stripping path and extension.
- `PrintJobRunner.jobNameFor(...)` and `pdfFileNameFor(...)` provide consistent naming; `Symphoman-0.nwctxt`/`Symphoman-0.mgz` -> job name `Symphoman-0`, output `Symphoman-0.pdf`.
- Fallback for unnamed scores is `Macchiato` / `Macchiato.pdf`.
- Added `TestPrintJobRunner`.

Verification: `mvn -pl Macchiato-gui -am test` -> `Tests run: 610, Failures: 0, Errors: 0, Skipped: 0`; printed `test/Symphoman-0.nwctxt` to the PDF print service and confirmed output file is `~/PDF/Symphoman-0.pdf`.
