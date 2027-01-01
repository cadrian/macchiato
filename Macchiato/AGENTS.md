# Macchiato Project Instructions

Orientation for AI agents working on the **Macchiato** MIDI processor
(`net.cadrian.macchiato`). Root `AGENTS.md` and `../AIDD/AGENTS.md` (mandatory)
govern overall behavior; this file holds sub-project specifics.

## Critical Instructions (Never Overridable)

- **NEVER write personal/home server hostnames, addresses, or private remote URLs in any repo file, knowledge entry, log, plan, README, or wiki page.** Refer to them generically (for example "private Gitea" / "private remote").
- **NEVER commit, amend, tag, rebase, or push.** Only the human owner commits and pushes. Leave changes in the working tree and suggest a one-line commit message if useful.
- **Always read `../AIDD/AGENTS.md`** (one directory up) at the start of every
  discussion, and obey it. If it is missing, initialize submodules first with
  `git submodule update --init --recursive`.
- **Always read `knowledge/_index.md`** before starting work on this module.
- **Append a dated entry to `knowledge/log/`** as soon as an implementation is
  finished and tests pass — don't wait for validation.
- **Design first, get explicit confirmation, then implement.**
- The public wiki (sibling `../macchiato.wiki/`) holds user guides and the
  canonical DSL spec (`{Syntax,Semantics,Design}.md`). Read it before changing
  language behavior; don't guess.

## Quick start

1. Read `knowledge/_index.md` for the topic map and reading order.
2. Read `knowledge/context/overview.md` for purpose and users.
3. Read `knowledge/rules/working-agreement.md` for the design-first policy and
   coding style.

## Commands

Run from the repository root, targeting this module:

```bash
mvn -pl Macchiato test                     # unit + contract tests
mvn -pl Macchiato compile                  # compile only
mvn -pl Macchiato,Macchiato-gui -am install  # full build
```

CLI (packaged `macchiato` script or via Maven exec):

```
macchiato <rules.mac> [<in.mid>] [<out.mid>] [-- <program args>]
```

Output MIDI defaults to `<in.mid>.out.mid`; args after `--` become the
`Arguments` global in the ruleset.

## Standing instructions

- **Notify the user immediately** whenever `knowledge/log/*.md` changes.
- **Keep `knowledge/_index.md` up to date** when adding log entries or pages.
- Imports + simple class names; never use fully-qualified class names in Java.
- Java 21+, KISS/YAGNI, match existing code style; GPL v3 header on each file.

*Last updated: 2026-11-22*