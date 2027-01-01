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

For more details, please refer to the wiki.

## Download

Prebuilt packages are published manually as
[GitHub Releases](https://github.com/cadrian/macchiato/releases):

- **Macchiato-gui**: Linux x86_64 AppImage and Windows x64 NSIS setup `.exe`.
- **Macchiato MIDI filter**: Debian packages (`macchiato` and
  `libmacchiato-java`).

Release artifacts are manual-only via the `Release` GitHub Actions workflow
(`workflow_dispatch` with a version and `publish` flag); development tags do
not publish releases.

## Packaging

See [Macchiato-gui packaging commands](Macchiato-gui/knowledge/rules/build-gotchas.md)
for AppImage, Windows installer, and Debian package build instructions.
