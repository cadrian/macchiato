---
type: Architecture
title: "Macchiato — Package Map"
description: "Fixture conventions in Macchiato/src/test/resources/:"
---


```
Macchiato/src/main/java/net/cadrian/macchiato/
├── Run.java                     # CLI entry point (main → run(args))
├── Sandbox.java                 # standalone MIDI dump utility (debugging)
│
├── common/parser/               # shared parser infrastructure
│   ├── ParserBuffer.java        # tokenizer buffer (position, read-ahead, skip)
│   ├── ParserException.java
│   └── Position.java            # source position for error reporting
│
├── conf/
│   └── Platform.java            # XDG / OS config & runtime dir resolution
│                                #   (copied verbatim from jCircus)
│
├── midi/                        # MIDI domain model (own abstraction over
│   │                            #   javax.sound.midi)
│   ├── Message.java             # typed MIDI message interface
│   ├── Sequence.java            # sequence wrapper
│   ├── Track.java               # track wrapper (in + out)
│   ├── EventVisitor.java
│   ├── MetaMessageType.java     # enum of meta message types + factory/fill
│   ├── ShortMessageType.java    # enum of short message types + factory/fill
│   ├── ControlChange.java       # MPC enum (sliding / switch controllers)
│   ├── message/                 # message abstract bases + visitors
│   │   ├── MetaMessage.java
│   │   ├── MetaEventVisitor.java
│   │   ├── ShortMessage.java
│   │   ├── ShortEventVisitor.java
│   │   ├── m/                   # meta messages
│   │   │   ├── AbstractTextMessage.java
│   │   │   ├── CopyrightMessage.java, CuePointMessage.java,
│   │   │   ├── EndOfTrackMessage.java, InstrumentNameMessage.java,
│   │   │   ├── KeySignatureMessage.java, LyricsMessage.java,
│   │   │   ├── MarkerTextMessage.java, ModulationMessage.java,
│   │   │   ├── SequenceNumberMessage.java, TempoMessage.java,
│   │   │   ├── TextMessage.java, TimeSignatureMessage.java,
│   │   │   └── TrackNameMessage.java
│   │   └── s/                   # short messages
│   │       ├── ChannelPressureMessage.java, ControlChangeMessage.java,
│   │       ├── NoteOffMessage.java, NoteOnMessage.java,
│   │       ├── PitchBendMessage.java, PolyPressureMessage.java,
│   │       └── ProgramChangeMessage.java
│   │
├── ruleset/                     # DSL front-end
│   ├── parser/
│   │   └── RulesetParser.java   # recursive-descent parser (drives ParserBuffer)
│   └── ast/                     # abstract syntax tree
│       ├── Ruleset.java         # defs + classes + filters + imports; simplify()
│       ├── Def.java             # function/procedure + requires/ensures
│       ├── Clazz.java           # class + inheritance + invariant
│       ├── Inheritance.java
│       ├── FormalArgs.java
│       ├── Filter.java          # base; addFilter on Ruleset
│       ├── ConditionFilter.java # expression-conditioned rule
│       ├── BoundFilter.java     # BEGIN/END SEQUENCE/TRACK pseudo-conditions
│       ├── Node.java            # AST node base (position, accept)
│       ├── AbstractCall.java
│       ├── expression/          # all nodes extend Expression
│       │   ├── Identifier.java, DottedExpression.java, IndexedExpression.java
│       │   ├── Binary.java, Unary.java, TypedBinary.java, TypedUnary.java,
│       │   ├── TypedExpression.java, CheckedExpression.java,
│       │   ├── FunctionCall.java, Result.java, Old.java,
│       │   ├── ExistsExpression.java
│       │   ├── ManifestString.java, ManifestNumeric.java, ManifestBoolean.java,
│       │   ├── ManifestRegex.java, ManifestArray.java, ManifestDictionary.java,
│       │   └── ExpressionVisitor.java
│       └── instruction/         # all nodes extend Instruction
│           ├── Block.java, Assignment.java, ProcedureCall.java,
│           ├── If.java, While.java, For.java, Local.java,
│           ├── Emit.java, Next.java, Abort.java, DoNothing.java,
│           └── InstructionVisitor.java
│
└── interpreter/                 # runtime (two-stage: simplify already done)
    ├── Event.java               # typed current-event abstraction
    ├── Function.java, Method.java, Field.java, Callable.java
    ├── ClassDefinition.java, ClassConstructor.java,
    │   ClassField.java, ClassMethod.java
    ├── Identifiers.java         # names of built-in globals (Event, ...)
    ├── InterpreterException.java, ContractException.java,
    │   ObjectInexistentException.java
    ├── core/                    # evaluation engine
    │   ├── Interpreter.java     # run-stage driver (tracks/events/filters)
    │   ├── Context.java         # abstract scope (functions, classdefs)
    │   ├── GlobalContext.java   # globals: System, Arguments, Event, enums
    │   ├── LocalContext.java    # per-def/per-block scope
    │   ├── ExpressionEvaluationVisitor.java  # evaluates TypedExpression
    │   ├── InstructionEvaluationVisitor.java # executes Instruction
    │   ├── BoundFilterVisitor.java   # BEGIN/END sequence/track dispatch
    │   ├── ConditionFilterVisitor.java # condition-dispatch for an event
    │   ├── AssignmentVisitor.java   # assignment target resolution
    │   ├── DefFunction.java         # wraps a Def into a Function
    │   ├── MetaMessageCreationFunction.java, ShortMessageCreationFunction.java
    │   └── classdef/           # ClassDefinitionImpl, MacClassObject, ...
    ├── event/
    │   ├── AbstractEvent.java
    │   ├── MetaEvent.java       # wraps javax MetaMessage
    │   └── ShortEvent.java      # wraps javax ShortMessage
    ├── objects/                 # Mac* runtime value objects
    │   ├── MacObject.java       # base
    │   ├── MacNumber.java, MacString.java, MacBoolean.java,
    │   ├── MacPattern.java, MacMatcher.java,
    │   ├── MacCallable.java, MacFunction.java, MacMethod.java,
    │   ├── MacComparable.java, MacEvent.java, MacRuleset.java,
    │   ├── MacSystem.java       # host of native System.* methods
    │   ├── ReadOnlyField.java, ReadWriteField.java,
    │   ├── AbstractMethod.java
    │   └── container/
    │       ├── MacContainer.java
    │       ├── MacArray.java     # sparse array
    │       └── MacDictionary.java
    └── functions/natfun/        # native (Java) functions
        ├── Native.java, AbstractNativeFunction.java
        ├── AbstractRandomFunction.java, RandomFunction.java,
        │   GaussRandomFunction.java
        ├── AbstractObjectReaderFunction.java,
        │   AbstractObjectWriterFunction.java
        ├── FromStringFunction.java, ToStringFunction.java
        ├── ReadFunction.java, WriteFunction.java
        └── PrintFunction.java
```

# Tests

```
Macchiato/src/test/java/net/cadrian/macchiato/
├── TestRun.java                 # runs .ok/.ko fixtures, compares out/err/MIDI
└── ruleset/parser/TestParser.java # syntax-only parse fixtures
```

Fixture conventions in `Macchiato/src/test/resources/`:
- `run/*.ok` expect exit 0; `run/*.ko` expect exit 1.
- For each fixture `<name>`: `<name>.mid` (input), `<name>.out` (expected
  stdout), `<name>.err` (expected stderr), `<name>.ref.mid` (expected MIDI).
  `*.new` files are written by the test run for diffing.
- `run/default.mid` used when a fixture has no dedicated `-name.mid`.