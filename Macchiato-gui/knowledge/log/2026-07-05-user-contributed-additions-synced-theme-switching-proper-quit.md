---
type: Log
title: "2026-07-05 — User-contributed additions synced (theme switching, proper quit)"
description: "User made these changes directly (not implemented by me) and shared the updated module; synced my copy to match. "
---


User made these changes directly (not implemented by me) and shared the
updated module; synced my copy to match. Documenting for the record, no
design decisions needed on my end — purely descriptive.

**Light/Dark theme switching:**
- `MacchiatoGui.java`: registers both `FlatDarkLaf` and `FlatLightLaf` via
  `installLafInfo()` (previously only dark was available), defaults to
  `FlatLightLaf` on startup (was hardcoded dark), and adds Linux-specific
  window-decoration setup (`JFrame`/`JDialog.setDefaultLookAndFeelDecorated(true)`
  gated on `SystemInfo.isLinux`).
- `HelpMenu.java`: new "Look and Feel" submenu, listing every installed
  FlatLaf variant as a radio button; selecting one calls
  `UIManager.setLookAndFeel(...)` then `context.getHelpActions().lookAndFeelChanged(className)`.
- `HelpActions` interface: new `lookAndFeelChanged(String className)` method.
- `MainFrame`: new `HelpActionsImpl`, whose `lookAndFeelChanged()` calls
  `SwingUtilities.updateComponentTreeUI(MainFrame.this)` to apply the new
  theme live, no restart needed.
- `NoopGuiActions`: updated with no-op implementations of the two new
  interface methods (`lookAndFeelChanged`, `quitApplication`) to stay in
  sync with the expanded interfaces.
- Custom-painted UI elements made theme-aware instead of hardcoded for dark
  mode: `StaffEditor` (focus highlight fill + border, via
  `FlatLaf.isLafDark()` and `UIManager.getColor("TextField.selectionBackground")`),
  `ScoreEditor` (background/foreground via `UIManager` keys instead of
  `Color.lightGray`/`Color.black`), `ButtonTabComponent` (close-button X
  color and rollover color).

**Proper quit handling (previously just `EXIT_ON_CLOSE`, no interception):**
- `FileActions` interface: new `quitApplication()` method.
- `FileMenu`: new "Quit" item (Ctrl+Q) wired to it.
- `MainFrame`: `setDefaultCloseOperation` changed from `EXIT_ON_CLOSE` to
  `DO_NOTHING_ON_CLOSE`; added a `WindowListener` so the window's own close
  button also routes through the same path; both funnel into a new
  `closeApplication()` (disposes + `System.exit(0)`, with a TODO noting it
  should eventually prompt to save unsaved files first — not implemented
  yet).

**Other:** default window size increased from 800×600 to 1024×768;
`flatlaf` dependency bumped 3.6 → 3.7.1 (needed for the LAF-switching APIs
used above).

Verified: none of this conflicts with or touches the beam/staff-height work
from this session — all changes are additive and orthogonal. Synced files:
`MacchiatoGui.java`, `NoopGuiActions.java`, `ScoreEditor.java`,
`StaffEditor.java`, `ButtonTabComponent.java`, `MainFrame.java`,
`FileActions.java`, `FileMenu.java`, `HelpActions.java`, `HelpMenu.java`,
`pom.xml`.

---
