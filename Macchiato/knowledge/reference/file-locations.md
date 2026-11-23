---
type: Reference
title: "Macchiato — File Locations"
description: "Quick lookup of source, test, fixture, example, script, and logging paths for Macchiato."
---


| Purpose | Location |
|---------|----------|
| Source code | `Macchiato/src/main/java/net/cadrian/macchiato/` |
| Tests | `Macchiato/src/test/java/net/cadrian/macchiato/` |
| Test fixtures | `Macchiato/src/test/resources/run/` and `.../syntax/` |
| Examples / rulesets | `Macchiato/src/examples/` |
| Launch script | `Macchiato/src/bin/macchiato` |
| Logging config | `Macchiato/src/conf/logback.xml` |
| Module POM | `Macchiato/pom.xml` |
| Parent POM | `pom.xml` |
| Debian packaging | `Macchiato/debian/`, `pkg.sh`, `Macchiato.deb/` |
| Knowledge base | `Macchiato/knowledge/` (start at `_index.md`) |
| Investigation log | `Macchiato/knowledge/log/` |
| DSL reference (wiki) | `macchiato.wiki/{Syntax,Semantics,Design,Home,Usage,Installation}.md` |
| Runtime fixtures | `Macchiato/local/` (ad-hoc MIDI test files, not committed artifacts) |

# Notes

- `Macchiato/src/bin/macchiato` is the shell launcher.
- `macchiato.wiki/` is a separate git repo, not part of this repo.
- Eclipse scaffolding lives in `Macchiato-Eclipse/` and `Macchiato/.settings`;
  legacy odds and ends in `old/`.