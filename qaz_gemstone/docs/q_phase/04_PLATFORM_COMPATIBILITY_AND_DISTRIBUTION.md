# QAZ GEMSTONE — Platform Compatibility & Distribution Research

**Research snapshot:** 7 December 2026. Re-check official documentation before each release; OS and framework support changes.

## 1. Current-state finding from the supplied source

The latest source archive is Android-first and uses a single Gradle project module (`:app`) with the Android application plugin. Its `QazMultiPlatformSupportEngine` and `QazMultiPlatformSupportPanel` enumerate Android, ChromeOS/DeX, Windows 11, Linux, macOS and Web/PWA, but the implementation currently detects Android/ChromeOS-like context, maps/display paths and generates bridge scripts. A selector or generated path does not create a native binary for that target.

The archive declares Android `minSdk = 26`. README/canonical `config/qaz-version.properties` say Beta_Version 1.0 / versionCode 21 while `app/build.gradle.kts` hardcodes versionCode 24 and versionName 24.0. Q0 must resolve that contradiction using installed/distributed-package evidence before further releases.

Native code currently has Android CMake/PTY and optional llama.cpp integration. The CMake file has host tests and Android native targets, but llama JNI is not available for every ABI listed in Gradle. Per-ABI inspection is mandatory.

## 2. Product target matrix

| Target | Correct product form | Initial capability goal | Not equivalent to |
|---|---|---|---|
| Android phones/tablets | APK/AAB | Mobile Mode, terminal, files, local tools, AI where ABI/device supports | Universal support on every Android device |
| Samsung DeX | Same Android app, desktop-adaptive UI | Keyboard/mouse/window/resizing and workspace bar | Native Windows desktop |
| ChromeOS | Android app only on eligible devices, or separate web/Linux app | Validate device allowlist and input/storage behavior | All Chromebook support |
| Windows 11 | Native JVM/Compose Desktop installer | Desktop shell, files, ConPTY terminal, local AI if native target works | Android APK opened in Chrome |
| Linux | Native JVM/Compose Desktop package | Desktop shell, XDG paths, POSIX PTY, local AI | Android Linux terminal screen |
| Browser | Separate web/PWA companion | Project view, settings, selected web-safe tasks | Native PTY/JNI or unrestricted local filesystem |
| macOS | Later native desktop target | Only after Windows/Linux desktop architecture is stable | Immediate support merely because KMP may support it |

## 3. Why the current install attempts fail

An Android APK is a package for Android's application runtime. Chrome on Windows/Linux is not an Android package installer or Android runtime. The Windows Subsystem for Android / Amazon Appstore route ceased being available through Microsoft Store on 5 March 2025; do not use it as the deployment foundation. Use a native Windows build or a supported Android emulator/physical device.

Linux needs a native desktop build and installer. Wine is not the QAZ target architecture. Chrome browser needs a web build; a PWA cannot directly run arbitrary host shell commands or load Android JNI libraries.

ChromeOS can run Android apps only on eligible Chromebook models that support the Android runtime/Google Play; verify the exact device. Samsung DeX remains the Android application in a desktop-style environment and should get a dedicated responsive acceptance suite.

## 4. Recommended platform architecture

- Keep `:app` as the Android application module initially; preserve applicationId, namespace, signing and Room database.
- Extract pure Kotlin domain contracts into a separate multiplatform library gradually.
- Create a separate desktop app module for Windows/Linux. Do not apply a desktop runtime assumption to the Android application module.
- Use platform adapters for filesystem, terminal, process lifecycle, clipboard, notifications, secure storage, audio, haptics and telemetry.
- Create a separate web companion with narrower capability contracts and explicit browser sandbox boundaries.
- Build native installers on the target OS where package tooling requires it. Compose Desktop packaging commonly uses `.msi`/`.exe` on Windows and `.deb`/`.rpm` on Linux; test on each target host.

## 5. Platform-specific implementation notes

### Android
- Current source minimum is API 26; validate it before changing.
- Check every declared ABI against packaged native libraries. The presence of an ABI filter does not guarantee every optional feature is compiled for that ABI.
- Test min API, current target API, storage/SAF revocation, notifications, background limits, OEM battery policies, rotation, tablet, foldable and DeX.
- Build APK/AAB and verify signatures, package manifest, native libraries and update behavior.

### Windows 11
- Use a separate Compose Multiplatform/JVM app target and installer.
- Terminal backend: ConPTY; shell choices such as PowerShell and cmd are separate capabilities.
- File adapter must handle drive roots, UNC paths, reserved names, junctions and Windows ACL behavior.
- Package as MSI/EXE; sign production installers. Build and test on Windows.

### Linux
- Use a separate Compose Multiplatform/JVM app target.
- Terminal backend: POSIX PTY; document shell availability and signal/process handling.
- Follow XDG config/data/cache paths and Unix file mode/symlink semantics.
- Start with one distribution/architecture (for example Ubuntu LTS x86_64); add `.deb`, then `.rpm` only after testing. Evaluate Flatpak/AppImage separately.
- Test Wayland and X11 separately where relevant.

### Browser
- Separate PWA/web target. Browser sandboxes do not expose arbitrary system shell, unrestricted host filesystem, native JNI or app-private Android data.
- Do not silently add a local daemon. Any native connector must be opt-in, authenticated, narrowly scoped, origin-checked and audited.
- Use web-safe project browsing/settings first; do not promise full terminal parity.

### ChromeOS and DeX
- Chromebook Android compatibility is device-specific; verify each model and Play/ARC support.
- DeX is Android with desktop windowing, keyboard and pointer behavior; test those inputs without claiming a Windows/Linux port.

## 6. Google AI Studio and Gemini workflow

- AI Studio Build Mode provides separate workflows for web projects and native Android apps using Kotlin/Jetpack Compose; it can import a repository from GitHub. It is not a native Windows/Linux packaging tool.
- Use AI Studio for Kotlin/Compose Android development and web companion experiments. Use an NDK-capable Android Studio/Gradle toolchain for C++/JNI builds; use a desktop-capable Gradle/JDK workflow on Windows/Linux for native distributions.
- For regular Gemini Apps, Google's documented upload rules include up to 10 attached files per prompt; ZIP uploads are limited to 10 files and 100 MB; code-folder/GitHub import is documented up to 5,000 files and 100 MB. These are Gemini Apps upload limits, not necessarily AI Studio Build Mode limits.
- Google's general documentation does not establish a universal 100-page PDF ceiling for all Gemini products. We deliberately keep each reference PDF below 100 pages for manageable context chunks; page/size limits depend on the product and workflow.

## 7. Compatibility release gates

A target may be marked `SUPPORTED` only when it has:
1. A real target build and installer.
2. A clean install on a named OS/device/architecture.
3. Startup and core workflow tests.
4. Filesystem and permission tests.
5. Terminal test where terminal is advertised.
6. Offline test for offline features.
7. Update/rollback test.
8. Signed/hashed release artifact and documentation.

Otherwise use `EXPERIMENTAL`, `NOT BUILT`, `BLOCKED` or `NOT TESTED`.

## 8. Research references

See `08_BIBLIOGRAPHY_AND_SOURCE_REGISTER.md` for exact official sources and checked dates.
