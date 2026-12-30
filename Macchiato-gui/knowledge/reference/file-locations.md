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
| PDF runtime jars (Debian) | `/usr/share/java/{pdfbox2,fontbox2,pdfbox-graphics2d,commons-logging}.jar` |
| Bundled fonts | `Macchiato-gui/src/main/resources/fonts/` (Bravura SMuFL, Linux Libertine O, EB Garamond) |
| Investigation Log | `Macchiato-gui/knowledge/log/` |
| Architecture | `Macchiato-gui/knowledge/architecture/` |
| Project Notes | `Macchiato-gui/notes.org` |
| Build Config | `Macchiato-gui/pom.xml` |
| Parent POM | `pom.xml` |

---

