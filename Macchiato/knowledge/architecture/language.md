---
type: Architecture
title: "Macchiato Language — Summary"
description: "Orientation summary of the Macchiato DSL: program shape, modules, filters, and native tools; the wiki is canonical."
---


> **Canonical reference is the wiki** (`../macchiato.wiki/`):
> `Syntax.md` (constructs), `Semantics.md` (events, native tools, defs,
> modules, OOP, existence), `Design.md` (formal grammar + design). The same
> wiki also hosts user guides (`Home.md`, `Macchiato-Usage.md`,
> `Macchiato-Tutorial.md`, etc.).
> This page is an orientation summary only — the wiki wins on details.
> Identifiers and field names are case-sensitive; built-in `Event` fields use
> exact capitalization (`Event.Type`, `Event.Channel`, `Event.Velocity`, ...).

# Program shape

A ruleset file contains, in any order (but `import` must precede any filter):
- `import alias "path.mac";` — import a module; access its public defs as
  `alias.Def(...)`. Filters of imported modules run before the importer's.
- `def name(args) { ... }` — function/procedure; optional `requires` /
  `ensures` contracts.
- `class Name (parents) where Invariant { fields; defs }` — OOP (multiple
  inheritance, abstract methods via `;`).
- filters: `<condition> { <instructions> }` — react to events.

Comments: `# line`, `// line`, `/* block */`. Instructions usually end with
`;`, optional where unambiguous.

# Vocabulary

- **Visibility**: names starting uppercase are public across module boundaries;
  lowercase are private. Applies to defs, classes, and (for OOP) members.
- Identifiers `[A-Za-z_][0-9A-Za-z]*`.

# Instructions

block `{...}` · procedure call `name(e1,e2)` · assignment `x = e` (arrays and
dictionaries auto-create on assignment) · `if e then {...} else {...}` (blocks
mandatory) · `while e {...} else {...}` · `for v in cont {...}` /
`for k,v in cont {...}` · `local x = e;` (defs only, not filter blocks) ·
`emit [e] [at tick];` · `next;` (skip current event; in `BEGIN TRACK`, skips
the whole track).

# Expressions & operators

- Literals: integer number, `"string"`, `/pattern/`, `[array]`, `{k:v dict}`,
  `true`, `false`, identifier, `Result`.
- Postfix: `e.k` (field/method), `e[i]` (index/key), `e exists`.
- Binary: `or` `and` `xor` · `~` (string =~ pattern) · `=` `!=` `<` `<=` `>`
  `>=` · `+` `-` `*` `/` `\` `^` (`+` also concatenates strings).
- Unary: `+x` `-x` `not x`, prefix `old e` (for contracts).

# Global variables

| Name | Meaning |
|------|---------|
| `Event` | current MIDI event (see fields below) |
| `Arguments` | array of strings after `--` on the CLI |
| `Result` | def-local return value |
| `System` | native toolbox (see below) |

`Event` fields (only defined for the relevant message type): `Tick`, `Type`,
`Sequence`, `Text`, `Bpm`, `Numerator`, `Denominator`, `Metronome`, `Ticks`,
`KeySig`, `Mode`, `Channel`, `Velocity`, `Pitch`, `Pressure`, `Mpc`, `Value`,
`Patch`. Event *types* are upper-case constants (`NOTE_ON`, `NOTE_OFF`,
`CONTROL_CHANGE`, `TEMPO`, `TIME_SIGNATURE`, …) which also act as creation
functions (`NOTE_ON(channel, pitch, velocity)`, etc.). `CHANNEL_PREFIX` is not
yet implemented.

# Native tools

`System.*` functions: `Random(max)`, `GaussRandom(range)`, `Read(file)`,
`Write(file, value)`, `ToString(value)`, `FromString(data)`, `Print(string)`.
`Read`/`Write`/`ToString`/`FromString` serialize whole objects in a JSON-like
notation (records sparse array indexes; no `null`).

Data-structure methods:
- Array (sparse): `Size`, `Has`, `ForEach`, `Map`, `Sort`.
- Dictionary (string keys): `Size`, `Has`, `ForEach`, `Map`.
- Pattern: `Matcher(str)`; Matcher: `Matches`, `Group(n|"name")`.
- Function/Method object: `Invoke(args...)`.

# Existence, not null

There is **no `null`**. Use the `exists` operator to test whether an array
index, dict key, variable, or field has been assigned. Values, once assigned,
can be reassigned but never unassigned. Non-existent values cannot be passed
as arguments.

# Contracts & OOP (Eiffel-influenced)

- `def` contracts: `requires` (precondition) / `ensures` (postcondition) —
  booleans, arrays, or dicts that must all be true; anything else is an error.
- Classes: invariant via `where`; method postconditions must honor all
  precursors'; preconditions may honor any precursor's. Multiple inheritance
  name-clash resolution rules in `Semantics.md`.