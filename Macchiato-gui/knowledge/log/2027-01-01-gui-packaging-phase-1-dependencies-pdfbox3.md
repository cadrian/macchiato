---
type: Log
title: "2027-01-01 — GUI packaging phase 1: dependency refresh and PDFBox 3"
description: "Updated GUI and parent dependencies, pinned Maven lifecycle plugins, migrated PDF export tests to PDFBox 3, and refreshed stale PDFBox documentation."
---

**Status: DONE — 2027-01-01**

Plan: `plans/active/2027-01-01-gui-packaging.md` (Phase 1).

# Changes

- Parent POM: `slf4j-api` 2.0.17 -> 2.0.20, `logback-classic` 1.5.18 -> 1.6.10,
  PMD 7.13.0 -> 7.31.0, `maven-pmd-plugin` 3.26.0 -> 3.28.0.
- Pinned lifecycle plugins in parent `pluginManagement`: compiler 3.16.0,
  resources 3.5.0, jar 3.5.1, surefire 3.7.0, dependency 3.11.0. Surefire
  previously resolved to 2.17 from Maven defaults.
- `Macchiato-gui`: FlatLaf 3.7.1 -> 3.8.1, Gson 2.13.1 -> 2.15.0, PDFBox
  2.0.29 -> 3.0.8, removed explicit `fontbox` (now transitive through
  PDFBox), graphics2d 0.43 -> 3.0.5, commons-logging 1.3.0 -> 1.4.0.
- `exec-maven-plugin` 3.5.0 -> 3.8.0 in `Macchiato-gui`, `Macchiato-doc`,
  and `gui.sh`.
- `TestPdfExporter`: replaced removed `PDDocument.load(File)` with
  `Loader.loadPDF(File)`.
- Refreshed current docs that still described Debian PDFBox 2.0.29 jars:
  `architecture/printing-and-page-layout.md`, `reference/file-locations.md`,
  `rules/ci.md`, `context/gap-analysis.md`, and `PdfExporter` Javadoc.
  Historical logs and completed plans were left unchanged.

# Verification

- Focused PDF tests: `TestPdfExporter` 3 tests, 0 failures.
- Full `./ci.sh`: 4 (Macchiato) + 716 (Macchiato-gui) + 4 (Macchiato-doc),
  BUILD SUCCESS.
- PMD report:
  `mvn -B -ntp -pl Macchiato,Macchiato-gui -am -DskipTests package pmd:pmd`
  -> BUILD SUCCESS with pre-existing deprecated-rule warnings from
  `resources/ruleset.xml`.
