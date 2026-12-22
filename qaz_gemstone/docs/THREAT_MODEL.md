# QAZ GEMSTONE — Security & Privacy Threat Model

**Scope:** `com.aistudio.qazgemstone.kxmpzq` (`Beta_Version 1.0` / `versionCode = 31`)  
**Alignment:** Global Standard Integrated Remaster §10, §14 (`SEC-01`, `SEC-02`) and Google Play Creator Program Policy  
**True Outer Boundary:** The Android application UID kernel sandbox. QAZ logical workspace tiers (`L1`–`L4`) are application-enforced storage policies, **not** OS-level containers, VMs, or kernel namespaces.

---

## 1. AI Tool Calls & Prompt Injection (`AI-04`, `AI-05`)
- **Threats:** Untrusted workspace text or model output attempting unauthorized file writes, path traversal (`../`), shell execution, or secret exfiltration into prompts/logs.
- **Controls:**
  - `QazUnifiedToolBroker` separates inference from execution: every mutating tool call generates a dry-run preview and requires a single-use, user-confirmed approval token before running.
  - `QazUnifiedToolBroker.resolveScopedFile` enforces canonical path containment inside the authorized workspace root and blocks `L1` read-only writes.
  - `QazWorkspaceContextRetrievalEngine` excludes `.env*`, `*.pem`, `*.key`, `*.jks`, `*.keystore`, `local.properties`, `*secret*`, `*credential*`, and `.qazignore` targets before indexing, and scrubs all retrieved snippets, user memory notes, and diagnostics bundles with `QazUnifiedToolBroker.redactSecrets`.
- **Residual Risk:** Physical device compromise or user-approved destructive edits within writable `L2`–`L4` directories (mitigated by atomic `.qaz_backups` undo snapshots in `QazWorkspaceIdentityRegistry` and `QazPatchDiffAndUndoEngine`).

## 2. Plugins & Dynamic Code Execution
- **Threats:** Loading arbitrary executable `.dex`, `.jar`, `.apk`, or `.so` code from user-writable directories or downloaded archives (violating system integrity and Google Play DCL policy).
- **Controls:**
  - Zero runtime Dynamic Code Loading (DCL); `PluginStateEntity` toggles only static, compile-time Kotlin/Compose modules.
  - `QazArchiveZipSlipGuardEngine` rejects archives containing `.so`, `.dex`, `.jar`, `.apk`, Zip-Slip path escapes, or decompression bombs (`>100x`).
  - `scripts/release_preflight.sh` and CI enforce zero Termux/tmux bindings and zero prohibited native payloads.

## 3. Package Installation & Supply Chain (`LN-03`, `LN-04`, `PY-05`)
- **Threats:** Tampered package archives, MITM metadata downgrade, unverified provenance, or pretending metadata toggles are OS packages.
- **Controls:**
  - `QazCapabilityTruthRegistry` explicitly labels the in-app Linux package catalog as `SIMULATED` (`L2_WIRED`).
  - `QazVerifiedPackageTransactionEngine` verifies SHA-256 payload digests before staging, rejects tampered descriptors, retains pinned offline rollback snapshots, and exports CycloneDX 1.5 SBOM manifests (`qaz_sbom_cyclonedx.json`).

## 4. Rootless Linux Userland & Terminal Execution (`TR-01`..`TR-04`)
- **Threats:** Privilege escalation claims, confusing pipe-shell fallback with a full PTY, or presenting fabricated PIDs as real OS processes.
- **Controls:**
  - Rootless by design: zero `su`, Magisk, root daemons, or kernel module hooks.
  - `QazExecutionSessionManager` distinguishes measured OS PIDs from `QAZ_MANAGED_JOB` records and reports `/system/bin/sh` pipe fallback transparently whenever `libqazpty.so` is absent.

## 5. File Providers, Workspaces & Inbound Intents (`FM-01`..`FM-03`)
- **Threats:** Broad external storage over-privilege (`READ_EXTERNAL_STORAGE`, `MANAGE_EXTERNAL_STORAGE`), path spoofing from external `ACTION_VIEW`/`ACTION_SEND` intents, or silent data loss on revoked SAF URI grants.
- **Controls:**
  - Zero broad storage permissions in `AndroidManifest.xml` (verified by `scripts/release_preflight.sh`).
  - `QazInboundIntentRouter` strictly validates incoming `content://` and `ACTION_SEND` payloads and sanitizes filenames before writing to isolated `inbox/` storage.
  - `QazWorkspaceIdentityRegistry` audits persisted SAF URI grants via `ContentResolver.persistedUriPermissions` and flags revoked URIs non-destructively.

## 6. Keyboard, Clipboard & Input Privacy (`UX-03`, §14)
- **Threats:** Capturing passwords, authentication tokens, or sensitive clipboard contents in terminal transcripts, key-event handlers, or crash/diagnostics logs.
- **Controls:**
  - `QazInputAndPostureObserver` inspects only hardware device capability flags (`SOURCE_KEYBOARD`, `SOURCE_MOUSE`, `SOURCE_STYLUS`) and matches explicit shell shortcuts (`Ctrl+K`, `Ctrl+Shift+T/L`, `Ctrl+1..9`, `Escape`)—it never logs raw keystrokes or clipboard text.
  - `QazDatabaseSchemaAndRetentionCertifier` isolates `SECRETS_AND_CREDENTIALS` from plaintext Room tables and enforces secret redaction across exported diagnostics.

## 7. Media URIs & Audio Pipeline (`MD-01`..`MD-07`)
- **Threats:** Malformed container files causing decoder crashes, silent audio substitution hiding errors, or unpersisted SAF grants losing user playlists on restart.
- **Controls:**
  - Magic-byte header probing identifies container/codec truthfully (`OggS`, `fLaC`, `RIFF/WAVE`, `ID3`/MP3, `ftyp`, `EBML`) without fabricating durations.
  - Decoder failures preserve the user's selected track identity and expose explicit error/retry states with zero synthetic fallback.
  - `bounceCurrentTrackToWav()` performs SHA-256-verified byte-exact export for imported WAV tracks and refuses synthetic substitution for non-WAV encoded sources.

## 8. Model Downloads, Native Builds & Provenance (`AI-01`..`AI-03`)
- **Threats:** Unpinned upstream native C++ commits (`main`/`HEAD` drift), corrupted or substituted `.gguf` weights, or shipping gigabyte weights inside source archives.
- **Controls:**
  - `app/src/main/cpp/llama_cmake/llama_upstream_pin.cmake` fails closed until an audited 40-character commit SHA is pinned (verified in CI).
  - Starter model catalog enforces explicit user-initiated HTTPS downloads to app-private storage with SHA-256 + GGUF magic validation before atomic activation.
  - `scripts/release_preflight.sh` fails if any `.gguf`/`.ggml`/`.onnx`/`.tflite`/`.safetensors`/`.pte` file appears in the source tree.

## 9. Update Channels, Release Integrity & Key Continuity (`CI-01`, `CI-02`)
- **Threats:** Play Console version-code regressions, mismatched release manifests, accidental `.env` or `.jks` leakage, or rotating signing keys.
- **Controls:**
  - `app/build.gradle.kts`, `config/qaz-version.properties`, `docs/RELEASE_MANIFEST.md`, and `docs/BUILD_AND_CI_GUIDE.md` are verified in lockstep by `scripts/release_preflight.sh`, `scripts/validate_beta_release.py`, and `.github/workflows/ci.yml`.
  - Release signing keys remain strictly external (`KEYSTORE_PATH` / CI secrets); `debug.keystore` and `signingConfigs` are never altered.
  - Vulnerability disclosure and response procedures are published in root [`SECURITY.md`](../SECURITY.md).
