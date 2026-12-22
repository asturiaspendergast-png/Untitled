# Source file 28: `scripts/bootstrap-gradle.ps1`

- **Project version:** 0.3.2-preview
- **Original relative path:** `scripts/bootstrap-gradle.ps1`
- **Source type:** `powershell`
- **Integrity note:** Code below is copied from the supplied v0.3.2-preview project archive without functional edits.

## Complete file contents

```powershell
# Script: bootstrap-gradle.ps1
# Intended location: android/scripts/bootstrap-gradle.ps1
# Downloads the pinned official Gradle distribution and verifies the independently published, source-pinned SHA-256.
$ErrorActionPreference = 'Stop'
$GradleVersion = '9.5.0'
$ExpectedSha256 = '553c78f50dafcd54d65b9a444649057857469edf836431389695608536d6b746'
$GradleUserHome = if ($env:GRADLE_USER_HOME) { $env:GRADLE_USER_HOME } else { Join-Path $HOME '.gradle' }
$Base = Join-Path $GradleUserHome 'qaz-distributions'
$Install = Join-Path $Base "gradle-$GradleVersion"
$Exe = Join-Path $Install 'bin\gradle.bat'
$Url = "https://services.gradle.org/distributions/gradle-$GradleVersion-bin.zip"

if (-not (Test-Path $Exe)) {
    New-Item -ItemType Directory -Force -Path $Base | Out-Null
    $Temp = Join-Path $Base ('.qaz-gradle-' + [guid]::NewGuid().ToString('N'))
    New-Item -ItemType Directory -Force -Path $Temp | Out-Null
    try {
        $Zip = Join-Path $Temp 'gradle.zip'
        Invoke-WebRequest -Uri $Url -OutFile $Zip
        if ($ExpectedSha256 -notmatch '^[A-Fa-f0-9]{64}$') { throw 'Pinned Gradle checksum is malformed.' }
        $Actual = (Get-FileHash -Algorithm SHA256 -Path $Zip).Hash
        if ($Actual -ne $ExpectedSha256.ToUpperInvariant()) { throw 'Pinned Gradle distribution SHA-256 verification failed.' }
        Expand-Archive -Path $Zip -DestinationPath $Temp -Force
        $Extracted = Join-Path $Temp "gradle-$GradleVersion"
        if (-not (Test-Path (Join-Path $Extracted 'bin\gradle.bat'))) { throw 'Gradle executable missing from distribution.' }
        if (Test-Path $Install) { Remove-Item -Recurse -Force $Install }
        Move-Item -Path $Extracted -Destination $Install
    }
    finally {
        if (Test-Path $Temp) { Remove-Item -Recurse -Force $Temp }
    }
}
& $Exe -p (Split-Path -Parent $PSScriptRoot) @args
exit $LASTEXITCODE
# End of script — complete and functional as a pinned-checksum Gradle bootstrap launcher.
```

---

**End of source file.** Preserve the original path when restoring this file into the Android project.
