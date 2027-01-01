---
type: Plan
title: "Wiki Restructuring and User Guides for Macchiato and Macchiato-gui"
description: "Plan to reorganize the public wiki around both tools, add task-oriented user guides sourced from the verified knowledge base, and keep GitHub wiki and static HTML export consistent."
---

# Goal

Turn the public wiki (`../macchiato.wiki/` relative to the `macchiato/` repo,
a separate git repository) from an
outdated Macchiato-only DSL reference into a clear, user-facing documentation
site for both tools:

1. **Macchiato** — the MIDI file processor/filter (`net.cadrian.macchiato`).
2. **Macchiato-gui** — the Swing score editor (`net.cadrian.macchiatogui`).

The restructuring must make installation, first use, everyday tasks, keyboard
usage, limitations, and reference material easy to find without exposing the
developer knowledge base as-is.

# Current-state findings

## Wiki repository

- `../macchiato.wiki/` (from the `macchiato/` repo root) is a separate git repo
  (remotes `private` and `public`),
  not part of the main `macchiato/` repository. It has 6 flat Markdown pages:
  `Home`, `Installation`, `Usage`, `Syntax`, `Semantics`, `Design`.
- No `_Sidebar.md`, no `_Footer.md`, no page naming convention for the two
  tools, and no navigation between pages except one
  `[Syntax](Syntax)` link from `Semantics`.
- `Home.md` contains only the original MIDI-filter introduction and GPL
  notice. It does not mention `Macchiato-gui`.
- `Installation.md` says Macchiato is "currently being developped" and has
  "no pre-packaged version yet"; this contradicts the current release
  pipeline (Debian packages for Macchiato; AppImage and Windows NSIS setup
  for Macchiato-gui).
- `Usage.md` only lists four CLI argument bullets. It has no examples,
  tutorial, error guidance, or GUI coverage.
- `Syntax.md`, `Semantics.md`, and `Design.md` are the canonical DSL
  reference and are referenced by repository `AGENTS.md`/knowledge docs.
  Their page names should stay stable.
- Snippets in the current wiki are inconsistent about identifier casing
  (`event.Type` in `Semantics.md`; `Event.type` in `Syntax.md`;
  `Event.Channel`/`Event.Velocity` in shipped examples). The rewritten guide
  must verify accepted spelling against the parser/tests before publishing
  snippets.

## Knowledge base and source material

- **Macchiato**: `Macchiato/knowledge/context/overview.md`,
  `architecture/language.md`, `architecture/pipeline.md`,
  `reference/file-locations.md`, `Macchiato/src/examples/*.mac`, and
  `Macchiato/src/main/java/net/cadrian/macchiato/Run.java`.
- **Macchiato-gui user-facing source material**:
  - `Macchiato-gui/knowledge/nwc/{keyboard-shortcuts,note-toolbar,file-formats,objects,features,scripting}.md`
  - `Macchiato-gui/knowledge/context/{vision,roadmap,gap-analysis}.md`
  - `Macchiato-gui/knowledge/reference/known-issues.md`
  - `Macchiato-gui/knowledge/architecture/{printing-and-page-layout,playback-pipeline}.md`
  - packaging docs (`rules/build-gotchas.md`, `packaging/windows/README.md`)
  - source of truth for final facts: `ActionInitializer`,
    `CharacterShortcutDispatcher`, action classes, `OptionsDialog` panels,
    `ApplicationOptions`, dialogs, and tests.
- Internal reference material is not directly user documentation: it contains
  NWC-vs-Macchiato comparisons, implementation notes, dates, file paths, and
  design logs. The wiki should present user tasks and concise facts, not copy
  internal architecture/log pages.
- Known internal-doc hazards to audit before publishing:
  - `nwc/keyboard-shortcuts.md` mixes official NWC shortcuts with
    Macchiato-gui notes; not every shortcut is implemented.
  - `ActionInitializer` contains many `StubAction` registrations; actual
    behavior must be checked against concrete actions,
    `CharacterShortcutDispatcher`, dialogs, and tests rather than listing all
    registered keys as working.
  - Feature table and implementation-note prose in `gap-analysis.md`
    disagree in places (for example articulation toolbar actions); resolve
    from source/tests before publishing compatibility statements.
  - Macchiato-gui has no `.nwc` binary read, no nwctxt save, no MIDI
    import/export, and no MIDI recording/echo; the user guide must state these
    limits plainly.

## Static export constraints

- `bin/export_doc.sh` runs `Macchiato-doc`, which exports
  `../macchiato.wiki/*.md` to `docs/html/wiki/` alongside the two knowledge
  bases. It currently:
  - copies only `.md` files (no image/asset copying);
  - converts `Home.md` to `Home.html` and creates a generated `wiki/` listing;
  - supports Markdown links/bare page names such as `[Syntax](Syntax)` and
    `.md` references, but not GitHub `[[Page]]` syntax or page anchors;
  - treats `_Sidebar.md`/`_Footer.md` as normal pages (would export them and
    list them under `wiki/`).
- Wiki pages have no OKF frontmatter (correct for GitHub wiki); the exporter
  generates a TOC for pages without frontmatter.
- The exporter root label still calls the wiki "Macchiato DSL reference"; it
  needs to describe both user guides and the DSL reference.

# Documentation architecture

## Navigation and naming

- Keep `Syntax.md`, `Semantics.md`, `Design.md` filenames unchanged because
  repository docs and external links reference them; group them in the sidebar
  as **Macchiato language reference**.
- Use flat GitHub-wiki-compatible pages with prefixes:
  - `Macchiato-*` for the MIDI filter user guide.
  - `Macchiato-gui-*` for the score editor user guide.
  - Shared pages: `Home`, `Installation`, `Development`, `License`.
- Add `_Sidebar.md` with four short sections: Start here, Macchiato (MIDI
  filter), Macchiato-gui (score editor), Reference/Development.
- Rewrite `Home.md` as a landing page:
  - one-paragraph project/tool overview;
  - "Which tool do I need?" choice;
  - quick links to install/quick start/language reference/compatibility;
  - release/download link (`https://github.com/cadrian/macchiato/releases`);
  - license/development summary.
- Rewrite `Installation.md` as a shared hub with a two-row artifact table and
  links to each tool's detailed installation page.
- Rewrite `Usage.md` as a short disambiguation page pointing to
  `Macchiato-Usage` and `Macchiato-gui-Quick-Start`; do not leave stale CLI
  text there.
- Use standard Markdown links, not `[[wiki links]]`: prefer
  `[Title](Page-Name)` for GitHub wiki and static export compatibility. Avoid
  cross-page anchors unless `LinkResolver` support is added.
- Keep pages plain Markdown without OKF frontmatter. Avoid screenshots/images
  in the first pass; `DocExporter` does not copy wiki assets yet. If
  screenshots are wanted later, extend the exporter to copy assets and rewrite
  image paths as a separate change.

## Proposed page map

### Shared

| Page | Content |
|---|---|
| `Home.md` | Landing, two-tool choice, quick links, releases, license summary |
| `Installation.md` | Shared download/install hub for both tools |
| `Usage.md` | Disambiguation page for CLI vs GUI usage |
| `Development.md` | Repository layout, build/test/package pointers, contributing basics, links to knowledge/docs |
| `License.md` | GPLv3 and third-party font/JRE licensing summary |

### Macchiato (MIDI filter)

| Page | Content |
|---|---|
| `Macchiato-Installation.md` | Debian packages from GitHub Releases, Java 21 requirement, launcher, build from source, release artifacts |
| `Macchiato-Usage.md` | CLI synopsis, optional input/output, default output suffix, `--` program arguments, ruleset-only mode if verified, exit codes/errors/logging, invocation examples |
| `Macchiato-Tutorial.md` | Guided first ruleset: filters, `emit`, `next`, `BEGIN TRACK`, variables/arrays, humanization example, testing output |
| `Macchiato-Examples.md` | Catalog of shipped examples (`channel1`, `example01`-`03`, `rex-potam`, `humanization`) with purpose and GitHub links |
| `Macchiato-FAQ.md` | Common errors, parser/interpreter messages, MIDI naming, Java/package issues, argument/path gotchas |
| `Syntax.md` | Existing canonical language syntax reference; add links to tutorial/examples and fix verified snippet errors |
| `Semantics.md` | Existing canonical semantics reference; add onboarding links and verify event/field casing |
| `Design.md` | Existing formal grammar/technical design; link from developer/language reference context |

### Macchiato-gui (score editor)

| Page | Content |
|---|---|
| `Macchiato-gui-Overview.md` | What it is, NWC-compatible goal, supported formats, editor/print model, honest main limits |
| `Macchiato-gui-Installation.md` | Linux AppImage, Windows NSIS setup, source run (`./gui.sh`/Maven), Java 21, optional `python3-fonttools`/CUPS `lp`, Linux VirMIDI, config/cache/plugin locations, SmartScreen/FUSE notes |
| `Macchiato-gui-Quick-Start.md` | Create/open score, cursor and keyboard note entry, first save, play, print/PDF; orientation to tabs/toolbars/menus |
| `Macchiato-gui-Editing-Guide.md` | Cursor/navigation/selection, note/rest/chord entry, duration/dots/accidentals/noteheads/stems/grace, articulations/ties/slurs/beams/tuplets/hairpins, insert dialogs, bars/staves/lyrics, undo/redo, tabs/file history, page setup pointer |
| `Macchiato-gui-Notation-Reference.md` | Per-object user reference: clefs/keys/time signatures, bars/endings/multi-rests/boundaries, dynamics/tempo variances/text/hairpins/sustain/instrument changes/MPC/markers/flow, lyrics, visibility/colors |
| `Macchiato-gui-Keyboard-Shortcuts.md` | Audited actual keymap and mouse interactions grouped by task; explicit "not yet available" section for NWC shortcuts that do not work |
| `Macchiato-gui-Options.md` | Options dialog tabs and meaningful settings (Color, Editor, File, Folders, Import, Midi, Record), plus config/cache paths |
| `Macchiato-gui-Playback.md` | MIDI devices/ports and usage policy, play-from start points, countdown, notes-on-entry, dynamics/tempo/MPC automation, highlight; playback limitations |
| `Macchiato-gui-Printing-and-PDF.md` | Print Preview, Page Setup, margins/mirroring/page numbers/title page, scaling, system/page breaks and boundaries, direct printing (`lp`/fallback), vector PDF export, font cache/conversion, visible-staves printing |
| `Macchiato-gui-Scripting-Guide.md` | Using Lua object plugins and user tools, plugin folders/discovery, Manage Objects/User Tool dialogs, compatibility flag, sandbox/timeouts, unknown-field safety, NWC differences |
| `Macchiato-gui-Plugin-API.md` | User-facing plugin/user-tool API reference condensed from `nwc/scripting.md` (hooks, host packages, `nwcut`/`nwcFile`/`nwcStaff`/`nwcItem`, console protocol) |
| `Macchiato-gui-NWC-Compatibility.md` | Honest user-facing supported/partial/missing summary derived from verified gap analysis |
| `Macchiato-gui-Troubleshooting.md` | Installation/runtime failures, fonts/PDF cache, MIDI devices/VirMIDI, plugin discovery and disabled scripts, platform warnings, known limitations, where to report |

# Accuracy and editorial rules

- Verify every user-facing claim against source/tests, not against an
  aspirational knowledge note:
  - CLI synopsis/output/exit behavior: `Run.java` + Macchiato run fixtures.
  - GUI actions, shortcuts, dialogs, options: `ActionInitializer`,
    `CharacterShortcutDispatcher`, action classes, `OptionsDialog`,
    `ApplicationOptions`, and tests.
  - File formats/limits: `nwc/file-formats.md`, parser/controller tests, and
    `gap-analysis.md` (resolve contradictions).
  - Printing/PDF: `architecture/printing-and-page-layout.md` and
    `TestPdfExporter`/print tests.
  - Scripting: `nwc/scripting.md` and `script/` tests/fixtures.
  - Packaging/install: `rules/build-gotchas.md` and
    `packaging/windows/README.md`.
- Write task-first pages: what the user wants to do, exact steps, then
  reference tables. Keep internal class names, file paths, log references,
  and implementation history out of user-facing pages unless needed for
  developer docs.
- Use consistent names: **Macchiato** (MIDI filter/processor) and
  **Macchiato-gui** (score editor). Never call the GUI just "Macchiato".
- State current limits explicitly and link to the compatibility page rather
  than silently omitting them.
- Note the two repositories: wiki edits belong in `../macchiato.wiki/`; repo
  integration and exporter changes belong in `macchiato/`. Only the owner
  commits and pushes; the agent must never commit.

# Implementation phases

Each phase ends with verification and a suggested one-line commit message for
the owner. The agent must not commit; leave changes in the working tree and
report the suggested message.

## Phase 1: Wiki scaffold and navigation (wiki repo)

- Add `_Sidebar.md`.
- Rewrite `Home.md` as the two-tool landing page.
- Rewrite `Installation.md` as the shared download/install hub.
- Rewrite `Usage.md` as the CLI-vs-GUI disambiguation page.
- Add `Development.md` and `License.md`.
- Add link/path conventions and cross-links in `Syntax.md`;
  `Semantics.md`; `Design.md` without changing their canonical page names.
- Suggested commit message (owner commits, wiki repo):
  `Restructure wiki navigation and landing page`

## Phase 2: Macchiato MIDI filter user guide (wiki repo)

- Add `Macchiato-Installation.md`, `Macchiato-Usage.md`,
  `Macchiato-Tutorial.md`, `Macchiato-Examples.md`, `Macchiato-FAQ.md`.
- Audit `Run.java`, examples, tests, and the current DSL pages for accurate
  CLI examples and identifier casing; fix verified errors while preserving
  the canonical language reference.
- Link every page from `_Sidebar.md` and `Home.md`; check for broken links.
- Suggested commit message (owner commits, wiki repo):
  `Add Macchiato MIDI filter user guide`

## Phase 3: Macchiato-gui core user guide (wiki repo)

- Add `Macchiato-gui-Overview.md`, `Macchiato-gui-Installation.md`,
  `Macchiato-gui-Quick-Start.md`, `Macchiato-gui-Editing-Guide.md`,
  `Macchiato-gui-Notation-Reference.md`, `Macchiato-gui-Keyboard-Shortcuts.md`.
- Build the shortcut page from the actual action registry/character
  dispatcher/tests, not by copying the NWC shortcut reference.
- Audit supported/partial/missing claims against source and tests.
- Suggested commit message (owner commits, wiki repo):
  `Add Macchiato-gui core user guide`

## Phase 4: Macchiato-gui reference, scripting, and troubleshooting (wiki repo)

- Add `Macchiato-gui-Options.md`, `Macchiato-gui-Playback.md`,
  `Macchiato-gui-Printing-and-PDF.md`,
  `Macchiato-gui-Scripting-Guide.md`, `Macchiato-gui-Plugin-API.md`,
  `Macchiato-gui-NWC-Compatibility.md`,
  `Macchiato-gui-Troubleshooting.md`.
- Condense `nwc/scripting.md` and `gap-analysis.md` into user-facing
  guidance; keep volatile implementation details in the repo knowledge base.
- Suggested commit message (owner commits, wiki repo):
  `Complete Macchiato-gui user reference and troubleshooting`

## Phase 5: Exporter compatibility and repository links (main repo)

- `Macchiato-doc`: skip `_Sidebar.md`/`_Footer.md` when exporting/listing
  wiki pages; update the wiki root label to "Wiki — User guides and Macchiato
  DSL reference"; add/adjust exporter tests for wiki special files and links.
- Update `README.md` links/overview to point at the user guides, release
  downloads, and installation pages.
- Update Macchiato knowledge references that list wiki pages
  (`Macchiato/knowledge/_index.md`, `context/overview.md`,
  `architecture/language.md`, `reference/file-locations.md`, and
  `AGENTS.md`/working-agreement wording if the wiki scope changed) and
  `Macchiato-gui/knowledge/reference/file-locations.md`.
- Suggested commit message (owner commits, main repo):
  `Integrate restructured wiki with doc export and repository links`

## Phase 6: Final verification and handoff

- Run `bin/export_doc.sh` from the main repo and confirm:
  - `_Sidebar.md`/`_Footer.md` are not exported as user pages;
  - every wiki page appears in the generated listing/sidebar links;
  - all internal `.md`/page links resolve; no raw frontmatter or stale page
    links;
  - generated `docs/html/wiki/Home.html` presents the new two-tool landing.
- Run `./ci.sh` (or at least `Macchiato-doc` tests) if exporter code changed.
- Do a manual wiki preview/consistency pass on GitHub by the owner before
  pushing; check both private and public wiki remotes as appropriate.
- Suggested commit message (owner commits, wiki repo, only if fixes needed):
  `Fix wiki guide links and verification issues`

# Outcome (2027-01-01)

All six phases implemented:

- Wiki repo (`../macchiato.wiki/`): restructured around a two-tool `Home.md`
  landing page and `_Sidebar.md`; shared `Installation`, `Usage`, `Development`,
  `License` pages; Macchiato user guide pages (`Macchiato-Installation`,
  `Macchiato-Usage`, `Macchiato-Tutorial`, `Macchiato-Examples`,
  `Macchiato-FAQ`); Macchiato-gui guide pages (Overview, Installation, Quick
  Start, Editing Guide, Notation Reference, Keyboard Shortcuts, Options,
  Playback, Printing and PDF, Scripting Guide, Plugin API, NWC Compatibility,
  Troubleshooting); canonical `Syntax`/`Semantics`/`Design` page names
  preserved with verified snippet/casing and argument-order fixes.
- Main repo: `DocExporter` now skips `_Sidebar.md`/`_Footer.md`, maps nested
  `_index.md` files to directory `index.html`, and labels the wiki root as
  user guides plus DSL reference; `TestDocExporter` covers wiki export,
  special-file skipping, wiki/knowledge cross-links, and nested index paths.
  `README.md`, repository `AGENTS.md`, working agreements, and knowledge
  references point to the restructured sibling wiki.
- Verification: 26 wiki pages, all sidebar-linked; 204 Markdown links and
  1864 generated HTML internal links checked with no broken targets; static
  export hides `_Sidebar`/`_Footer` and includes all guide pages; full
  `./ci.sh` passes (4 Macchiato, 716 Macchiato-gui, 5 Macchiato-doc).
- Owner remaining action: preview/push the wiki repository to the private and
  public GitHub wiki remotes; no commits made by the agent.

Logs: `log/2027-01-01-wiki-restructure-phase-5-exporter-links.md`,
`log/2027-01-01-wiki-restructure-phase-6-verification.md`.

# Verification and acceptance

- `../macchiato.wiki/` has a clear landing page, sidebar navigation, and
  `Macchiato-*` / `Macchiato-gui-*` user guides covering installation,
  quick start, everyday editing/CLI tasks, reference, and limitations.
- Existing canonical pages `Syntax`, `Semantics`, and `Design` remain valid
  targets and are reachable from the sidebar and Home.
- Old `Installation` and `Usage` links land on useful hub pages instead of
  outdated content.
- No user-guide statement contradicts verified source behavior; known
  limitations are stated honestly.
- `bin/export_doc.sh` succeeds, static HTML contains the new wiki guide pages,
  and `_Sidebar.md`/`_Footer.md` do not pollute the generated page listing.
- Main-repo README and knowledge references point to the restructured wiki
  without stale page or path references.
- Owner commits the wiki repository and main repository separately; agent
  makes no commits.
- Working directory note: wiki edits happen in the sibling checkout
  `../macchiato.wiki/` (separate git repo), while exporter/repo changes happen
  in `./macchiato/`.
