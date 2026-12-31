---
type: Plan
title: "Runtime font cache for compact vector PDF output"
description: "Plan for converting bundled OTF/CFF fonts locally into cached TrueType fonts so PDF export and printing share one compact vector pipeline without redistributing modified fonts."
---

# Status

**COMPLETED** (2026-12-31) — font cache, PDF embedding, shared print/export pipeline, tests, and docs complete.

# Goal

Make Macchiato-gui export and print a single compact vector PDF without
shipping modified font files. The PDF pipeline (`PdfExporter`) must embed
subset TrueType fonts calculated from the bundled OTF/CFF originals, with the
derived fonts stored only in a per-user internal cache.

# Rationale

- Current `PdfExporter` embeds EB Garamond TTF subsets, but Bravura and Linux
  Libertine are OpenType/CFF; PDFBox cannot embed those directly, so glyph
  outlines are emitted for every occurrence. Both `Export PDF…` and Linux
  printing (via `PdfExporter` + `lp`) are therefore ~0.6–1 MB.
- NWC’s small PDF embeds subset TrueType fonts (`NWC2STDA`) and contains no
  raster images.
- Modified fonts must not be redistributed, so conversion happens on the user
  machine and resolves only into a local cache, never `src/main/resources` or
  the distributable.

# Scope / locked decisions

- `PdfExporter` remains the single PDF renderer for both Export PDF and printing.
- Linux printing continues to send the generated vector PDF to the selected
  CUPS printer via `lp`; `PrintDocumentPrintable` remains the Java fallback.
- Original OTF/TTF files and their license files stay unchanged.
- Derived font files live under a user cache directory and are keyed by source
  font hash + converter version.

# Architecture

```mermaid
flowchart TD
    RES["Bundled OTF/TTF resources"] --> HASH["FontCache key (SHA-256 + version)"]
    HASH --> CACHE{"Cached TTF exists?"}
    CACHE -->|yes| LOAD["Load derived TTF"]
    CACHE -->|no| CONV["OTF/CFF -> TTF converter"]
    CONV --> WRITE["Atomic write to user cache"]
    WRITE --> LOAD
    LOAD --> PDF["PdfExporter\nPDType0Font subset"]
    PDF --> EXPORT["Export PDF"]
    PDF --> PRINT["PrintJobRunner (lp / fallback)"]
    LOAD -.failure.-> FALLBACK["Current outline rendering fallback"]
```

# Planned phases

## Phase 1: Font cache service — DONE (2026-12-31)

**Commit message:** `Add runtime font conversion cache`

- New font cache service (e.g. `context.FontCache` or `nwc.font.FontCache`):
  - resolve bundled font resource;
  - compute SHA-256 of source bytes plus converter version;
  - use per-user cache directory (`ApplicationOptions` folder or XDG cache /
    `~/.cache/macchiato-gui/fonts`);
  - atomic temp-file write and rename; handle concurrent generation and
    corrupted files by deleting/recreating;
  - expose an `InputStream`/path for a converted TTF and a `tryGet` API that
    returns `null` when conversion is unavailable.
- Conversion is isolated behind a `FontConverter` interface. The initial
  implementation invokes the locally installed Python `fontTools` module and
  falls back to the existing outline path when unavailable; a pure-Java
  converter can replace it behind the same interface later.
- Never write derived fonts into the repository or packaged resources.

## Phase 2: Use cached TTF in PdfExporter — DONE (2026-12-31)

**Commit message:** `Embed cached font subsets in vector PDF export`

- Extend `EmbeddingFontDrawer` font mapping to resolve Bravura, Bravura Text,
  Linux Libertine and existing EB Garamond resources through the cache where
  appropriate.
- Load the cached TTF with `PDType0Font.load(document, stream, true)` and cache
  the resulting `PDFont` per document/resource.
- Keep the existing outline fallback for conversion failure or unsupported
  fonts, so export/printing never fails solely because the cache cannot be
  built.
- Verify glyph metrics/encoding match the original OTF rendering (SMuFL
  codepoints and text metrics).

## Phase 3: Unify print and export settings — DONE (2026-12-31)

**Commit message:** `Share compact vector PDF output between print and export`

- Confirm `PrintJobRunner` (Linux `lp` path) and `Export PDF…` both use
  `PdfExporter` with the same font cache and page settings.
- Keep the Java `PrintDocumentPrintable` fallback path functional for non-Linux
  systems; it can retain vector rendering without affecting the cache.
- Ensure conversion completes off the EDT and surfaces progress/cancellation
  consistently for both print and export workers.

## Phase 4: Tests and docs — DONE (2026-12-31)

**Commit message:** `Document and verify internal font cache output`

- Tests: cache hit/miss, converter version invalidation, corrupt-cache recovery,
  concurrent access, fallback when converter unavailable.
- PDF assertions: Bravura/Libertine cases use embedded subset fonts, no raster
  images, page count preserved, output size below an agreed threshold on a
  fixture score.
- Verify `Export PDF` and Linux print (`lp`) produce equivalent compact PDFs.
- Update `knowledge/architecture/printing-and-page-layout.md`,
  `knowledge/context/gap-analysis.md` if relevant, and append the dated log
  entry.

# Risks

- Font conversion is nontrivial (cubic CFF → quadratic TrueType); keep the
  interface isolated and fallback safe.
- The derived cache is per-user local data; it must be invalidated when the
  converter or source font changes.
- Do not commit generated font files; licensing stays satisfied because only
  original bundled fonts are distributed.
