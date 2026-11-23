---
type: Architecture
title: "Macchiato — Pipeline (Parse → Simplify → Run)"
description: "RulesetParser(File relativeDirectory, String path) wraps a ParserBuffer over the file. "
---


# Overview

```mermaid
flowchart LR
    SRC[".mac ruleset"] -->|RulesetParser.parse| AST[Ruleset AST]
    AST -->|"Ruleset.simplify() (fixpoint)"| SIM[Simplified AST]
    MID[MIDI input] -->|Sequence| INT[Interpreter]
    SIM --> INT
    INT -->|writes Sequence| OUT[MIDI output]
```

# Stage 1: Parse

`RulesetParser(File relativeDirectory, String path)` wraps a `ParserBuffer`
over the file. Parsing is a recursive-descent analyzer that *drives* the
tokenizer (a tokenizer/analyzer blend — more flexible than a standalone
tokenizer, see `Design.md`).

Produces a `Ruleset` holding:
- `defs` (function/procedure definitions, incl. `requires`/`ensures` contracts)
- `clazzes` (class definitions, incl. inheritance and `where` invariants)
- `filters` (condition + block event rules)
- `rulesets` (imported modules, keyed by import alias)

Key parser behaviors:
- `import` clauses allowed only before any filter (may intermix with `def`).
- Duplicate `def` at same ruleset → parse error.
- Modules: only names starting with an upper-case letter are public across an
  import boundary (encapsulation).

Entry path in `Run.java`:
```java
Ruleset ruleset = parser.parse().simplify();
```

# Stage 2: Simplify

`Ruleset.simplify()` (and `simplify()` on `Def`/`Clazz`/`Filter`/expressions)
rewrites the AST to a fixpoint, capped at 255 iterations. Current work is
minimal:
- remove dead branches where conditions are statically known
- fold operations on constant data (string concatenation, numeric arithmetic)

No loop unrolling yet (documented as possible future work in `Design.md`).

# Stage 3: Run

`Interpreter.run(in, out, args...)`:
1. Reads input `Sequence` (and its MIDI file type if the stream is markable).
2. Allocates an output `Sequence` with the same division/resolution and track
   count.
3. `runTracks`: creates a `GlobalContext`, fires `BEGIN SEQUENCE`, loops
   tracks, fires `END SEQUENCE`.
4. `runTrack`: `BEGIN TRACK`, then per-event `runEvent`, then `END TRACK`.
   A track-level `next` (from `BEGIN TRACK`) skips the whole track.
5. `runEvent`: classifies each `MidiMessage` (meta / sysex / short), sets the
   global `Event` object, calls `filter(context)`.
   - sysex messages pass through unchanged.
   - unknown meta/short types throw `MidiInterpreterException`.
6. `filter(context)`: runs each filter's condition via `ConditionFilterVisitor`;
   the first filter whose block executes `next` short-circuits the rest;
   otherwise the current event is emitted.
7. `MidiSystem.write(sequenceOut, type, out)`.

`BoundFilterVisitor` handles the four pseudo-conditions `BEGIN SEQUENCE`,
`END SEQUENCE`, `BEGIN TRACK`, `END TRACK`.

# CLI contract (`Run.java`)

```
Run <mac file> [<midi input file>] [<midi output file>] [-- <program args>]
```

- args length 0 → usage error, exit 1.
- output file defaults to `<input>.mid.out.mid`.
- `--` splits off `Arguments` passed to the ruleset.
- no input MIDI file → `interpreter.run(args)` on stdin/stdout.
- exit 0 on success, 1 on parse/interpreter/IO/MIDI errors.