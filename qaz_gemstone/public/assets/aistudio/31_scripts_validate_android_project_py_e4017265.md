# Source file 31: `scripts/validate_android_project.py`

- **Project version:** 0.3.2-preview
- **Original relative path:** `scripts/validate_android_project.py`
- **Source type:** `python`
- **Integrity note:** Code below is copied from the supplied v0.3.2-preview project archive without functional edits.

## Complete file contents

```python
#!/usr/bin/env python3
# Script: validate_android_project.py
# Intended location: android/scripts/validate_android_project.py
# Validates Android project structure, app permissions, and independent QAZ PTY integration.
from __future__ import annotations

import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
APP = ROOT / "app"
MANIFEST = APP / "src/main/AndroidManifest.xml"
JAVA = APP / "src/main/java/org/qaz/gemstone"
CPP = APP / "src/main/cpp"
REQUIRED = [
    ROOT / "settings.gradle.kts",
    ROOT / "build.gradle.kts",
    ROOT / "gradle.properties",
    ROOT / "gradle/wrapper/gradle-wrapper.properties",
    ROOT / "gradlew",
    ROOT / "gradlew.bat",
    APP / "build.gradle.kts",
    MANIFEST,
    JAVA / "app/MainActivity.kt",
    JAVA / "backend/LinuxGuestBackend.kt",
    JAVA / "data/WorkspaceStore.kt",
    JAVA / "terminal/NativePty.kt",
    JAVA / "terminal/QazPtySession.kt",
    JAVA / "terminal/QazTerminalHome.kt",
    JAVA / "terminal/AnsiStreamFilter.kt",
    JAVA / "terminal/Utf8StreamDecoder.kt",
    APP / "src/test/java/org/qaz/gemstone/terminal/Utf8StreamDecoderTest.kt",
    CPP / "CMakeLists.txt",
    CPP / "qaz_pty_core.h",
    CPP / "qaz_pty_core.cpp",
    CPP / "qaz_pty_jni.cpp",
    CPP / "tests/pty_host_smoke.cpp",
]


def check(condition: bool, message: str) -> None:
    if not condition:
        raise AssertionError(message)
    print(f"[PASS] {message}")


def main() -> int:
    for path in REQUIRED:
        check(path.is_file(), f"required Android project file exists: {path.relative_to(ROOT)}")

    tree = ET.parse(MANIFEST)
    manifest = tree.getroot()
    android_ns = "{http://schemas.android.com/apk/res/android}"
    app = manifest.find("application")
    check(app is not None, "manifest contains application")
    activity = app.find("activity") if app is not None else None
    check(activity is not None, "manifest contains launcher activity")
    check(activity.get(android_ns + "exported") == "true", "launcher activity explicitly sets exported")
    check(activity.get(android_ns + "windowSoftInputMode") == "adjustResize", "terminal keyboard resizes the workspace")
    check(not any(node.tag.endswith("uses-permission") for node in manifest), "no broad or unnecessary Android permissions are declared")

    gradle = (APP / "build.gradle.kts").read_text(encoding="utf-8")
    check('namespace = "org.qaz.gemstone"' in gradle, "Android namespace is stable")
    check("compileSdk = 37" in gradle and "minSdk = 26" in gradle, "SDK configuration is explicit")
    check("targetSdk = 36" in gradle, "target SDK is explicitly pinned")
    check('versionName = "0.3.2-preview"' in gradle and "versionCode = 4" in gradle, "APK version is 0.3.2-preview / versionCode 4")
    check('ndkVersion = "30.0.16248370"' in gradle, "Android NDK LTS revision is pinned")
    check('buildToolsVersion = "36.0.0"' in gradle, "Android Build Tools 36.0.0 matches AGP 9.3 default")
    check('version = "3.31.6"' in gradle and 'path = file("src/main/cpp/CMakeLists.txt")' in gradle, "CMake native build integration is configured")
    check(all(abi in gradle for abi in ("arm64-v8a", "armeabi-v7a", "x86_64")), "ARM64, ARM32 and x86_64 native ABIs are packaged")

    root_gradle = (ROOT / "build.gradle.kts").read_text(encoding="utf-8")
    properties = (ROOT / "gradle.properties").read_text(encoding="utf-8")
    check('id("org.jetbrains.kotlin.android")' in root_gradle and 'id("org.jetbrains.kotlin.android")' in gradle, "externally pinned Kotlin Android plugin is declared and applied")
    check('id("com.android.application") version "9.3.1"' in root_gradle, "AGP 9.3.1 is pinned for API 37 support")
    check('id("org.jetbrains.kotlin.android") version "2.4.21"' in root_gradle and 'id("org.jetbrains.kotlin.plugin.compose") version "2.4.21"' in root_gradle, "Kotlin and Compose compiler plugins share pinned version 2.4.21")
    check('id("org.jetbrains.kotlin.plugin.compose")' in root_gradle + gradle, "Compose compiler plugin is applied and version-aligned")
    check("android.builtInKotlin=false" in properties, "AGP built-in Kotlin is opted out to use the matching external KGP")
    check("kotlinOptions" not in gradle, "legacy android.kotlinOptions DSL is absent")
    check('platform("androidx.compose:compose-bom:2026.09.00")' in gradle, "Compose BOM 2026.09.00 aligns Compose artifacts")
    wrapper_properties = (ROOT / "gradle/wrapper/gradle-wrapper.properties").read_text(encoding="utf-8")
    gradle_sha = "553c78f50dafcd54d65b9a444649057857469edf836431389695608536d6b746"
    shell_bootstrap = (ROOT / "gradlew").read_text(encoding="utf-8")
    powershell_bootstrap = (ROOT / "scripts/bootstrap-gradle.ps1").read_text(encoding="utf-8")
    check(
        "gradle-9.5.0-bin.zip" in wrapper_properties
        and f"distributionSha256Sum={gradle_sha}" in wrapper_properties
        and f'EXPECTED_SHA256="{gradle_sha}"' in shell_bootstrap
        and f"$ExpectedSha256 = '{gradle_sha}'" in powershell_bootstrap,
        "Gradle 9.5.0 distribution is pinned to the independently published SHA-256 in Linux, Windows and wrapper metadata",
    )

    main_source = (JAVA / "app/MainActivity.kt").read_text(encoding="utf-8")
    backend_source = (JAVA / "backend/LinuxGuestBackend.kt").read_text(encoding="utf-8")
    pty_source = (JAVA / "terminal/QazPtySession.kt").read_text(encoding="utf-8")
    native_api = (JAVA / "terminal/NativePty.kt").read_text(encoding="utf-8")
    native_core = (CPP / "qaz_pty_core.cpp").read_text(encoding="utf-8")
    native_jni = (CPP / "qaz_pty_jni.cpp").read_text(encoding="utf-8")
    workspace_source = (JAVA / "data/WorkspaceStore.kt").read_text(encoding="utf-8")
    home_source = (JAVA / "terminal/QazTerminalHome.kt").read_text(encoding="utf-8")

    check("QazPtySession" in main_source and "NativePty" in native_api, "Compose terminal is wired to QAZ's native PTY session API")
    check("forkpty" in native_core and "TIOCSWINSZ" in native_core, "native engine creates a PTY and supports terminal resize")
    check('"/system/bin/sh"' in pty_source and "execve" in native_core, "PTY launches Android's platform shell directly")
    check('"PATH=/system/bin"' in native_core and 'std::string("dumb")' in native_core and "QAZ_PLATFORM=android" in native_core, "shell environment is app-owned, limits Android commands, and accurately advertises line-terminal capabilities")
    check('export TERM="dumb"' in home_source and 'term = "dumb"' in pty_source, "line-oriented renderer advertises TERM=dumb instead of claiming xterm capability")
    check("nativeStop" in pty_source and "nativeFinish" in pty_source and "shutdown" in pty_source, "PTY session lifecycle includes stop, reap and executor shutdown")
    check("qaz-help" in home_source and "qaz-projects" in home_source and "QAZ_HOME" in home_source, "QAZ app-private startup commands and home directory are provisioned")
    check("Termux" in home_source and "does not use Termux" in home_source, "startup clearly identifies its non-Termux implementation")
    check("UnconfiguredLinuxGuestBackend" in backend_source and "Guest start is unavailable" in backend_source, "optional Linux guest backend still fails closed")
    check("forkpty" not in native_api and "com.termux" not in "\n".join(p.read_text(encoding="utf-8") for p in (APP / "src/main").rglob("*.kt")), "Android module contains no Termux libraries or package references")
    check("OpenDocumentTree" in main_source and "takePersistableUriPermission" in main_source, "shared folders use user-granted Storage Access Framework permissions")
    check("DocumentFile.fromTreeUri" in workspace_source, "workspace browsing is scoped to the selected folder URI")
    check("NewByteArray" in native_jni and "nativeResize" in native_api, "JNI bridge exposes byte I/O and resize operations")
    utf8_source = (JAVA / "terminal/Utf8StreamDecoder.kt").read_text(encoding="utf-8")
    pty_source = (JAVA / "terminal/QazPtySession.kt").read_text(encoding="utf-8")
    utf8_tests = (APP / "src/test/java/org/qaz/gemstone/terminal/Utf8StreamDecoderTest.kt").read_text(encoding="utf-8")
    check("Utf8StreamDecoder" in pty_source and "utf8Decoder.append(chunk)" in pty_source, "PTY output uses a persistent UTF-8 stream decoder")
    check("completePrefixLength" in utf8_source and "pending" in utf8_source, "UTF-8 decoder preserves incomplete multibyte sequences across reads")
    check("preservesMultibyteCodePointSplitAcrossReads" in utf8_tests and "flushesAnIncompleteTrailingSequenceAsReplacement" in utf8_tests, "UTF-8 decoder edge cases have JVM unit tests")

    icon_files = list((APP / "src/main/res/drawable-nodpi").glob("qaz_icon_*.png"))
    check(len(icon_files) == 20, f"all 20 app bubble icon rasters are packaged (found {len(icon_files)})")
    for resource in ["qaz_wallpaper_midnight.webp", "qaz_wallpaper_classic.webp", "qaz_launcher_foreground.png"]:
        check((APP / "src/main/res/drawable-nodpi" / resource).is_file(), f"resource present: {resource}")

    workflow_candidates = [
        ROOT.parent / ".github/workflows/qaz-android-apk-build.yml",
        ROOT / ".github/workflows/qaz-android-apk-build.yml",
    ]
    check((ROOT / "scripts/check_android_toolchain.sh").is_file(), "Android SDK/NDK/CMake preflight script is present")
    check(any(path.is_file() for path in workflow_candidates), "manual Android APK workflow is present (full QAZ root or standalone project)")
    for path in workflow_candidates:
        if path.is_file():
            workflow = path.read_text(encoding="utf-8")
            check('"platforms;android-37"' in workflow and '"build-tools;36.0.0"' in workflow and '"ndk;30.0.16248370"' in workflow and '"cmake;3.31.6"' in workflow, f"workflow installs pinned NDK and CMake: {path.relative_to(ROOT.parent)}")
    print("Android source validation completed. Android NDK build and physical-device acceptance remain separate gates.")
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except Exception as exc:
        print(f"ANDROID PROJECT VALIDATION FAILED: {exc}", file=sys.stderr)
        raise
```

---

**End of source file.** Preserve the original path when restoring this file into the Android project.
