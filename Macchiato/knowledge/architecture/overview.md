---
type: Architecture
title: "Macchiato — Architecture Overview"
description: "Overview of the Macchiato MIDI processor: technology, parser/simplifier/interpreter layers, data flow, and key classes."
---


# Technology stack

- **Language**: Java 21+
- **Build**: Maven (module `Macchiato`, parent `net.cadrian.macchiato:Macchiato-all:0.0.1-SNAPSHOT`)
- **MIDI I/O**: `javax.sound.midi` (standard JDK SPI)
- **Logging**: SLF4J + logback
- **Runtime deps**: none beyond logging jars (see `Macchiato/src/bin/macchiato` classpath)

# Three layers

```mermaid
flowchart LR
    W["macchiato.wiki (DSL spec)"] -->|defines| P[RulesetParser]
    P -->|parse| R[Ruleset AST]
    R -->|"simplify() (fixpoint)"| S[Simplified Ruleset]
    S -->|"visitors (eval)"| I[Interpreter]
    I -->|writes| M[MIDI file out]
```

1. **Front-end (`ruleset/`)**: `RulesetParser` (hand-written recursive-descent,
   driven over a `ParserBuffer`) produces a `Ruleset` AST. The `ast` package
   models `Def`, `Clazz`, `Filter`, expressions and instructions.

2. **Simplifier (`Ruleset.simplify()`)**: constant-folding / dead-branch pass
   run to a fixpoint before interpretation.

3. **Runtime (`interpreter/`)**: `Interpreter` reads a MIDI `Sequence`, walks
   tracks and events, evaluates filters via visitor classes, and writes the
   emitted events to an output `Sequence`.

# The two stages

Documented in `Design.md` as two interpreter stages:

1. **Simplify** — static analysis on the AST: fold constants, drop dead
   branches. Minimal today (no loop unrolling yet); implemented as a fixpoint
   loop capped at 255 iterations in `Ruleset.simplify()`.

2. **Run** — open the MIDI file, run filters on each event in sequence/track
   order. This is where `Event`, `next`, `emit`, and the `BEGIN/END
   SEQUENCE/TRACK` pseudo-filters take effect.

# Data flow (Run stage)

```
MidiSystem.getSequence(in)
  └─ for each track:
       BEGIN TRACK filter (may `next` to skip whole track)
       for each MidiEvent:
         map to MetaEvent / ShortEvent, set global `Event`
         run condition filters in order (first `next` wins, else emit)
       END TRACK filter
  └─ BEGIN/END SEQUENCE filters wrap the whole loop
MidiSystem.write(sequenceOut, type, out)
```

Output MIDI file type mirrors the input type when the stream is markable;
otherwise guessed from track count (type 1 if >1 track, else 0).

# Key classes

- `net.cadrian.macchiato.Run` — CLI entry (`main` → `run(args)`).
- `net.cadrian.macchiato.Sandbox` — standalone MIDI dump utility (debugging).
- `ruleset/parser/RulesetParser` — parser (also has a `main` for parse-only runs).
- `interpreter/core/Interpreter` — run stage driver.
- `interpreter/core/GlobalContext` / `LocalContext` / `Context` — state & scoping.
- `interpreter/core/{ExpressionEvaluationVisitor,InstructionEvaluationVisitor,
  BoundFilterVisitor,ConditionFilterVisitor}` — tree-walking evaluators.

See `architecture/package-map.md` for the full tree.