# QAZ GEMSTONE — Release Manifest (v16.0)

**Canonical Release Record (Roadmap `491`, `499`)**

| Field | Verified Value |
|---|---|
| Application ID (Play Package) | `com.aistudio.qazgemstone.kxmpzq` (immutable) |
| Android Namespace | `com.example` (immutable) |
| Version Name / Code | `16.0` / `16` |
| Android API Range | `minSdk = 26` (Android 8.0) .. `targetSdk = 36`, `compileSdk = 36 (minorApiLevel = 1)` |
| Room Database Schema | `qaz_gemstone_workspace.db`, `SCHEMA_VERSION = 2` (non-destructive `MIGRATION_1_2`) |
| Supported ABIs | Optional CMake native target (`libqazpty.so`): `arm64-v8a`, `armeabi-v7a`, `x86_64`; Kotlin `/system/bin/sh` rootless stream bridge active when NDK is absent |
| Build Verification | `compile_applet` Debug build + `scripts/release_preflight.sh`: **PASS** |
| Automated Test Verification | **213 / 213** JVM & SDK 36 Robolectric tests passing across **35** suites (`0` failures, `0` errors, `0` skipped) |

---

## 1. Permission & Play Policy Audit (Passed)

- **Declared Android Install-Time Permissions (2 total):**
  - `android.permission.INTERNET` — optional user-initiated terminal network tools (`qaz-curl`, `qaz-dns`, `qaz-tls`, `qaz-audit`) and optional user-configured `127.0.0.1` loopback LLM server.
  - `android.permission.ACCESS_NETWORK_STATE` — read-only network transport diagnostics (`NetworkConnectivityProbe`).
- **Auto-Merged AndroidX Internal Permission:**
  - `com.aistudio.qazgemstone.kxmpzq.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (signature-level AndroidX internal guard).
- **Zero Prohibited / Broad Permissions Verified by `QazManifestSecurityAuditor`:**
  - Zero `READ_EXTERNAL_STORAGE` / `WRITE_EXTERNAL_STORAGE` / `MANAGE_EXTERNAL_STORAGE` / `READ_MEDIA_*`
  - Zero `QUERY_ALL_PACKAGES` / `SYSTEM_ALERT_WINDOW` / `REQUEST_INSTALL_PACKAGES` / `BIND_ACCESSIBILITY_SERVICE` / SMS / Call Log permissions
  - Zero dynamic `.so` / `.dex` / `.jar` loading from user storage (`QazUntrustedInputGuard.isProhibitedDynamicCodeFile`)

---

## 2. Hard Architectural Boundaries (`499`)

- **No Termux / No tmux:** Strictly enforced across codebase, dependencies, manifests, and runtime commands. Zero external Termux/tmux bindings, daemons, services, or fallbacks.
- **Rootless Only:** Zero `su`, Magisk, or root-privilege requirements anywhere in the app.
- **App-Level Logical Tiers:** Isolation Tiers `L1`–`L4` enforce canonical path checks, symlink-escape rejection, and fail-closed cross-tier allowlists inside Android's app sandbox—not separate Android OS users or a hardware hypervisor.
- **Offline-First & Strict Offline-Only Mode:** All core modules work with networks disabled; Strict Offline-Only Mode (`Settings -> Security Controls`) blocks outbound non-loopback terminal diagnostics while keeping `127.0.0.1` local services and deterministic fallback active.

---

## 3. Native Library & SBOM Review (`469`)

| Component | ABI Coverage | License | Verification Status |
|---|---|---|---|
| `libqazpty.so` (`qaz_pty_core.cpp`, `qaz_pty_jni.cpp`) | Optional `arm64-v8a`, `armeabi-v7a`, `x86_64` | QAZ Original C++20 | Source audited; NDK/CMake absent in cloud container (Kotlin `/system/bin/sh` bridge active) |
| Jetpack Compose / Room / DataStore / Navigation / Core | Standard AndroidX AARs | Apache-2.0 | Audited via `QazComplianceAndSbomCatalog`; zero ad SDKs |

---

## 4. Known Limitations & Pending External Gates

| Gate | Status | Notes |
|---|---|---|
| Physical Samsung Galaxy A53 5G Smoke & Profiling Pass (`402`, `489`) | `NOT TESTED` | Cloud container has no physical handset or ADB; must be run on physical Galaxy A53 5G before claiming device-ready. |
| Release-Key Signed APK / AAB Distribution Inspection (`490`) | `PENDING EXTERNAL SIGNING` | Release signing uses external `KEYSTORE_PATH` / `STORE_PASSWORD` environment variables during distribution build; inspect final signed APK SHA-256 and permissions before Play upload. |
| Native ARM64 `libqazpty.so` NDK Runtime Verification (`303`) | `NOT TESTED` | Requires Android NDK + CMake + physical ARM64 handset. |
| Bundled Linked On-Device GGUF Runtime (`257`, `263`) | `NOT BUNDLED` | Zero dynamic `.so` loading; GGUF execution runs via user-run `127.0.0.1` local loopback daemon (`llama-server` / Ollama) or deterministic offline fallback. |
