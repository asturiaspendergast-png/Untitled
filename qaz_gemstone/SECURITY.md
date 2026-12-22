# QAZ GEMSTONE — Security Policy & Architecture Boundaries (`SECURITY.md`)

**Package Identity:** `com.aistudio.qazgemstone.kxmpzq` (immutable)
**Baseline Version:** `Beta_Version 1.0` (`versionName = "29.0"`, `versionCode = 29`)

---

## 1. True OS Sandbox vs Logical Workspace Tiers (`SEC-01`)

- **Real Operating System Boundary:** Android assigns QAZ GEMSTONE a single unprivileged application UID and enforces kernel-level SELinux / Android Application Sandbox isolation across all Kotlin/Java and native code.
- **Logical Workspace Tiers (`L1`–`L4`):** The `L1` (System), `L2` (User), `L3` (Projects), and `L4` (Python/Storage) tiers are **logical canonical path and symlink containment policies** enforced inside app-private storage (`filesDir/qaz_home/`). They are **not** OS user accounts, Linux kernel namespaces, hardware VMs, or independent security containers.
- **Rootless Design:** QAZ GEMSTONE never requires `su`, Magisk, root privileges, kernel modules, raw packet capture, Wi-Fi monitor mode, or firewall modification.

---

## 2. Permission, Storage & Supply-Chain Guardrails

- **Minimal Permissions:** Only `android.permission.INTERNET` and `android.permission.ACCESS_NETWORK_STATE` are declared in `AndroidManifest.xml`.
- **Zero Broad/Prohibited Permissions:** Zero `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`, `MANAGE_EXTERNAL_STORAGE`, `READ_MEDIA_*`, `QUERY_ALL_PACKAGES`, `SYSTEM_ALERT_WINDOW`, `REQUEST_INSTALL_PACKAGES`, `BIND_ACCESSIBILITY_SERVICE`, SMS, or Call Log permissions.
- **Zero Dynamic Code Loading (DCL):** Loading `.so`, `.dex`, `.jar`, or `.apk` executable code from user storage or downloaded archives is strictly prohibited and rejected by `QazArchiveZipSlipGuardEngine` and `IsolationPolicyGuard`.
- **Scoped User Storage:** External files, audio tracks, and folders are accessed strictly through Android's Storage Access Framework (`OpenDocument`, `OpenMultipleDocuments`, `OpenDocumentTree`, `PickVisualMedia`) using least-privilege persistable URI grants.

---

## 3. Secrets, Logging & Telemetry Protection

- **No Hardcoded Credentials:** Never commit API keys, signing keystores (`*.jks`, private release keystores), `.env` files, or access tokens.
- **Redacted Diagnostics & Exports:** Terminal transcripts, crash diagnostics, and companion logs exclude passwords, bearer tokens, private keys, and sensitive user paths by default (`QazErrorTelemetryRedactionEngine`, `logPromptTextOptIn = false`).
- **Authorized Defensive Scope Only:** Security utilities in QAZ GEMSTONE operate strictly on app-owned workspaces, user-selected local files, or synthetic local fixtures for defensive hardening and education.

---

## 4. Reporting a Vulnerability (`SEC-02`)

If you discover a security vulnerability, privilege bypass, secret leak, or path traversal issue in QAZ GEMSTONE:

1. **Do not** disclose exploit details publicly before a fix is prepared.
2. Report privately via the repository's **GitHub Security Advisories** ("Report a vulnerability") channel or the project maintainer contact listed in the release metadata.
3. Include affected version (`versionName` / `versionCode`), reproduction steps, impacted file/component, and proof of impact without including private user secrets.
4. **Target Response SLA:** Initial acknowledgment within 72 hours; triage and remediation plan within 14 days for confirmed high/critical issues.
