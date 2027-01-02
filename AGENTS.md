# Macchiato — Repo Orientation

Orientation hints for AI agents working in this repository. Topic-organized
knowledge for the two sub-projects lives in each project's `knowledge/` folder
(indexed by `knowledge/_index.md`):

- `Macchiato-gui/` → `Macchiato-gui/knowledge/` — start via `Macchiato-gui/AGENTS.md`
- `Macchiato/` → `Macchiato/knowledge/` — start via `Macchiato/AGENTS.md`

Start there, not from this file. If anything here conflicts with a
sub-project's `AGENTS.md` or `knowledge/`, the sub-project's docs win.

## AIDD — mandatory

**Before starting work, ensure the AIDD submodule is initialized:** run
`git submodule update --init --recursive` (or clone with
`--recurse-submodules`). If `AIDD/AGENTS.md` is missing, initialize the
submodule before doing anything else.

`AIDD/AGENTS.md` **MUST** be read and followed. It defines the working
discipline for this repo: behavior (stay critical, anti-sycophantic, verify
claims against the actual state), communication (answer first, evidence over
assertion, no preamble/recap), and action (surgical changes, don't commit or
push unprompted, don't guess APIs — read the source). Read it before starting
any work and obey it throughout.

`AIDD/` is a git submodule of `ai-driven-dev/framework` tracking `main`,
updated via `bin/update_aidd.sh`. Its `aidd_docs/memory/*.md` describe the AIDD framework
itself (Node.js/pnpm/plugin marketplace), not Macchiato — load Macchiato facts
from `Macchiato/knowledge/` and `Macchiato-gui/knowledge/`. AIDD's AGENTS.md
discipline still applies.

## Repo shape

```
Macchiato/                 (parent dir, not a git repo)
├── macchiato/             ← this git repo (remotes: public, private, aidd-upstream, clawd)
│   ├── AIDD/              git submodule of ai-driven-dev/framework — read its AGENTS.md (mandatory)
│   ├── Macchiato/         MIDI filter/processor (own DSL + interpreter)
│   ├── Macchiato-gui/     ACTIVE DEV — Swing NWC-replacement editor
│   ├── Macchiato-Eclipse/ Eclipse scaffolding (unused)
│   ├── old/, resources/   legacy + PMD ruleset / Eclipse profiles
│   ├── docs/              ad-hoc docs (e.g. superpowers plans)
│   ├── pom.xml            parent POM, modules = [Macchiato, Macchiato-gui]
│   └── bin/               helper scripts (gui.sh, compile.sh, pkg.sh, ci.sh, …)
├── macchiato.wiki/        GitHub wiki clone — user guides + Macchiato DSL docs
└── test/                  ad-hoc MIDI test fixtures
```

`macchiato/` is the only git repo here; the sibling `../macchiato.wiki/` is a separate repo.
The parent `Macchiato/` directory is a different project from `Macchiato-gui/` —
when a task says "Macchiato" ambiguously, check which one is meant.

## The two sub-projects

1. **`Macchiato/`** — MIDI file processor / "humanizer". Custom DSL (parser +
   two-stage interpreter: Simplify then Run) that rewrites MIDI files rule by
   rule. Production-ready. Package `net.cadrian.macchiato` (no `gui`).
   User guides and grammar/semantics: `../macchiato.wiki/` (`Home.md`,
   `Macchiato-*.md`, and canonical `{Syntax,Semantics,Design}.md`).
   Architecture, rules and logs: `Macchiato/knowledge/`.

2. **`Macchiato-gui/`** — Swing score editor replacing NoteWorthy Composer while
   staying `.nwctxt`-compatible. This is where active work happens. Package
   `net.cadrian.macchiatogui`. Architecture, rules, logs and plans live in
   `Macchiato-gui/knowledge/`.

## Packages

- `Macchiato-gui/` → `net.cadrian.macchiatogui` (main class
  `net.cadrian.macchiatogui.MacchiatoGui`)
- `Macchiato/` → `net.cadrian.macchiato`

Use the appropriate package when editing Java or writing run commands.

## Build / run

```bash
cd macchiato/
mvn -pl Macchiato,Macchiato-gui -am clean install   # = ./bin/compile.sh
./bin/gui.sh                                         # builds + runs the Swing app
mvn -pl Macchiato-gui test                           # Macchiato-gui unit tests
```

- Java 21+ / Maven. GUI runs with Linux AWT/Java2D flags tuned in `bin/gui.sh`.
- Parent POM configures a PMD ruleset (`resources/ruleset.xml`) but runs in
  `report` mode only — not enforced on build.
- `Macchiato-gui` depends on `Macchiato` (module) + FlatLaf + Gson.
- Fonts (`Macchiato-gui/src/main/resources/fonts/{bravura,smufl}`) are git
  submodules — if they appear empty after a clone, run
  `git submodule update --init`.

## Macchiato knowledge

Macchiato (MIDI processor) knowledge lives under `Macchiato/knowledge/`. Start
with `_index.md` (startup reading order + topic map). `Macchiato/AGENTS.md`
holds the critical instructions and commands.

- `context/` — project overview, purpose, users, status
- `architecture/` — overview, parse/simplify/run pipeline, package map,
  language summary
- `rules/` — working agreement (design first, log discipline, coding style)
- `log/` — dated investigation log (append after each fix; never rewrite)
- `reference/` — file locations

`../macchiato.wiki/` hosts user guides for both tools plus the canonical
Macchiato DSL reference (syntax, semantics, design).

## Macchiato-gui knowledge

All Macchiato-gui knowledge is organized under `Macchiato-gui/knowledge/`. Start
with `_index.md` (startup reading order + topic map). `Macchiato-gui/AGENTS.md`
holds the critical instructions and commands.

- `context/` — vision, roadmap, NWC gap analysis
- `architecture/` — overview, package map, layout engine, rendering/parsing
  pipelines, action system
- `rules/` — working agreement, coding style, solver safety, build gotchas,
  task guides
- `log/` — dated investigation log (append here after each fix; never rewrite)
- `plans/` — active + completed plans
- `reference/` — file locations, known issues
- `nwc/` — NWC reference (what we emulate)

`Macchiato-gui/notes.org` is the product vision / backlog; `../macchiato.wiki/`
hosts user guides for both tools and the Macchiato (MIDI filter) DSL reference.

## Working agreement

- **NEVER write personal/home server hostnames, addresses, or private remote URLs in any repo file, knowledge entry, log, plan, README, or wiki page.** Refer to them generically (for example "private Gitea" / "private remote").
- **NEVER commit, amend, tag, rebase, or push.** Only the human owner commits and pushes. Leave changes in the working tree and, if useful, suggest a one-line commit message in the report.
- Design first, get explicit confirmation, then implement.
- After any implementation with passing tests, append a dated entry to
  `Macchiato-gui/knowledge/log/` and tell the user it changed.
- Java 21, KISS/YAGNI; imports + simple class names.
- Constraint-solver loops carry an iteration cap by design — keep it.