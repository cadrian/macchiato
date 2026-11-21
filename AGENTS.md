# Macchiato — Goose Orientation Notes

This file is Goose's own memory/hints for the `macchiato/` repo (loaded as
`AGENTS.md`-equivalent context; Goose reads `AGENTS.md`/`.goosehints` up the
directory hierarchy from CWD to repo root). It complements, but does not
replace, the mandatory reading rules already declared in
`Macchiato-gui/AGENTS.md`. If anything here conflicts with
`Macchiato-gui/AGENTS.md` or `Macchiato-gui/design.md`, those two win —
this file is Goose-environment orientation, not project policy.

## Repo shape (this checkout)

```
/home/cadrian/Workspace/Dev/Macchiato/          # not a git repo itself
├── macchiato/                                  # git repo (remotes: public=github, private, aidd-upstream, clawd)
│   ├── AIDD/                                   # git-subtree of ai-driven-dev/framework (pulled via update_aidd.sh)
│   │   └── AGENTS.md                           # AIDD framework's own AGENTS.md — generic AI-pilot guidelines,
│   │                                           #   NOT Macchiato-specific. Its memory files under aidd_docs/memory/
│   │                                           #   describe the AIDD framework project, not Macchiato.
│   ├── Macchiato/                               # MIDI filter/processor — production-ready, own DSL+interpreter
│   ├── Macchiato-Eclipse/                       # Eclipse project scaffolding (empty-ish)
│   ├── Macchiato-gui/                           # ACTIVE DEV — Swing NWC-replacement editor. Primary work area.
│   ├── old/, resources/ (PMD ruleset, eclipse cleanup profile)
│   ├── pom.xml                                  # parent POM, modules = [Macchiato, Macchiato-gui]
│   ├── gui.sh / compile.sh / pkg.sh             # run / build-all / debian-package scripts
│   └── update_aidd.sh                           # `git subtree pull --prefix=AIDD aidd-upstream main --squash`
├── macchiato.wiki/                              # GitHub wiki clone: Design.md, Syntax.md, Semantics.md (Macchiato DSL docs)
└── test/                                        # ad-hoc MIDI test fixtures (laboheme.mid, mid2wav.sh)
```

`macchiato/` is the only git repository; `macchiato.wiki/` is a separate repo
(GitHub wiki). The parent `Macchiato/` directory (capital M, no suffix) is a
**different project** from `Macchiato-gui/` — don't confuse the two when a
task mentions "Macchiato" ambiguously; ask or check context first.

## The two sub-projects

1. **`Macchiato/`** — MIDI file processor / "humanizer". Custom DSL (parser +
   two-stage interpreter: Simplify then Run) that rewrites MIDI files rule by
   rule. Production-ready, used by real songs (Rex Potam). Grammar and
   semantics documented in `macchiato.wiki/Syntax.md`, `Semantics.md`,
   `Design.md`. Package: `net.cadrian.macchiato` (no `gui` suffix).
   Maven artifact `net.cadrian.macchiato:Macchiato`.

2. **`Macchiato-gui/`** — Swing desktop score editor, aiming to replace
   NoteWorthy Composer (NWC) while staying `.nwctxt`-file-compatible. This is
   where almost all current work happens. Full architecture is documented in
   `Macchiato-gui/ARCHITECTURE.md` and living investigation history in
   `Macchiato-gui/design.md`.

## ⚠️ Stale-doc alert: package name

`Macchiato-gui/ARCHITECTURE.md` and `Macchiato-gui/AGENTS.md` still say the
main package is `net.cadrian.macchiato` — **this is out of date**. Commit
`43853aa` ("Renamed Macchiato-gui parent package to avoid conflicts with
Macchiato") moved everything to **`net.cadrian.macchiatogui`**. Verified on
disk: 160 files under
`Macchiato-gui/src/main/java/net/cadrian/macchiatogui/`, 0 under the old
`net.cadrian.macchiato/` path. Main entry point is now
`net.cadrian.macchiatogui.MacchiatoGui` (confirmed by `gui.sh`'s
`-Dexec.mainClass=net.cadrian.macchiatogui.MacchiatoGui`).

**When editing Java source or writing run commands, always use
`net.cadrian.macchiatogui.*`**, and treat any doc snippet that says
`net.cadrian.macchiato.*` (without the `gui`) for Macchiato-gui code as
stale — verify against the actual file tree instead of trusting the doc
literally. (This does not affect the separate `Macchiato/` MIDI-filter
project, whose real package is `net.cadrian.macchiato` without `gui`.)

## Build / run (verified working)

```bash
cd macchiato/
mvn -pl Macchiato,Macchiato-gui -am clean install   # = ./pkg.sh's first half, or use ./compile.sh
./gui.sh                                             # builds + runs the Swing app (AWT/Java2D flags tuned for Linux)
mvn -pl Macchiato-gui test                           # run Macchiato-gui unit tests (JUnit; 9 test classes currently)
```

- Java 21 (verified: `/usr/lib/jvm/java-21-openjdk-amd64`, Maven 3.9.9 present in this env).
- Parent POM enables a PMD ruleset (`resources/ruleset.xml`) but the `check`/`cpd-check` goals are commented out — PMD runs in `report` mode only, not enforced on build.
- `Macchiato-gui` depends on `Macchiato` (module dependency) + FlatLaf (look&feel) + Gson.
- Fonts: `Macchiato-gui/src/main/resources/fonts/{bravura,smufl}` are **git submodules** (Bravura SMuFL music font + SMuFL spec). If they appear empty after a fresh clone, run `git submodule update --init`.

## Where the real design memory lives

- **`Macchiato-gui/design.md`** (~1900 lines) — dated, chronological log of every bug investigation, root cause, and fix in the GUI editor (layout hangs, beam rendering, staff height, playback perf, clef/key cache, etc.). This is the single most important file for any Macchiato-gui task; read it before touching layout/constraint/beam/staff/parsing code, and **append to it, never rewrite it**, per the standing instruction "design.md is sent to the user immediately whenever it's modified."
- **`Macchiato-gui/ARCHITECTURE.md`** — structural overview (package tree, layout-engine data flow, key classes). Good for orientation but has at least one stale detail (see package-name alert above) — cross-check against `analyze` tool output on the actual source tree rather than trusting line-for-line.
- **`Macchiato-gui/notes.org`** — product vision / "what to keep from NWC" / feature backlog (org-mode).
- **`Macchiato-gui/gap_analysis.md`** — NWC-vs-Macchiato-gui `.nwctxt` element compatibility matrix (what's parsed vs. rendered vs. missing: lyrics, dynamics, tempo, text, ties/slurs, page boundaries all currently unrendered/unparsed-stub).
- **`Macchiato-gui/peon-plan/overview-done-*.md`** — dated plan documents from a prior planning agent ("Mistral Vibe" / "peon"), one per completed feature/fix, each with full design rationale, BDD test tables, and implementation steps. Useful as precedent for how this project likes plans structured (Context → Design decisions → Architecture → Affected files → Rules & constraints → BDD acceptance → Test strategy → Implementation steps → Open questions).
- **`macchiato.wiki/`** — Macchiato (MIDI filter) DSL reference: `Syntax.md` (EBNF grammar, mirrored in `Macchiato-gui/notes.org` tail), `Semantics.md`, `Design.md` (parser = blended tokenizer/analyzer; interpreter = Simplify-then-Run).

## AIDD framework caveat

`macchiato/AIDD/` is a **git subtree import of an unrelated third-party
project** (`ai-driven-dev/framework`, a generic multi-tool AI-assistant
plugin marketplace: skills/agents/rules/memory for Claude Code, Cursor,
Copilot, etc.). Its `AGENTS.md` and `aidd_docs/memory/*.md` describe *that
framework's own* architecture (Node.js, pnpm, plugin marketplace) — they are
**not** about Macchiato and must not be treated as Macchiato project memory,
despite `Macchiato-gui/AGENTS.md` instructing to "always read `/AIDD/AGENTS.md`
at the start of every discussion." That instruction appears to be a
copy-paste artifact from AIDD's own project-init template (compare
`AIDD/plugins/aidd-context/skills/02-project-memory/assets/templates/AGENTS.md`)
rather than a deliberate Macchiato policy. Treat AIDD's generic guidelines
(plan before code, small increments, evidence over assertion, etc.) as
reasonable general practice, but get Macchiato-specific facts only from
`Macchiato-gui/{AGENTS,design,ARCHITECTURE,notes.org}.md` and the source.

## Task-specific reading map (already defined in `Macchiato-gui/AGENTS.md` — do not duplicate/override, just index here)

| Task area | Primary files (in order) |
|---|---|
| Layout/positioning/constraint hangs | design.md ("layout"/"constraint"/"hang") → `ScoreLayout.java` → `MusicalEventsConstraintsSolver.java` → `TimeSlicesConstraintsSolver.java` → `ConstraintNode.java` → `TimeSlice.java` |
| Beam rendering | design.md ("beam") → `NoteEditorBuider.java` → `PositionedMusicalElement.java` → `NoteHeadItem.java` |
| Staff height/clipping | design.md ("staff height"/"clipping") → `ScoreLayout.java` → `StaffEditor.java` → `StaffProperties.java` |
| File parsing/loading | design.md ("parser"/"loading") → `NwcTextParser.java` → `NwcModelBuilder.java` → `NoteEditorBuider.java` |
| Infinite loop/hang | design.md ("hang"/"freeze") → the 2026-07-02 beam-rendering-investigation entry → `ScoreLayout.java` → `MusicalEventsConstraintsSolver.java` |

All classes above live under
`Macchiato-gui/src/main/java/net/cadrian/macchiatogui/` (see package-name
alert). Use the `analyze` tool on that directory (or with `focus=<Symbol>`)
for call-graph navigation instead of manually grepping — it's faster and
gives call counts (functions called >3× are marked `•N`).

## Working agreement (inherited from `Macchiato-gui/design.md` / `AGENTS.md`, restated for Goose)

- Design first → explicit user confirmation → implement. Never skip straight to code on non-trivial changes.
- After any implementation with passing tests, immediately append a dated section to `Macchiato-gui/design.md` (don't wait to be asked) and tell the user design.md changed.
- Use imports and simple class names; never use fully qualified class names in Java code. Match existing code style (Java 21, KISS/YAGNI).
- Iteration caps (200) exist on all constraint-solver `while` loops by design — don't remove them; if touching solver loops, preserve or extend the cap+logging pattern.
