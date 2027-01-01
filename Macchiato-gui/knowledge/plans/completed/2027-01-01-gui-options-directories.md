---
type: Plan
title: "Options Folders: XDG Directory Entries and NWC Parity"
description: "Plan to expand Tools > Options > Folders with the NWC directory set, using XDG-based defaults and the existing macchiato config directory."
---

# Goal

Make `Tools > Options > Folders` expose the same directory categories as NWC
(`Options > Folders`), using XDG-compliant defaults and the already existing
`$XDG_CONFIG_HOME/macchiato` (fallback `~/.config/macchiato`) config directory.

# Current-state findings

- `FoldersOptionsPanel` currently exposes only two entries: Instrument Tree
  Folder and Plugins Folder, each as a text field with a Browse button.
- `ApplicationOptions` already computes the config directory from
  `XDG_CONFIG_HOME` (fallback `~/.config/macchiato`), stores
  `InstrumentTreeFolder`, and stores the manual `PluginFolders` list.
- Open and Save file choosers start from `ApplicationContext.currentDirectory`,
  which currently initializes to `user.home`.
- `FontCache` already honors `XDG_CACHE_HOME` (fallback
  `~/.cache/macchiato-gui/fonts`); directory resolution is otherwise scattered.
- NWC's Folders tab lists: Song Files, Midi Files, Templates, Backup Files,
  Config Files, Auto Save/Recovery, Instrument Trees, and Object Plugins.
- MIDI import/export, templates, backups, and auto-save/recovery are not
  implemented yet; their directory entries should display and persist for
  future feature wiring without pretending the feature exists.

# Design

## XDG directory bases

Resolve base directories from environment, with Windows equivalents:

| Base | Linux / Unix | Windows |
| --- | --- | --- |
| Config | `$XDG_CONFIG_HOME/macchiato` or `~/.config/macchiato` | `%APPDATA%\macchiato` |
| Data | `$XDG_DATA_HOME/macchiato` or `~/.local/share/macchiato` | `%LOCALAPPDATA%\macchiato` (fallback `%APPDATA%\macchiato`) |
| State | `$XDG_STATE_HOME/macchiato` or `~/.local/state/macchiato` | `%LOCALAPPDATA%\macchiato` |

Keep the existing config directory unchanged so current
`application.properties` and instrument data keep working.

## Directory entries

Add these entries in NWC order, each persisted in `ApplicationOptions`:

| UI label | Option key | Default | Use |
| --- | --- | --- | --- |
| Song Files | `SongFilesFolder` | `<data>/songs` | Initial Open/Save directory |
| Midi Files | `MidiFilesFolder` | `<data>/midi` | Future MIDI import/export |
| Templates | `TemplatesFolder` | `<data>/templates` | Future templates |
| Backup Files | `BackupFilesFolder` | `<data>/backups` | Future backups |
| Config Files | `ConfigFilesFolder` | `<config>` | Display/config reference |
| Auto Save/Recovery | `AutoSaveRecoveryFolder` | `<state>/recovery` | Future recovery |
| Instrument Trees | existing `InstrumentTreeFolder` | `<config>/instruments` | Existing instrument chooser |
| Object Plugins | existing `PluginFolders` | `<data>/plugins` display default | Existing plugin discovery |

- Keep the existing `InstrumentTreeFolder` and `PluginFolders` keys for
  compatibility.
- `ConfigFilesFolder` defaults to the existing config directory; do not move
  `application.properties`.
- For Object Plugins, keep the existing list semantics and Windows/Wine
  discovery. When no manual folder is configured, show `<data>/plugins` as the
  default; discovery still only uses directories that exist.

## Options panel

- Replace the two-field `FoldersOptionsPanel` with eight rows in NWC order,
  keeping the existing text-field + Browse style.
- Resolve each path with the same helper used by `ApplicationOptions`; do not
  duplicate XDG logic in the panel.
- Keep Cancel/Escape behavior: reload persisted options without changing the
  live directories.

## File dialog wiring

- Initialize `ApplicationContext.currentDirectory` from the configured Song
  Files folder when it exists, falling back to `user.home`.
- Open and Save dialogs continue to start from `currentDirectory` and update
  it after choosing a file.
- Changing Song Files in Options affects the next dialog start through the
  existing `currentDirectory` initialization path; no extra dialog state is
  introduced.
- Midi, Templates, Backup, Config, and Auto Save/Recovery entries are stored
  and displayed only until their features exist.

# Phases

## Execution protocol

- At the start of each phase, remind the owner of that phase's one-line commit
  message.
- Before starting the next phase, run `git status --short` and check that the
  previous phase has no uncommitted files. Do not start the next phase until
  the owner has committed it; report any remaining changes.
- Never commit, amend, tag, rebase, or push; the owner commits.

## Phase 1 — XDG resolver and directory options

- Add an XDG directory resolver with testable environment input in the
  `context` package.
- Extend `ApplicationOptions` with the new keys, defaults, getters, setters,
  and invalid-path handling consistent with existing folder options.
- Add `TestApplicationOptions` coverage for defaults, round-trip persistence,
  missing/invalid values, and XDG overrides.
- Commit checkpoint message: `Add XDG directory resolver and folder options`

## Phase 2 — Folders options panel

- Rework `FoldersOptionsPanel` to render the eight directory rows in NWC order
  and save all entries.
- Keep the existing text-field + Browse style and Cancel/Escape behavior.
- Commit checkpoint message: `Show all folder options in NWC order`

## Phase 3 — Song Files dialog wiring

- Initialize `ApplicationContext.currentDirectory` from the resolved Song
  Files folder when available, falling back to `user.home`.
- Verify Open and Save dialogs start in the configured folder and update
  `currentDirectory` after a file is chosen.
- Commit checkpoint message: `Use configured Song Files folder for file dialogs`

## Phase 4 — Documentation and verification

- Update `../macchiato.wiki/Macchiato-gui-Options.md` with the directory list
  and XDG paths.
- Append the knowledge log entry and run `bin/export_doc.sh`.
- Run `./ci.sh` and confirm it passes.
- Commit checkpoint message: `Document XDG folder options and verify`

# Acceptance

- `Tools > Options > Folders` shows all eight NWC directory entries in order.
- Defaults honor XDG config/data/state directories, with config still using the
  existing `~/.config/macchiato` path.
- Options round-trip through `application.properties`.
- Open and Save dialogs start in the configured Song Files folder when it
  exists, otherwise `user.home`.
- Existing Instrument Trees and Object Plugins behavior remains compatible.
- `./ci.sh` passes.

# Outcome (2027-01-01)

Implemented all four phases: XDG resolver and directory options, NWC-ordered
Folders panel, Song Files dialog wiring (including live update after Options
OK), wiki documentation, log entry, and export. See
`log/2027-01-01-options-folders-xdg.md`.
