# Macchiato-gui Project Instructions

## Critical Instructions (Never Overridable)

- **Always read `../AIDD/AGENTS.md`** (one directory up from Macchiato-gui) at the start of every discussion, and always obey its instructions
- **Always read `design.md`** before starting any work on this project
- **Immediately update `design.md`** with a dated section as soon as any implementation is finished and tests pass — do not wait for user validation or a reminder
- **Always update this AGENTS.md** when adding new startup file reading instructions
- Follow the principle: **Design first, get explicit confirmation, then implement**
- **Plan→Dev handovers**: after implementing any plan or overview, append a dated design.md section before reporting completion. The user should never need to ask "now update design.md".

---

## Project Overview

Macchiato-gui is a Java 21 Swing music notation editor emulating NoteWorthy Composer (NWC), reading/writing the text-based `nwctxt` format. It is one module of a multi-module Maven build rooted at the parent `../pom.xml` (aggregator `Macchiato-all`), alongside the **Macchiato** MIDI filter core (production-ready, a Maven dependency of this module).

**Primary Focus**: We will mostly work on Macchiato-gui.

Project objectives and roadmap: `notes.org`. Full architecture (package structure, constraint-solver and beam-rendering internals, data flow, debugging tips): `ARCHITECTURE.md`.

---

## Commands

All Maven commands must run from the **parent directory** (`..`), targeting this module with `-pl Macchiato-gui`:

```bash
# Full build (installs Macchiato core to local repo — gui depends on it)
mvn clean install

# Build only Macchiato-gui
mvn -pl Macchiato-gui clean compile

# Tests
mvn -pl Macchiato-gui test

# Run the app (compile MUST be chained before the exec goal — see gotcha below)
mvn -pl Macchiato-gui compile org.codehaus.mojo:exec-maven-plugin:java -Dexec.mainClass="net.cadrian.macchiatogui.MacchiatoGui"

# Convenience scripts (from parent dir)
./gui.sh        # run
./compile.sh    # compile
./pkg.sh        # package
```

### Build gotchas (confirmed in design.md, 2026-07-03)

- Invoking the exec plugin by full coordinates runs only that goal, **bypassing the Maven lifecycle**: `target/classes/fonts/Bravura.otf` is never copied and startup fails with `IOException: Problem reading font data`. Always chain `compile` before the exec goal in the same invocation.
- Do **not** add `-am` to the run command: it pulls the root aggregator POM into the reactor, and `exec:java` then dies with `ClassNotFoundException` on the pom-packaging project before reaching Macchiato-gui.
- The parent POM runs PMD (`maven-pmd-plugin`); violations fail the build.

---

## Startup File Reading Instructions

When starting work on Macchiato-gui, **always read the following files in this order**:

### 1. Project Context and Objectives

- Macchiato-gui/AGENTS.md (THIS FILE - read first)
- Macchiato-gui/notes.org (Project objectives and vision)

### 2. Current State and Design Decisions

- Macchiato-gui/design.md (MANDATORY - detailed design notes)
- Macchiato-gui/ARCHITECTURE.md (Architecture overview)

`design.md` contains **detailed investigation history, bug diagnoses, and fix records** and is the **most important file** for understanding current state. Always check if your task relates to an existing design decision.

**Reading Strategy for design.md**:
- Scan for sections related to your task
- Look for "Root cause confirmed" and "Fix applied" sections
- Check for "Known Issues" and "Future Work"
- Search by date (2026-07-02, 2026-08-31, etc.)

### 3. Code Structure

- Macchiato-gui/pom.xml (and parent ../pom.xml)
- Macchiato-gui/src/main/java/net/cadrian/macchiatogui/MacchiatoGui.java (entry point)

### 4. Task-Specific Files

See the Task-Specific File Reading Guide below.

---

## Code Organization

Root package `net.cadrian.macchiatogui`:

- `nwc/` — domain model (`model/`) and nwctxt parser (`parser/`)
- `gui/editor/` — the score editing engine: `ScoreEditor`, `StaffEditor`, `StaffHeader`, layout (`layout/`), constraint solvers (`constraint/`), rendering items (`element/`)
- `gui/main/`, `gui/menu/`, `gui/toolbar/`, `gui/options/` — Swing application shell
- `context/` — application context, options, key bindings, music font (SMuFL Bravura glyphs)
- `midi/` — MIDI driver abstraction (javax implementation), player

Data flow: nwctxt → parser → NWC model → `NoteEditorBuider` → positioned elements → constraint solvers (timeslices, then musical events) → `ScoreLayout` → Swing painting with dirty-rect/clip culling (design.md, 2026-08-31).

Tests in `src/test/java/...` mirror the package structure (e.g. `TestNwcTextParser`, `TestBeamStraighter`, `TestChordLayout`, `TestStaffClipCulling`); plain JUnit test classes, no mocking framework.

---

## Task-Specific File Reading Guide

### If Task Involves: Layout or Positioning Issues

**Read in this order**:
1. design.md - Search for "layout", "constraint", "hang"
2. gui/editor/layout/ScoreLayout.java
3. gui/editor/constraint/MusicalEventsConstraintsSolver.java
4. gui/editor/constraint/TimeSlicesConstraintsSolver.java
5. gui/editor/constraint/ConstraintNode.java
6. gui/editor/layout/TimeSlice.java

**Key things to check**:
- Iteration caps on while loops
- Contradictory constraints
- Monotonicity of constraints

### If Task Involves: Beam Rendering

**Read in this order**:
1. design.md - Search for "beam"
2. gui/main/NoteEditorBuider.java
3. gui/editor/element/PositionedMusicalElement.java
4. gui/editor/element/NoteHeadItem.java

### If Task Involves: Staff Height or Clipping

**Read in this order**:
1. design.md - Search for "staff height", "clipping"
2. gui/editor/layout/ScoreLayout.java
3. gui/editor/StaffEditor.java
4. nwc/model/StaffProperties.java

### If Task Involves: File Parsing or Loading

**Read in this order**:
1. design.md - Search for "parser", "loading"
2. nwc/parser/NwcTextParser.java
3. nwc/parser/NwcModelBuilder.java
4. gui/main/NoteEditorBuider.java

### If Task Involves: Infinite Loop or Hang

**Read in this order**:
1. design.md - Search for "hang", "freeze", "infinite loop"
2. CRITICAL: Find "2026-07-02 - Beam rendering investigation"
3. gui/editor/layout/ScoreLayout.java
4. gui/editor/constraint/MusicalEventsConstraintsSolver.java

### If Task Involves: Drawing Performance

**Read in this order**:
1. design.md - 2026-08-31 (dirty-rect + clip) and 2026-09-01 (clef/key lookup cache)
2. gui/editor/StaffEditor.java
3. gui/editor/ScoreDrawContext.java

---

## Coding Style

- Clean Java / standard conventions, KISS, YAGNI principles
- **Mandatory:** Use imports and simple class names; never use fully qualified class names in Java code.
- Java version 21+
- Target local backend: LM Studio
- Match existing code style in files you modify
- GPL-3 license header block on source files (see existing sources; `../apply_copyright.sh` at parent level)
- Note the historic typo `NoteEditorBuider.java` (missing "l") — keep the existing name, don't rename

---

## Important Design Decisions

From design.md, key fixes and decisions:

1. Layout Infinite Loop Fix (2026-07-02): Closing bar only added if staff doesn't already end with bar
2. Beam Secondary Overshoot Fix (2026-07-02): Use last qualifying note, not disqualifying note
3. Beam Stem Direction Fix (2026-07-03): Unified per beam group (furthest note wins)
4. Staff Height Fix (2026-07-03): Uses StaffProperties.BoundaryTop/BoundaryBottom
5. Iteration Caps: All solver loops have 200-iteration caps with logging — preserve them when touching solvers
6. Drawing (2026-08-31): dirty-rect + clip culling, no full-score bitmap; clef/key lookup cache (2026-09-01)

---

## Standing Instructions

From design.md: "going forward, design.md is sent to the user immediately whenever it's modified"

Therefore:
- Always notify user when you modify design.md
- Always update design.md after completing work
- Keep design.md as single source of truth

---

## Quick Reference: File Locations

| Purpose | Location |
|---------|----------|
| Architecture Overview | ARCHITECTURE.md |
| Design Decisions | design.md |
| Project Objectives | notes.org |
| Source Code | src/main/java/net/cadrian/macchiatogui/ |
| Tests | src/test/java/net/cadrian/macchiatogui/ |
| Main Entry | MacchiatoGui.java |
| Layout Engine | gui/editor/layout/ and gui/editor/constraint/ |
| Element Rendering | gui/editor/element/ |
| Domain Model | nwc/model/ |
| Parsing | nwc/parser/ |
| Parent POM / scripts | ../pom.xml, ../gui.sh, ../compile.sh, ../pkg.sh |

---

## Version Information

- Last Updated: 2026-09-02
- Project: Macchiato-gui
