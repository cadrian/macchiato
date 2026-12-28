---
type: Rule
title: "Macchiato-gui — Working Agreement"
description: "Design-first workflow, log discipline, and staging rules for Macchiato-gui work sessions."
---


- **Design first**, get explicit confirmation, *then* implement.
- Every design decision gets recorded in `knowledge/log/YYYY-MM-DD-<description>.md` as we go.
- **Stage only what was changed in the session.** Never stage unrelated pre-existing files. If `git status` shows untracked files you didn't create, leave them unstaged.
- **Keep `knowledge/context/gap-analysis.md` correct.** Its parser/model/builder/drawing claims are evidence-based, not aspirational: verify against the actual code (parse method, model field, `NoteEditorBuider` visit, `*Element.draw`) before writing them, and update the doc in the same change that alters any of those stages.

- **`AIDD/` is an external repository: never edit files under `AIDD/`.** Keep
  third-party notices and knowledge updates inside `Macchiato-gui/`.
