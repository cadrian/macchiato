---
type: Architecture
title: "Macchiato-gui — Parsing Pipeline"
description: "How nwctxt files are read, parsed, modeled, and turned into editor elements."
---

# File Reading Workflow

## Startup Sequence

1. **Main Entry**: `MacchiatoGui.main()`
2. **Look and Feel**: Installs FlatLaf (Light/Dark)
3. **Context**: Creates `ApplicationContext`
4. **Main Frame**: Creates and shows `MainFrame`

## File Loading

1. User selects file via FileMenu
2. `FileActions.openFile()` called
3. Creates `NwcTextParser` for the file path
4. Calls `parser.parse()` → returns `NwcText`
5. Creates `NwcModelBuilder` and calls `build()` → returns `Score`
6. Creates `NoteEditorBuider` and calls `fillEditor()` → populates `ScoreEditor`
7. Triggers `ScoreEditor.computePreferredSize()` → layout computation
8. Layout results in preferred size being set
9. Swing repaints the component

```mermaid
sequenceDiagram
    actor U as User
    participant MF as MainFrame / FileMenu
    participant FA as FileActions
    participant P as NwcTextParser
    participant B as NwcModelBuilder
    participant E as NoteEditorBuider
    participant S as ScoreEditor
    U->>MF: selects file
    MF->>FA: openFile()
    FA->>P: new NwcTextParser(path)
    P-->>FA: NwcText (parse)
    FA->>B: build(NwcText)
    B-->>FA: Score (domain model)
    FA->>E: fillEditor(Score)
    E->>S: populate elements
    E->>S: computePreferredSize()
    S->>S: layout + repaint
```

---

# Important Code Patterns

## Visitor Pattern

Used extensively for processing musical elements:

```java
// Visitor interface
public interface VisibleElementVisitor {
    void visitNote(Note note);
    void visitChord(Chord chord);
    void visitBar(Bar bar);
    // ... etc
}

// Visitable interface
public interface VisitableElement {
    void accept(VisitableElementVisitor visitor);
}

// Implementation
public class Note implements VisitableElement {
    @Override
    public void accept(VisitableElementVisitor visitor) {
        visitor.visitNote(this);
    }
}
```

## Constraint Pattern

```java
public interface Constraint<T> {
    boolean solve();
}

public class ConstraintNode<T> {
    private T object;
    private double position;
    private List<Constraint<T>> constraints = new ArrayList<>();
    
    public boolean solve() {
        boolean result = false;
        for (Constraint<T> constraint : constraints) {
            result |= constraint.solve();
        }
        return result;
    }
}
```

---

