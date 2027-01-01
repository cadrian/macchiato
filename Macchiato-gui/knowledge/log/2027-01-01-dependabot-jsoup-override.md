---
type: Log
title: "2027-01-01 — Dependabot jsoup override"
description: "Resolved current jsoup advisories by overriding flexmark's transitive jsoup 1.15.4 with 1.23.2 in Macchiato-doc."
---

**Status: DONE — 2027-01-01**

# Investigation

- The public push alert reported 4 vulnerabilities (1 moderate, 3 low),
  matching logback 1.5.18 advisories from the pre-refresh graph.
- Current `master` already uses logback 1.6.10 from the dependency refresh.
- The refreshed dependency graph SBOM still contained transitive jsoup 1.15.4
  via `Macchiato-doc` / `flexmark-all` 0.64.8, matching:
  - `GHSA-65r4-943x-97jj` (high), fixed in 1.23.2
  - `GHSA-pmhh-3w7g-xqp8` (medium), fixed in 1.23.1

# Changes

- Added direct `org.jsoup:jsoup:1.23.2` dependency in `Macchiato-doc/pom.xml`
  to override flexmark's transitive 1.15.4.

# Verification

- `mvn -B -ntp -pl Macchiato-doc dependency:tree` resolves
  `org.jsoup:jsoup:jar:1.23.2:compile`.
- Full `./ci.sh`: Macchiato, Macchiato-gui, and Macchiato-doc tests pass,
  BUILD SUCCESS.
