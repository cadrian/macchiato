[![CI](https://github.com/cadrian/macchiato/actions/workflows/ci.yml/badge.svg)](https://github.com/cadrian/macchiato/actions/workflows/ci.yml)

**Macchiato is a MIDI file processor.**

It takes a MIDI file, transforms it using rules, and outputs another
MIDI file with the specified modifications.

This is useful to enhance a MIDI file, for instance produced by a
score writing tool (e.g. MuseScore), by adding some **humanization**
procedures and any other more-or-less fancy enhancements (to taste!)

It is used for instance by [Rex
Potam](https://www.rex-potam.fr/) for his songs and other
musical works.

The project also includes **Macchiato-gui**, a keyboard-centric desktop score
editor inspired by NoteWorthy Composer and compatible with `.nwctxt` import
and a native `.mgz` format.

## Documentation

The [project wiki](https://github.com/cadrian/macchiato/wiki) contains user
guides for both tools and the canonical Macchiato language reference:

- **Getting started**: [Installation](https://github.com/cadrian/macchiato/wiki/Installation),
  [Usage](https://github.com/cadrian/macchiato/wiki/Usage).
- **Macchiato MIDI filter**:
  [Installation](https://github.com/cadrian/macchiato/wiki/Macchiato-Installation),
  [Usage](https://github.com/cadrian/macchiato/wiki/Macchiato-Usage),
  [Tutorial](https://github.com/cadrian/macchiato/wiki/Macchiato-Tutorial),
  [Examples](https://github.com/cadrian/macchiato/wiki/Macchiato-Examples),
  [FAQ](https://github.com/cadrian/macchiato/wiki/Macchiato-FAQ).
- **Language reference**:
  [Syntax](https://github.com/cadrian/macchiato/wiki/Syntax),
  [Semantics](https://github.com/cadrian/macchiato/wiki/Semantics),
  [Design](https://github.com/cadrian/macchiato/wiki/Design).
- **Macchiato-gui score editor**:
  [Overview](https://github.com/cadrian/macchiato/wiki/Macchiato-gui-Overview),
  [Installation](https://github.com/cadrian/macchiato/wiki/Macchiato-gui-Installation),
  [Quick Start](https://github.com/cadrian/macchiato/wiki/Macchiato-gui-Quick-Start),
  [Editing Guide](https://github.com/cadrian/macchiato/wiki/Macchiato-gui-Editing-Guide),
  [Notation Reference](https://github.com/cadrian/macchiato/wiki/Macchiato-gui-Notation-Reference),
  [Keyboard Shortcuts](https://github.com/cadrian/macchiato/wiki/Macchiato-gui-Keyboard-Shortcuts),
  [Scripting Guide](https://github.com/cadrian/macchiato/wiki/Macchiato-gui-Scripting-Guide),
  [Troubleshooting](https://github.com/cadrian/macchiato/wiki/Macchiato-gui-Troubleshooting).

## Download

Prebuilt packages are published manually as
[GitHub Releases](https://github.com/cadrian/macchiato/releases):

- **Macchiato-gui**: Linux x86_64 AppImage and Windows x64 NSIS setup `.exe`.
- **Macchiato MIDI filter**: Debian packages (`macchiato` and
  `libmacchiato-java`).

See [Installation](https://github.com/cadrian/macchiato/wiki/Installation) for
package details and
[Macchiato-gui-Installation](https://github.com/cadrian/macchiato/wiki/Macchiato-gui-Installation)
or
[Macchiato-Installation](https://github.com/cadrian/macchiato/wiki/Macchiato-Installation)
for per-tool instructions. Release artifacts are built and published by the
manual-only `Release` GitHub Actions workflow (`workflow_dispatch` with a
version and `publish` flag); development tags do not publish releases.

## Packaging and development

See [Macchiato-gui packaging commands](Macchiato-gui/knowledge/rules/build-gotchas.md)
for AppImage, Windows installer, and Debian package build instructions, and
[Development](https://github.com/cadrian/macchiato/wiki/Development) for build
and test overview.
