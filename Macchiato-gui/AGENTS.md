# Macchiato-gui Project Instructions

## Critical Instructions (Never Overridable)

- **NEVER write personal/home server hostnames, addresses, or private remote URLs in any repo file, knowledge entry, log, plan, README, or wiki page.** Refer to them generically (for example "private Gitea" / "private remote").
- **NEVER commit, amend, tag, rebase, or push.** Only the human owner commits and pushes. Leave changes in the working tree and suggest a one-line commit message if useful.
- **Always read `../AIDD/AGENTS.md`** (one directory up from Macchiato-gui) at the start of every discussion, and always obey its instructions. If it is missing, initialize submodules first with `git submodule update --init --recursive`.
- **Always read `knowledge/_index.md`** before starting any work on this project.
- **Immediately append a dated entry to `knowledge/log/`** as soon as any implementation is finished and tests pass — do not wait for user validation or a reminder.
- Follow the principle: **Design first, get explicit confirmation, then implement**.
- **Plan→Dev handovers**: after implementing any plan or overview, append a dated `knowledge/log/YYYY-MM-DD-<description>.md` entry before reporting completion. The user should never need to ask "now update the log."

---

## Quick Start

1. Read `knowledge/_index.md` for the full topic map and startup reading order.
2. Read `knowledge/context/vision.md` and `knowledge/context/roadmap.md` for project goals.
3. Read `knowledge/rules/working-agreement.md` for design-first policy.

---

## Commands

All Maven commands run from the **parent directory** (`..`), targeting this module with `-pl Macchiato-gui`:

```bash
# Full build (installs Macchiato core to local repo — gui depends on it)
mvn clean install

# Build only Macchiato-gui
mvn -pl Macchiato-gui clean compile

# Tests
mvn -pl Macchiato-gui test

# Run the app (compile MUST be chained before the exec goal)
mvn -pl Macchiato-gui compile org.codehaus.mojo:exec-maven-plugin:java -Dexec.mainClass="net.cadrian.macchiatogui.MacchiatoGui"

# Convenience scripts (from parent dir)
./bin/gui.sh        # run
./bin/compile.sh    # compile
./bin/pkg.sh        # package
```

### Build gotchas

See `knowledge/rules/build-gotchas.md` for full details. Key points:
- Always chain `compile` before `exec:java` so resources (fonts) get copied.
- Do **not** add `-am` to the run command.

---

## Standing Instructions

- **Notify the user immediately** whenever any `knowledge/log/*.md` file is modified.
- **Keep `knowledge/_index.md` up to date** when adding new log entries or plans.
- Use imports and simple class names; never use fully qualified class names in Java code.
- Java 21+, KISS/YAGNI, match existing code style.

---

*Last updated: 2026-11-22*
