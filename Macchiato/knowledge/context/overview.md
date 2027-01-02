---
type: Context
title: "Macchiato — Project Overview"
description: "Macchiato is a MIDI file processor. "
---


# What it is

Macchiato is a **MIDI file processor**. It takes a MIDI file, applies
transformations described by a rules file, and emits another MIDI file.

A "filter" in the UNIX sense: input stream in, rule-driven transform, output
stream out. Macchiato does the same for MIDI files instead of text.

Primary use: **humanization**. A score written in a notation tool (e.g.
MuseScore, NoteWorthy Composer) produces mechanically exact MIDI; Macchiato
applies timing/velocity/articulation rules to make it sound human.

# Purpose & users

- Production-ready, in active use by [Rex Potam](https://www.rex-potam.fr/)
  for songs and musical works (see `Macchiato/src/examples/rex-potam*`).
- Ships as a standalone CLI (`macchiato` script) plus a Debian package.
- Also consumed as a Maven dependency by `Macchiato-gui`.

# Domain model

The user writes a **ruleset** in the "Macchiato language": a custom DSL with
C/Python/Go/Eiffel influences. The ruleset reacts to MIDI events by declaring
*filters* (condition + block). The interpreter walks each MIDI event, runs the
matching filters, and emits the original or transformed event.

User documentation and the language reference are in the public wiki
(`../macchiato.wiki/`, a separate git repo):
- `Home.md` — landing page for both tools
- `Macchiato-Installation.md`, `Macchiato-Usage.md`, `Macchiato-Tutorial.md`,
  `Macchiato-Examples.md`, `Macchiato-FAQ.md` — Macchiato user guides
- `Syntax.md` — instruction/expression reference
- `Semantics.md` — events, native functions/objects, defs, modules, OOP
- `Design.md` — formal grammar + technical design

# License & packaging

- GPL v3 (`COPYING`, per-file headers).
- Java 21+, Maven (`Macchiato/pom.xml`, parent `pom.xml`). No runtime deps
  beyond SLF4J + logback (see `Macchiato/src/conf/logback.xml`).
- Debian packaging via `bin/pkg.sh` → `Macchiato.deb/`; launch script
  `Macchiato/src/bin/macchiato` (Debian paths; customize for other setups).

# History note

The Macchiato package is the core (no `gui`); `Macchiato-gui` is a separate,
active Swing score editor that depends on this module. Don't confuse the two:
a bare "Macchiato" task means this MIDI processor, unless context says
otherwise (see root `AGENTS.md`).