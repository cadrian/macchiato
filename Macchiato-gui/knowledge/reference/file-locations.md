---
type: Reference
title: "Macchiato-gui — File Locations"
description: "Quick lookup of source, test, log, architecture, and documentation paths for Macchiato-gui."
---

# File Locations

| Purpose | Location |
|---------|----------|
| Source Code | `Macchiato-gui/src/main/java/` |
| Tests | `Macchiato-gui/src/test/java/` |
| Printing & page layout | `Macchiato-gui/src/main/java/net/cadrian/macchiatogui/gui/print/` |
| Print Preview UI / print actions | `gui/dialog/PrintPreview*.java`, `gui/action/{PrintPreviewAction,PrintAction,ExportPdfAction}.java` |
| Printing tests | `Macchiato-gui/src/test/java/net/cadrian/macchiatogui/gui/print/` (plus print action/dialog/measure/count tests) |
| PDF export dependencies | `Macchiato-gui/pom.xml`: Maven Central `org.apache.pdfbox:pdfbox` 3.0.8 (FontBox transitive) and `de.rototor.pdfbox:graphics2d` 3.0.5 |
| Bundled fonts | `Macchiato-gui/src/main/resources/fonts/` (Bravura SMuFL, Linux Libertine O, EB Garamond) |
| Release packaging | `packaging/` (shared staging, Linux AppImage, Windows NSIS, icon assets) |
| AppImage build | `packaging/linux/build-appimage.sh`, `AppRun`, `macchiato.desktop` |
| Windows installer build | `packaging/windows/build-installer.sh`, `macchiato.nsi`, `README.md` |
| Shared packaging staging | `packaging/common/stage-app.sh` |
| Core Debian packaging | `bin/pkg.sh` (optional version arg), `Macchiato/pom-debian.xml`, `Macchiato/debian/` |
| Build / CI / packaging scripts | `bin/{compile,ci,pkg,gui,apply_copyright,update_aidd}.sh` |
| CI / release workflows | `.github/workflows/{ci,pmd,release}.yml` |
| Wiki user guide | `../macchiato.wiki/Macchiato-gui-*.md` (separate git repo; start at `Home.md`) |
| Wiki/knowledge HTML export | `bin/export_doc.sh` → `docs/html/` (generated, ignored) |
| Investigation Log | `Macchiato-gui/knowledge/log/` |
| Architecture | `Macchiato-gui/knowledge/architecture/` |
| Project Notes | `Macchiato-gui/notes.org` |
| Build Config | `Macchiato-gui/pom.xml` |
| Parent POM | `pom.xml` |
| Packaging commands | `rules/build-gotchas.md` |

---

