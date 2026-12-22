# QAZ GEMSTONE — Privacy Policy (`docs/PRIVACY_POLICY.md`)

**Effective Version:** `Beta_Version 1.0` (`versionName = "29.0"`, `versionCode = 29`)
**Application ID:** `com.aistudio.qazgemstone.kxmpzq`

---

## 1. Offline-First & Local Data Minimization

QAZ GEMSTONE is designed to operate **offline by default** (`Strict Offline-Only Mode` enabled). Core workspace tools—file manager, Vim editor, rootless terminal shell, Python-compatible subset evaluator, SkullGems audio player, and local diagnostics—process data strictly on your device and do not automatically upload your code, files, audio, prompts, or transcripts to external servers.

---

## 2. Data Classes Stored Locally on Device

| Data Class | Storage Location | Retention & User Control |
|---|---|---|
| Workspace files & projects (`L2`–`L4`) | App-private `filesDir/qaz_home/` | Deleted when you remove files or uninstall the app; exportable via snapshots. |
| App preferences & theme state | AndroidX DataStore (`qaz_gemstone_prefs`) | Cleared via app reset or uninstall. |
| Workspace database (`qaz_gemstone_workspace.db`) | App-private Room SQLite database | Preserved via forward-only migrations (`MIGRATION_1_2`); never uploaded automatically. |
| Imported media & document URIs | Android SAF persistable URI grants | Granted strictly for files/folders you explicitly select; revocable at any time. |
| AI companion chat & prompt logs | App-private storage | Prompt text logging is **off by default** (`logPromptTextOptIn = false`); clearable in 1 tap. |
| Diagnostics & error telemetry | App-private JSONL with redaction | Opt-in local export only; sensitive tokens and credentials are redacted before export. |

---

## 3. Explicit Network Boundaries

When you explicitly disable Strict Offline-Only Mode or initiate a network action:
- **Local Loopback (`127.0.0.1`):** Connects only to a local inference server you explicitly configure on your own device/host.
- **Opt-In Model Downloads:** Uses Android `DownloadManager` over HTTPS only after explicit license and download confirmation, storing weights in app-specific storage (`getExternalFilesDir("models")`).
- **Zero Advertising or Cross-App Tracking:** QAZ GEMSTONE ships zero advertising SDKs, zero analytics trackers, and zero third-party behavioral telemetry SDKs.

---

## 4. Permissions & Keyboard / Input Privacy

- QAZ GEMSTONE declares only `INTERNET` and `ACCESS_NETWORK_STATE`.
- It never requests broad storage permissions, contacts, SMS, call logs, background location, or accessibility services.
- Password fields, access tokens, and sensitive clipboard contents are excluded from diagnostic logging and workspace exports.

---

## 5. Export & Deletion Rights

You can inspect, export (via local snapshot or Markdown/JSON export), or permanently delete your local workspace data, chat history, custom tracks, and saved presets directly inside QAZ GEMSTONE or via Android system App Info -> Clear Storage.
