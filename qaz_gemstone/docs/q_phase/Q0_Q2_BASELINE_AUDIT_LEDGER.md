# QAZ GEMSTONE — Q0, Q1 & Q2 Baseline Audit & Evidence Ledger

**Canonical Q-Phase Execution Evidence (`Q0.001`–`Q0.019`, `Q1.001`–`Q1.016`, `Q2.001`–`Q2.015`)**

---

## 1. Q0 Version Source Inventory & Reconciliation (`Q0.001`–`Q0.006`, `Q0.014`)

| Source Path | Observed Pre-Q0 Value | Post-Q0 Canonical Value | Role & Enforcement |
|---|---|---|---|
| `config/qaz-version.properties` | `android.versionCode=21`, `beta.releaseOrdinal=100` | `android.versionCode=24`, `android.versionName=24.0`, `beta.channel=Beta`, `beta.releaseOrdinal=100` | Single canonical version source (`Q0.004`, `Q0.005`, `Q0.006`) |
| `app/build.gradle.kts` | `versionCode = 24`, `versionName = "24.0"`, `CANONICAL_VERSION_CODE = 21` (split drift) | `versionCode = 24`, `versionName = "24.0"`, `CANONICAL_VERSION_CODE = 24`, `CANONICAL_VERSION_NAME = "Beta_Version 1.0"` | Configuration-time `check(defaultConfig.versionCode == canonicalAndroidVersionCode)` fails immediately on drift |
| `BuildConfig` (`com.example.BuildConfig`) | `VERSION_CODE = 24`, `CANONICAL_VERSION_CODE = 21` | `APPLICATION_ID = "com.aistudio.qazgemstone.kxmpzq"`, `VERSION_CODE = 24`, `CANONICAL_VERSION_CODE = 24`, `CANONICAL_VERSION_NAME = "Beta_Version 1.0"`, `BETA_RELEASE_ORDINAL = 100` | Verified by `Phase09Beta1VersionAndFeaturesTest` & `Phase07ReleaseReadinessAndDocsTest` |
| `BetaVersionAuditLogger.kt` | Recorded `expectedVersionCode` & `installedVersionCode`; omitted `applicationId` in JSONL | Records `applicationId`, `displayBetaVersion` (`Beta_Version 1.0`), `betaReleaseOrdinal` (`100`), `expectedVersionCode` (`24`), `installedVersionCode`, `buildType`, `sourceRevision`, `timestampUtc`, `status`, and `reason` | Atomic `.tmp` writes; unwritable targets return `AUDIT_ERROR` and populate `lastPersistenceError` (`Q0.007`, `Q0.008`, `Q0.010`) |
| `docs/RELEASE_MANIFEST.md` & `QazPrivacyAndReleaseCatalog` | `versionCode = 23` / `canonical 21` | `Beta_Version 1.0` (`beta.releaseOrdinal = 100`) / `versionCode = 24` (`versionName = "24.0"`) | Enforced by `scripts/release_preflight.sh` & `scripts/validate_beta_release.py` |
| `README.md`, `docs/MASTER_PLAN.md`, `docs/MIGRATION_GUIDE.md`, `docs/BUILD_AND_CI_GUIDE.md`, `docs/CHANGELOG.md` | Referenced `versionCode = 21` or `23` | Synchronized to `Beta_Version 1.0` (`beta.releaseOrdinal = 100`) and monotonic Android `versionCode = 24` (`versionName = "24.0"`) | Enforced by `scripts/validate_beta_release.py` (`gradle_code == android_code`) |
| `docs/old_version_records/` | Historical `v16.0` (`vc16`) and `v7.0` records | Read-only; zero bytes modified (`Q0.005`, `Q1.005`, `Q18.012`) | Verified by unit test & preflight script |

---

## 2. Q1 Project Archaeology, Doctrine & 27-Heading Changelog Crosswalk (`Q1.001`–`Q1.016`)

### 2.1 Non-Negotiable QAZ Doctrine (`Q1.006`–`Q1.008`, `Q1.012`)
1. **Evidence-First:** A source file, enum, or UI panel is not proof of completion. Every capability uses the 11-tier maturity scale (`NOT_REVIEWED` through `RELEASE_VERIFIED`).
2. **Concise, Direct, Non-Biased:** No fabricated confidence, no filler, no simulated telemetry values, and no invented personal ego.
3. **Standalone & Rootless:** Zero `com.termux` or `tmux` dependencies, daemons, or fallbacks; zero `su`/Magisk/root requirements.
4. **Offline-First Core:** Strict Offline-Only Mode is enabled by default; core terminal, files, editor, and local AI post-install operate without cloud keys.
5. **Product Boundaries (What QAZ Is Not):** Not a full Android OS replacement, not a Windows/Linux installer packaged inside an Android `.apk`, not an unrestricted browser shell with raw host PTY/JNI access, and not a compulsory cloud AI wrapper.

### 2.2 Historical Crosswalk (`Q1.002`–`Q1.004`, `Q1.014`)
- **v7.0 Archive (`001–520`):** Preserved in `docs/old_version_records/QAZ_GEMSTONE_520_MASTER_TODO_ARCHIVE_v7.0.md` -> mapped to `Q0`–`Q18`.
- **v16.0 Roadmap (`001–500`):** Preserved in `docs/old_version_records/v16.0_vc16/QAZ_GEMSTONE_500_UPGRADE_ROADMAP_v16.0.md` -> mapped to `Q0`–`Q18`.
- **v17.0 / v17.1 Tasks (`001–144`) & Workspace Addendum (`145–160`):** Mapped across `Q0` (release/preflight), `Q5` (Android/A53), `Q10` (Container Explorer & L1–L4 storage), `Q11`–`Q13` (Embedded GGUF, AI Model Foundry, QAZ/Vera), and `Q14` (Mobile vs Desktop Mode, 3 layout presets, 4 icon packs, mascot physics).
- **Beta 1.0 Tasks (`161–260`) & 27 Named Changelog Headings (`Phase 5.1` .. `Beta_Version 1.0`, including historical duplicate/irregular `Phase 6.0 / 6.11`):** Annotated and preserved verbatim in `docs/q_phase/03_HISTORICAL_PHASE_MAP_AND_QAZ_DOCTRINE.md`.

---

## 3. Q2 Platform Compatibility & Honest Target Matrix (`Q2.001`–`Q2.015`)

| Target Surface | Canonical Status (`Q2.014`) | Capability Maturity (`Q1.013`) | Package / Install Boundary (`Q2.005`–`Q2.012`) |
|---|---|---|---|
| Android Phone / Tablet / Foldable (`API 26–36`) | `SUPPORTED` (Emulator/JVM verified; Physical A53 `NOT TESTED`) | `INTEGRATION_TESTED` / `PACKAGED` | Android `.apk` / `.aab` (`arm64-v8a`, `armeabi-v7a`, `x86_64`) |
| Samsung DeX (Android Desktop Windowing) | `EXPERIMENTAL` (`NOT TESTED` on physical DeX dock) | `INTEGRATION_TESTED` | Same Android `.apk` running in Android multi-window desktop mode (`Q2.010` — not a separate OS port) |
| ChromeOS (Play-Enabled Models Only) | `EXPERIMENTAL` (`NOT TESTED` on physical Chromebook) | `PRESENT_IN_SOURCE` | Android `.apk` on eligible ARC++/ARCVM Chromebooks only (`Q2.009` — not universal across all Chromebooks) |
| Windows 11 Native Desktop | `NOT_BUILT` (Bridge scripts & path mapping only in Android app) | `PRESENT_IN_SOURCE` (Bridge/Config only) | Requires separate native `.msi`/`.exe` build (`Q6`). Android `.apk` is not a Windows installer; Microsoft Store WSA ended March 5, 2025 (`Q2.005`, `Q2.006`) |
| Linux Native Desktop | `NOT_BUILT` (Bridge scripts & path mapping only in Android app) | `PRESENT_IN_SOURCE` (Bridge/Config only) | Requires separate native `.deb`/`.rpm` build (`Q7`). Android Linux shell features do not constitute a native Linux desktop build |
| macOS Companion | `NOT_BUILT` (Future evaluation after Windows/Linux) | `PRESENT_IN_SOURCE` (Bridge/Config only) | Future native desktop evaluation (`Q2.002`, `Q2.015`); currently generates loopback/ADB helper script only |
| Web / PWA Browser Companion | `NOT_BUILT` (Constrained companion specification) | `PRESENT_IN_SOURCE` (Bridge/Config only) | Requires separate Web/PWA build (`Q8`). Browser sandbox has no direct arbitrary shell, native POSIX PTY, unrestricted filesystem access, or Android JNI (`Q2.011`) |
