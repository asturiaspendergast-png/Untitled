# QAZ GEMSTONE Remaster v2.0 — Phase 10 (`RV2.10`) Report: QAZ Link & Encrypted Cross-Device Sync

## Summary
Phase 10 (`RV2.10`, Priority P2) implements **QAZ Link** phone-to-desktop pairing and end-to-end encrypted workspace sync across `:shared-contracts`, `:desktop-app` (Windows 11 / Linux JVM), and `:app` (Android Jetpack Compose), satisfying the Phase 10 Exit Criterion: **no unauthenticated remote execution or file access, and offline mode remains authoritative and fully functional.**

## Architecture & Security Safeguards
1. **Shared KMP Protocol & Policy Contracts (`:shared-contracts`)**
   - `QazLinkAndEncryptedSyncContracts.kt` defines:
     - **LAN-Only QR Pairing Tickets (`qazlink://pair?...`)**: Ephemeral challenge nonces, SHA-256 host fingerprints, short TTL expiry, and strict loopback / RFC1918 / `.local` endpoint validation (blocking public WAN IPs/domains by default with zero open unauthenticated ports).
     - **Mutually Authenticated Authorization Gate (`authorizeRemoteRequest`)**: Enforces verified mutual authentication, non-revoked peer status, unexpired session TTL, strictly monotonic anti-replay nonces, per-capability scope checks (`status.read`, `sync.workspace`, `exec.python`, `exec.model`, `render.avatar`), and per-tool user approval — recording every `ALLOW`/`DENY` event to `QazLinkAuditLogEntry`.
     - **Visible Execution Origin**: Every result tags `LOCAL` vs `REMOTE (QAZ LINK)` explicitly.
     - **Default Sync Exclusion & Conflict Policy (Spec §10.2)**:
       - Blocks API keys (`.env`, `credentials.json`, `*.key`), private SSH keys (`id_rsa`, `id_ed25519`), caches, `.venv/`, model weights (`*.gguf`, `*.onnx`, `*.tflite`), large avatar binaries (`*.glb`, `*.vrm`, `*.pck`), and path traversal (`..`, leading `/`).
       - Uses immutable content SHA-256 hashes and version numbers; conflicting updates surface explicitly (`KEEP_LOCAL_AUTHORITATIVE` default) while keeping local offline storage authoritative.

2. **Desktop JVM Crypto & Sync Runner (`:desktop-app`)**
   - `QazDesktopQazLinkSyncRunner.kt` verifies real JVM `HmacSHA256` constant-time verification (`MessageDigest.isEqual`), real `AES/GCM/NoPadding` 256-bit encryption with random 12-byte IV & authenticated AAD binding on disk, ciphertext tamper rejection, and unauthenticated/revoked peer denial.
   - Wired into `QazDesktopMain --headless-check`, `QazDesktopPlatformAdapters.kt` (`qaz_link_lan_sync`), and `QazDesktopHostStartupTest.kt`.

3. **Android App (`:app`)**
   - `QazRemasterV2Phase10QazLinkEngine.kt` & interactive Studio Card `QazRemasterV2Phase10StudioCard.kt` (`RV2_PHASE_10` tab) with ephemeral LAN QR ticket generation, live capability scope toggles, instant **Revoke Peer** and **Offline-Only** toggles, HMAC/AES-GCM verification, and sync exclusion/conflict diagnostics.
   - CLI `qaz-rv2-phase10 [audit|qr|crypto|sync|full]` (aliases `rv2-phase10`, `qaz-link`, `qaz-sync-v2`) and Python bridge `qaz_phase.rv2_phase10_audit()`.

## Verification
- `:shared-contracts:jvmTest` (`QazLinkAndEncryptedSyncContractsTest`)
- `:desktop-app:test` (`QazDesktopHostStartupTest`)
- `:app:testDebugUnitTest` (`RemasterV2Phase10QazLinkSyncTest` + Phases 0–9 + P9–P12 regression suite)
- Android APK build via `compile_applet`

## Next Phase
- **Phase 11 (`RV2.11`, P0-Rel)**: Final Release Hardening — multi-platform signed package readiness, deterministic SBOM & provenance, clean/upgrade/rollback gates, privacy/a11y sign-off, and user-facing compatibility & known-issues table.
