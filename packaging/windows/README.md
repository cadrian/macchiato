# Windows installer (cross-built on Linux)

Build with:

```bash
./packaging/windows/build-installer.sh [version]
```

Requirements on the Linux build host:

- `nsis` (`makensis`), `unzip`, `curl`, `sha256sum`
- JDK 21 + Maven for staging the application jars

The script stages `Macchiato` and `Macchiato-gui`, downloads the pinned Temurin
21 Windows x64 JRE with SHA-256 verification, and compiles
`macchiato.nsi` with `makensis`. It does not require Wine, WiX, a Windows JDK,
or any Windows-native build tool.

Output:

`Macchiato-gui/target/package/windows/Macchiato-<version>-windows-x64-setup.exe`

The installer installs a per-machine copy under `Program Files\Macchiato`,
including the application jars, bundled JRE, icon, license, Start Menu shortcut,
Desktop shortcut, and uninstaller.

## Manual Windows acceptance checklist

The installer is built and statically inspected on Linux, but installation and
runtime behavior must be checked on Windows before publishing:

1. Run the setup `.exe` and accept the UAC prompt.
2. Confirm files exist under `Program Files\Macchiato` with `lib\`,
   `runtime\`, `macchiato.ico`, `COPYING.txt`, and `uninstall.exe`.
3. Confirm Start Menu and Desktop shortcuts exist and launch the app via
   `javaw.exe` without a console window.
4. In the app: fonts render, an `.nwctxt` or `.mgz` score opens, saving works,
   and PDF export produces a PDF.
5. Optional MIDI playback works with the test MIDI device.
6. Uninstall from Windows "Installed apps" / Control Panel. Confirm files,
   shortcuts, `Software\Macchiato`, and the Uninstall registry key are removed.

The installer is currently unsigned, so Windows SmartScreen may warn during
download/install. NSIS produces a setup `.exe`, not an MSI.
