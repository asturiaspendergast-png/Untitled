# Source file 27: `gradlew.bat`

- **Project version:** 0.3.2-preview
- **Original relative path:** `gradlew.bat`
- **Source type:** `batch`
- **Integrity note:** Code below is copied from the supplied v0.3.2-preview project archive without functional edits.

## Complete file contents

```batch
@echo off
REM QAZ Gradle bootstrap launcher for Windows PowerShell.
set "SCRIPT_DIR=%~dp0"
powershell -NoLogo -NoProfile -ExecutionPolicy Bypass -File "%SCRIPT_DIR%scripts\bootstrap-gradle.ps1" %*
exit /b %ERRORLEVEL%
```

---

**End of source file.** Preserve the original path when restoring this file into the Android project.
