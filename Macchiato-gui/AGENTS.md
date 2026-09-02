# Macchiato-gui Project Instructions

## Critical Instructions (Never Overridable)

- **Always read `/AIDD/AGENTS.md`** at the start of every discussion, and always obey its instructions
- **Always read `design.md`** before starting any work on this project
- **Immediately update `design.md`** with a dated section as soon as any implementation is finished and tests pass — do not wait for user validation or a reminder
- **Always update this AGENTS.md** when adding new startup file reading instructions
- Follow the principle: **Design first, get explicit confirmation, then implement**
- **Plan→Dev handovers**: after implementing any plan or overview, append a dated design.md section before reporting completion. The user should never need to ask "now update design.md".

---

## Project Overview

Macchiato-gui is a Java-based music notation editor designed to replace NoteWorthy Composer (NWC). It consists of two components:

1. **Macchiato** (MIDI filter) - Production-ready, in `Macchiato/` directory
2. **Macchiato-gui** (GUI Editor) - Active development, in `Macchiato-gui/` directory

**Primary Focus**: We will mostly work on Macchiato-gui.

---

## Startup File Reading Instructions

When starting work on Macchiato-gui, **always read the following files in this order**:

### 1. Project Context and Objectives

Macchiato-gui/AGENTS.md (THIS FILE - read first)
Macchiato-gui/notes.org (Project objectives and vision)

**Purpose**: Understand the project's main objectives, vision, and improvement ideas.

### 2. Current State and Design Decisions

Macchiato-gui/design.md (MANDATORY - detailed design notes)
Macchiato-gui/ARCHITECTURE.md (Architecture overview)

**Purpose**:
- `design.md` contains **detailed investigation history, bug diagnoses, and fix records**
- This is the **most important file** for understanding current state
- Always check if your task is related to any existing design decisions

**Reading Strategy for design.md**:
- Scan for sections related to your task
- Look for "Root cause confirmed" and "Fix applied" sections
- Check for "Known Issues" and "Future Work"
- Search by date (2026-07-02, 2026-07-03, etc.)

### 3. Code Structure

Macchiato-gui/pom.xml
Macchiato-gui/src/main/java/net/cadrian/macchiatogui/MacchiatoGui.java

**Purpose**: Understand the technical stack and entry point.

### 4. Task-Specific Files

See the Task-Specific File Reading Guide below.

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

---

## Coding Style

- Clean Java / standard conventions
- KISS, YAGNI principles
- Prefer import over fully qualified class names
- Java version 21+
- Target local backend: LM Studio
- Match existing code style in files you modify

---

## Important Design Decisions

From design.md, key fixes and decisions:

1. Layout Infinite Loop Fix (2026-07-02): Closing bar only added if staff doesn't already end with bar
2. Beam Secondary Overshoot Fix (2026-07-02): Use last qualifying note, not disqualifying note
3. Beam Stem Direction Fix (2026-07-03): Unified per beam group (furthest note wins)
4. Staff Height Fix (2026-07-03): Uses StaffProperties.BoundaryTop/BoundaryBottom
5. Iteration Caps: All solver loops have 200-iteration caps with logging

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

---

## Version Information

- Last Updated: 2026-08-16
- Generated by: Mistral Vibe
- Project: Macchiato-gui
