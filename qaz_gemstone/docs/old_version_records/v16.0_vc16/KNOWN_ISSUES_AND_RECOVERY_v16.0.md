# QAZ GEMSTONE — Known Issues, Recovery Playbooks & Model Troubleshooting Guide

**Operational Support Reference (Roadmap `496`, `497`, `498`)**

---

## 1. Known Issues — Source Presence vs Runtime Verification (`496`)

| ID | Area | Source Implementation Status | Runtime Verification Status |
|---|---|---|---|
| `KI-01` | Physical Samsung Galaxy A53 5G Profiling & Smoke Pass (`402`, `489`) | Adaptive rendering presets, thermal throttling, accessibility & frame telemetry implemented and unit-tested | **NOT TESTED on physical Galaxy A53 5G** (verified on offline SDK 36 Robolectric only; cloud container has no physical handset/ADB) |
| `KI-02` | Native ARM64 PTY (`libqazpty.so`, `303`) | C++20 PTY source (`app/src/main/cpp/qaz_pty_core.cpp`, `qaz_pty_jni.cpp`) and CMake build wiring present | **NOT TESTED on ARM64 NDK** (NDK/CMake absent in cloud container; rootless Kotlin `/system/bin/sh` stream bridge is active and tested) |
| `KI-03` | Embedded Linked On-Device GGUF Runtime (`257`, `263`) | `QazLocalInferenceRuntime` interface, `LoopbackLocalInferenceRuntime`, and GGUF metadata inspector implemented | **NOT BUNDLED in APK** (no native `llama.cpp` `.so` linked; GGUF execution runs via user-run `127.0.0.1` loopback daemon or deterministic offline fallback) |
| `KI-04` | Release-Key Signed Distribution APK Inspection (`490`) | `app/build.gradle.kts` release `signingConfig` reads external `KEYSTORE_PATH` / `STORE_PASSWORD` | **PENDING EXTERNAL SIGNING** (Debug build and manifest permission audit verified; final release-key APK hash & signature check occurs at distribution signing) |

---

## 2. Recovery Playbooks (`497`)

### Playbook A: Failed PTY Initialization or Unresponsive Shell Tab
- **Symptom:** A terminal tab fails to launch its shell or stops echoing commands.
- **Recovery Steps:**
  1. Tap **Restart Tab** (refresh button in the terminal header) to dispose the stuck stream and spawn a fresh session.
  2. Run `qaz-probe` to confirm active shell bridge (`Kotlin /system/bin/sh` vs native PTY).
  3. If a foreground command stalled, tap **CTRL+C** on the programmer bar or open a clean tab in Tier `L2`/`L3`.
  4. Run `qaz-rescue` to confirm all 4 logical workspace tiers (`L1`–`L4`) are intact and readable.

### Playbook B: Missing Native PTY Library (`libqazpty.so`)
- **Symptom:** `qaz-probe` reports native PTY unavailable and Kotlin fallback active.
- **Recovery Steps:**
  1. No crash occurs—QAZ automatically uses the rootless Kotlin `/system/bin/sh` stream bridge with `QazVtTerminalEmulator`.
  2. **Never copy third-party `.so` libraries into user storage.** QAZ blocks dynamic `.so`/`.dex`/`.jar` loading (`QazUntrustedInputGuard`).
  3. To test native PTY on hardware, compile from source with Android NDK + CMake enabled on an ARM64 build host.

### Playbook C: Revoked or Expired SAF Storage Permissions
- **Symptom:** An external folder mount in `DualFiles` or an imported offline model shows `REVOKED_OR_EXPIRED` or unreadable access.
- **Recovery Steps:**
  1. Open **DualFiles**, review the active **SAF Mount Health** banner, and tap **Re-Grant Folder Access** to pick the folder again via Android's system picker.
  2. For offline models stored on external SAF storage, re-select the file via **Import Model** or stage a local copy inside Tier 4 (`<= 512 MB`) so SAF grant expiration cannot interrupt access.
  3. Open **Settings -> Trust Center -> Security Audit Trail** to inspect recent SAF and recovery events.

---

## 3. Five-Stage Offline Model Troubleshooting Guide (`498`)

QAZ strictly separates the offline AI lifecycle into 5 explicit stages so a metadata-indexed file is never mislabeled as inference-ready:

1. **Stage 1 — Import (SAF Selection):**
   - Selects a user-owned `.gguf`, `.tflite`, `.onnx`, `.safetensors`, `.task`, or `.json` file through Android's zero-permission system document picker.
   - *Fix if stuck:* Verify the document provider allows read access and the selected file is non-empty.
2. **Stage 2 — Inspection (Header, Schema & Integrity):**
   - Validates magic headers (`GGUF`, `TFL3`, etc.), enforces metadata byte/nesting limits, blocks prohibited dynamic code files (`.so`/`.dex`/`.jar`), and computes SHA-256 (or bounded head+tail fingerprint for multi-GB weights).
   - Resulting state is strictly **`Indexed` (Metadata Only)**—not inference-ready.
   - *Fix if rejected:* Ensure the file is not truncated, corrupted, or disguised with a prohibited extension.
3. **Stage 3 — Staging (Optional Tier 4 Local Copy):**
   - Optionally copies verified models (`<= 512 MB`) into app-private Tier 4 `models/` storage for resilience against SAF grant expiry.
   - *Fix if warned:* Check free storage and low-battery advisories before staging large files.
4. **Stage 4 — Runtime Load (Explicit Bind):**
   - Rechecks SHA-256 integrity, evaluates RAM + KV-cache fit, and connects strictly to a validated `127.0.0.1` / `localhost` inference daemon (e.g., local `llama-server` or `ollama` via USB `adb reverse`) or executes a deterministic local JSON persona rule pack.
   - *Fix if `Unavailable`:* Start a local `127.0.0.1` server and run `qaz-llm scan-ports` or `qaz-llm selftest`. Strict Offline-Only Mode still allows `127.0.0.1` loopback while blocking all remote hosts.
5. **Stage 5 — Generation (Streaming, Cancellation & Thermal Throttling):**
   - Streams tokens with bounded response size/timeouts, stop sequences, immediate cancellation, and automatic thermal/low-battery throttling.
   - *Fix if throttled or slow:* Reduce `maxTokens` or `contextLength`, allow the device to cool, or toggle the explicit thermal override inside Companion settings.
