# QAZ GEMSTONE — Q5 to Q8 Platform Foundations, Desktop Contracts & Parity Ledger

**Document ID:** `Q5_Q8_PLATFORM_FOUNDATIONS_LEDGER`  
**Canonical Release Identity:** `Beta_Version 1.0` (`beta.releaseOrdinal = 100`)  
**Android Package Identity:** `com.aistudio.qazgemstone.kxmpzq` (`namespace = "com.example"`, `versionCode = 24`, `versionName = "24.0"`)  
**Scope:** Auditable evidence for **Q5 (`Q5.001`–`Q5.015`)**, **Q6 (`Q6.001`–`Q6.015`)**, **Q7 (`Q7.001`–`Q7.015`)**, and **Q8 (`Q8.001`–`Q8.015`)** within the Android production workspace.

---

## 1. Q5 — Android Foundation & Multi-Device Compatibility (`Q5.001`–`Q5.015`)

Implemented in `app/src/main/java/com/example/qaz/platform/android/QazQ5AndroidFoundationCoordinator.kt`:

| Checklist ID | Requirement | Implementation & Verification Evidence |
| :--- | :--- | :--- |
| **Q5.001** | Galaxy A53 5G as reference test device, not the only supported device | `regressionDeviceMatrix()` records `SM-A536U / SM-A536B` (Android 14/15, API 34, 6144 MB RAM, Exynos 1280 `arm64-v8a`, 411x914 dp) alongside 6 additional reference profiles. |
| **Q5.002** | Test declared `minSdk = 26` boundary | `minsdk_api26_boundary` profile + `DECLARED_MIN_SDK = 26` verified in `Phase11QPhase5To8PlatformFoundationsTest`. |
| **Q5.003** | Pixel/AOSP and non-Samsung OEM profiles | `pixel_aosp_reference` (Pixel 7a AOSP API 35) and `non_samsung_oem_reference` (OnePlus/Motorola) document manufacturer-specific behavior and zero dependency on Samsung proprietary SDKs. |
| **Q5.004** | Phone portrait/landscape, tablet, foldable posture, and multi-window | `evaluatePostureAndDeXCapabilities()` validates compact (`<600dp`), medium/foldable (`600-839dp`), and expanded (`>=840dp`) layouts with multi-window resize support. |
| **Q5.005** | Samsung DeX desktop windowing behavior | DeX is classified as the Android APK running in resizable freeform desktop windowing mode (`EXPERIMENTAL`), never as a separate OS port. |
| **Q5.006** | Supported Chromebook with Google Play (ARCVM) | `chromeos_play_arc_eligible` explicitly scopes ChromeOS Android support to eligible Play/ARCVM Chromebook models only. |
| **Q5.007** | Audit ABIs against native libraries & 32-bit ARM gate | `evaluateDeviceLocalAiCapability()` detects 32-bit ARM (`armeabi-v7a`) and returns `DISABLED_32BIT_ABI` with safe fallback (`canLoadEmbeddedGguf = false`), preventing any load-time `UnsatisfiedLinkError`. |
| **Q5.008** | APK/AAB ABI variants & packaging | `:app` packages `arm64-v8a`, `armeabi-v7a`, and `x86_64` with explicit runtime feature gating per ABI. |
| **Q5.009** | Permission denial/revocation resilience | Least-privilege manifest (`INTERNET`, `ACCESS_NETWORK_STATE`) verified; optional Ocarina breath control operates in RAM without crashing on denial. |
| **Q5.010** | SAF grant revocation & provider removal recovery | `evaluateSafGrantHealth()` and `inspectPersistedSafGrant()` detect `STALE_OR_REVOKED_GRANT` and `PROVIDER_UNREACHABLE`, returning a user reauthorization prompt while preserving L1–L4 data. |
| **Q5.011–Q5.013** | Monotonic upgrade & Android 14/15/16 compliance | `verifyUpgradeAndTargetSdkCompliance()` confirms monotonic upgrade (`vc=24 > vc=23`) and zero prohibited foreground services or background polling. |
| **Q5.014** | Device-specific local AI capability detection | Combines 64-bit ABI check, free RAM (`availMem`), free storage (`StatFs >= 600 MB`), `PowerManager` thermal status, and JNI load status rather than nominal RAM alone. |
| **Q5.015** | Regression device matrix updated per release | `regressionDeviceMatrix()` tags every profile NOT executed on physical hardware in the cloud container as `NOT_TESTED_ON_PHYSICAL_HARDWARE`. |

---

## 2. Q6 — Windows 11 Native Desktop Contracts (`Q6.001`–`Q6.015`)

Implemented in `app/src/main/java/com/example/qaz/contracts/QazQ6ToQ8CrossPlatformSurfaceContracts.kt` (`QazWindows11DesktopContracts`):

- **Truthful Build Boundary (`Q6.001`, `Q6.002`, `Q6.007`, `Q6.008`, `Q6.014`)**:
  - Windows 11 native desktop packaging (`.msi`/`.exe`, x64 primary target, ARM64 separate evaluation target) requires a Windows build host and is marked `NOT BUILT IN ANDROID REPO · CONTRACT UNIT TESTED`.
  - Microsoft Store WSA retirement (March 5, 2025) is documented; the Android `.apk` is never presented as a Windows installer.
- **No Leaked Android Paths (`Q6.003`) & Windows Path Containment (`Q6.006`)**:
  - `validateAndNormalizeWindowsPath()` rejects `/data/data` and `/data/user/0` paths, blocks default UNC network shares (`\\server\share`), blocks `..` traversal, blocks NTFS reparse/junction escapes, and blocks all Windows reserved device names (`CON`, `PRN`, `AUX`, `NUL`, `COM1`–`COM9`, `LPT1`–`LPT9`) even with file extensions.
- **ConPTY & Shell Separation (`Q6.004`, `Q6.005`)**:
  - `classifyCommandForWindowsShell()` distinguishes `pwsh.exe`, `powershell.exe`, and `cmd.exe` from Linux POSIX shell commands (`apt`, `systemctl`, `chmod`, etc.).

---

## 3. Q7 — Linux Native Desktop Contracts (`Q7.001`–`Q7.015`)

Implemented in `app/src/main/java/com/example/qaz/contracts/QazQ6ToQ8CrossPlatformSurfaceContracts.kt` (`QazLinuxDesktopContracts`):

- **XDG Base Directory Compliance (`Q7.003`)**:
  - `resolveXdgDirectories()` resolves `XDG_CONFIG_HOME`, `XDG_DATA_HOME`, `XDG_CACHE_HOME`, and `XDG_STATE_HOME` under `/home/<user>` with zero Android `/data/user/0` path assumptions.
- **POSIX Shell Discovery Without Assuming Bash (`Q7.005`)**:
  - `discoverPosixShell()` probes `preferredShellEnv`, `/bin/bash`, `/bin/zsh`, `/bin/sh`, and `/bin/dash`, falling back gracefully when `bash` is absent.
- **Canonical Path & Symlink Containment (`Q7.006`)**:
  - `validateLinuxWorkspacePath()` rejects `..` traversal, NUL bytes, absolute path overrides, and symlinks/mounts escaping the XDG data root.
- **Distribution Baseline & Packaging Matrix (`Q7.002`, `Q7.008`–`Q7.015`)**:
  - `linuxDistributionSupportMatrix()` establishes **Ubuntu 22.04/24.04 LTS x86_64 (`.deb`)** as the initial desktop baseline and marks `.rpm`, `AppImage`, and `Flatpak` as `EXPERIMENTAL / NOT TESTED` until distribution-specific acceptance passes on a Linux host.

---

## 4. Q8 — Browser Companion, ChromeOS & Samsung DeX (`Q8.001`–`Q8.015`)

Implemented in `app/src/main/java/com/example/qaz/contracts/QazQ6ToQ8CrossPlatformSurfaceContracts.kt` (`QazBrowserCompanionContracts`):

- **Constrained Browser Scope (`Q8.001`–`Q8.004`)**:
  - Scoped to `WORKSPACE_DASHBOARD_AND_SETTINGS_MIRROR`; explicitly excludes arbitrary browser shells, native POSIX PTY, and unrestricted local filesystem access.
- **Default-Disabled Remote Connector & Signed Request Protocol (`Q8.005`, `Q8.006`)**:
  - `REMOTE_CONNECTOR_ENABLED_BY_DEFAULT = false`.
  - `verifySignedConnectorRequest()` enforces explicit pairing enablement, localhost origin allowlist, session token validation, narrow capability allowlist (`workspace.dashboard.read`, `workspace.settings.mirror`, `workspace.manifest.export`, `companion.status.read`), 60-second clock-skew freshness window, replay-nonce deduplication, and canonical HMAC-SHA256 verification.
- **ChromeOS & Samsung DeX Honesty (`Q8.007`–`Q8.009`)**:
  - ChromeOS Android app support is claimed only for Play/ARCVM-enabled Chromebook models; Samsung DeX is validated as Android desktop windowing mode, never a Windows/Linux port.
- **Web Ocarina Mic & PWA Service Worker Cache Safety (`Q8.012`, `Q8.013`)**:
  - `canActivateWebOcarinaMicrophone()` requires explicit user opt-in, granted media permission, and zero raw audio upload/retention.
  - `isPathSafeForPwaOfflineCache()` allows only static assets (`.html`, `.css`, `.js`, `.wasm`, `.svg`, `.png`, `.webp`, `.woff2`, `.ttf`) and blocks `.env`, tokens, secrets, `.gguf` weights, and private workspace endpoints.
- **Cross-Target Capability Parity Report (`Q8.015`)**:
  - `buildCapabilityParityTable()` compares every `QazFeatureCapabilityId` across Android, Windows 11, Linux Desktop, and Browser Companion, proving the browser never claims `NATIVE_POSIX_PTY` (`UNSUPPORTED_BY_SANDBOX`) or `ANDROID_SAF_DOCUMENT_TREE` (`UNSUPPORTED_BY_SANDBOX`).
