; This file is part of Macchiato.
;
; Macchiato is free software: you can redistribute it and/or modify
; it under the terms of the GNU General Public License as published by
; the Free Software Foundation, version 3 of the License.
;
; Macchiato is distributed in the hope that it will be useful,
; but WITHOUT ANY WARRANTY; without even the implied warranty of
; MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
; GNU General Public License for more details.
;
; You should have received a copy of the GNU General Public License
; along with Macchiato.  If not, see <http://www.gnu.org/licenses/>.

!ifndef VERSION
  !define VERSION "0.0.0"
!endif
!ifndef STAGE_LIB
  !error "STAGE_LIB must be defined"
!endif
!ifndef JRE_DIR
  !error "JRE_DIR must be defined"
!endif
!ifndef ICON_FILE
  !error "ICON_FILE must be defined"
!endif
!ifndef COPYING_FILE
  !error "COPYING_FILE must be defined"
!endif
!ifndef OUT_FILE
  !error "OUT_FILE must be defined"
!endif

!define APP_NAME "Macchiato"
!define APP_EXE "javaw.exe"
!define MAIN_CLASS "net.cadrian.macchiatogui.MacchiatoGui"
!define JVM_OPTIONS "-Dawt.useSystemAAFontSettings=on -Dsun.java2d.opengl=false -Dsun.java2d.d3d=false -Dsun.java2d.noddraw=true -Dsun.java2d.pmoffscreen=false"

Name "${APP_NAME} ${VERSION}"
Caption "${APP_NAME} ${VERSION}"
BrandingText "${APP_NAME}"
OutFile "${OUT_FILE}"
InstallDir "$PROGRAMFILES64\${APP_NAME}"
InstallDirRegKey HKLM "Software\${APP_NAME}" "InstallDir"
RequestExecutionLevel admin
ShowInstDetails show
ShowUninstDetails show
Icon "${ICON_FILE}"

Page directory
Page instfiles
UninstPage uninstConfirm
UninstPage instfiles

Section "Install"
  SetShellVarContext all
  SetRegView 64

  SetOutPath "$INSTDIR"
  File "/oname=macchiato.ico" "${ICON_FILE}"
  File "/oname=COPYING.txt" "${COPYING_FILE}"

  SetOutPath "$INSTDIR\lib"
  File /r "${STAGE_LIB}/*"

  SetOutPath "$INSTDIR\runtime"
  File /r "${JRE_DIR}/*"

  SetOutPath "$INSTDIR"
  WriteUninstaller "$INSTDIR\uninstall.exe"

  CreateShortCut "$SMPROGRAMS\${APP_NAME}.lnk" "$INSTDIR\runtime\bin\${APP_EXE}" '-cp "$INSTDIR\lib\*" ${JVM_OPTIONS} ${MAIN_CLASS}' "$INSTDIR\macchiato.ico" 0 SW_SHOWNORMAL "" "Music score editor"
  CreateShortCut "$DESKTOP\${APP_NAME}.lnk" "$INSTDIR\runtime\bin\${APP_EXE}" '-cp "$INSTDIR\lib\*" ${JVM_OPTIONS} ${MAIN_CLASS}' "$INSTDIR\macchiato.ico" 0 SW_SHOWNORMAL "" "Music score editor"

  WriteRegStr HKLM "Software\${APP_NAME}" "InstallDir" "$INSTDIR"
  WriteRegStr HKLM "Software\Microsoft\Windows\CurrentVersion\Uninstall\${APP_NAME}" "DisplayName" "${APP_NAME}"
  WriteRegStr HKLM "Software\Microsoft\Windows\CurrentVersion\Uninstall\${APP_NAME}" "DisplayVersion" "${VERSION}"
  WriteRegStr HKLM "Software\Microsoft\Windows\CurrentVersion\Uninstall\${APP_NAME}" "Publisher" "Cadrian"
  WriteRegStr HKLM "Software\Microsoft\Windows\CurrentVersion\Uninstall\${APP_NAME}" "InstallLocation" "$INSTDIR"
  WriteRegStr HKLM "Software\Microsoft\Windows\CurrentVersion\Uninstall\${APP_NAME}" "UninstallString" '"$INSTDIR\uninstall.exe"'
  WriteRegDWORD HKLM "Software\Microsoft\Windows\CurrentVersion\Uninstall\${APP_NAME}" "NoModify" 1
  WriteRegDWORD HKLM "Software\Microsoft\Windows\CurrentVersion\Uninstall\${APP_NAME}" "NoRepair" 1
SectionEnd

Section "Uninstall"
  SetShellVarContext all
  SetRegView 64

  Delete "$SMPROGRAMS\${APP_NAME}.lnk"
  Delete "$DESKTOP\${APP_NAME}.lnk"
  RMDir /r "$INSTDIR\lib"
  RMDir /r "$INSTDIR\runtime"
  Delete "$INSTDIR\macchiato.ico"
  Delete "$INSTDIR\COPYING.txt"
  Delete "$INSTDIR\uninstall.exe"
  RMDir "$INSTDIR"

  DeleteRegKey HKLM "Software\Microsoft\Windows\CurrentVersion\Uninstall\${APP_NAME}"
  DeleteRegKey HKLM "Software\${APP_NAME}"
SectionEnd
