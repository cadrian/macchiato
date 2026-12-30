---
type: Log
title: "2026-12-30 — Printing: include Debian PDF jars in GUI exec runtime classpath"
description: "Fixed NoClassDefFoundError when exporting PDF from the GUI: exec-maven-plugin runtime classpath excluded system-scoped PDFBox/Graphics2D jars; added explicit additionalClasspathElements."
---

**Status: DONE — 2026-12-30**

- User reported runtime error on PDF export:
  `NoClassDefFoundError: de/rototor/pdfbox/graphics2d/IPdfBoxGraphics2DFontTextDrawer` from `PdfExportRunner` under `exec-maven-plugin`.
- Cause: `gui.sh` runs `exec:java` with `-Dexec.classpathScope=runtime`; the Maven system-scoped PDFBox/FontBox/PDFBox-Graphics2D/commons-logging jars used for compilation/tests are not included in the exec plugin runtime classpath.
- Fix: configured `exec-maven-plugin` 3.5.0 in `Macchiato-gui/pom.xml` with `additionalClasspathElements` for `${pdfbox.jar.path}`, `${fontbox.jar.path}`, `${graphics2d.jar.path}`, `${commonsLogging.jar.path}`.
- Verified with a temporary `CheckExecCp` main via `mvn -o -pl Macchiato-gui org.codehaus.mojo:exec-maven-plugin:3.5.0:java -Dexec.mainClass=CheckExecCp -Dexec.classpathScope=runtime`: PDFBox-Graphics2D class loads successfully.

Verification: `mvn -o -pl Macchiato-gui -am test -Dsurefire.rerunFailingTestsCount=3` -> `Tests run: 614, Failures: 0, Errors: 0, Skipped: 0`.
