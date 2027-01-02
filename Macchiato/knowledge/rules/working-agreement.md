---
type: Rule
title: "Macchiato — Working Agreement"
description: "Applies to work on the Macchiato/ MIDI processor. "
---


Applies to work on the `Macchiato/` MIDI processor. Root `AGENTS.md` and
`AIDD/AGENTS.md` (mandatory) govern behavior; this file holds sub-project
specifics.

- **NEVER write personal/home server hostnames, addresses, or private remote
  URLs in any repo file, knowledge entry, log, plan, README, or wiki page.**
  Refer to them generically (for example "private Gitea" / "private remote").
- **NEVER commit, amend, tag, rebase, or push.** Only the human owner commits
  and pushes. Leave changes in the working tree; suggest a one-line commit
  message if useful.
- **Design first**, get explicit confirmation, *then* implement.
- **Append a dated entry to `knowledge/log/YYYY-MM-DD-<description>.md`**
  as soon as an implementation is finished and tests pass — before reporting
  completion. Never rewrite history in `log/`.
- **Keep `knowledge/_index.md` current** when adding files (new log entries,
  new architecture pages).
- **Wiki is user documentation and the DSL spec.** The sibling
  `../macchiato.wiki/` repo hosts user guides plus canonical
  `{Syntax,Semantics,Design}.md`. If a grammar/semantics question arises, read
  those pages rather than guessing; if the implementation contradicts the
  wiki, flag it (do not silently "fix" the wiki in the other repo).
- **Coding style** (matches existing sources):
  - Java 21, KISS/YAGNI.
  - Imports + simple class names; no fully-qualified names in code.
  - GPL v3 header on every file; match existing formatting (tabs, brace style).
  - PMD runs in report mode only (parent `resources/ruleset.xml`); existing
    code carries `@SuppressWarnings("PMD...")` where intentional.
- **Stage only what changed in the session.** Don't stage unrelated files.

# Tests before/after

- `mvn -pl Macchiato test` runs `TestRun` (end-to-end `.ok`/`.ko` fixtures)
  and `TestParser` (syntax fixtures) from the module directory.
- Contract tests assert exit code **and** stdout/stderr **and** output MIDI
  bytes; when changing behavior, update the `*.out` / `*.ref.mid` fixtures
  deliberately.

# Build & run

```bash
cd Macchiato/
mvn -pl Macchiato compile      # or: mvn -pl Macchiato test
mvn -pl Macchiato exec:java …  # see root AGENTS.md / bin/gui.sh for full runs
```

CLI: `macchiato <rules.mac> [<in.mid>] [<out.mid>] [-- <args>]` (out defaults
to `<in.mid>.out.mid`).