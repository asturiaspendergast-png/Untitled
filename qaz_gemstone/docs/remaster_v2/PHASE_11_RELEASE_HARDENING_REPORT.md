# QAZ GEMSTONE Remaster v2.0 — Phase 11 (`RV2.11`) Report: Release Hardening & Honest Sign-Off

## Summary
Phase 11 (`RV2.11`, Priority P0-Rel) completes the Remaster v2.0 engineering roadmap across `:shared-contracts`, `:desktop-app`, and `:app` by implementing deterministic CycloneDX 1.5 SBOM generation, live Android manifest privacy & Google Play Creator Program permission verification, monotonic version upgrade & staging rollback checks, WCAG 2.1 accessibility sign-off, and an **honest `RELEASE_VERIFIED` gate** that refuses to mark any target platform verified without real signed installation and physical hardware acceptance evidence.

## Architecture & Deliverables
1. **Shared KMP Release Hardening Contracts (`:shared-contracts`)**
   - `QazReleaseHardeningContracts.kt` defines:
     - **Strict `RELEASE_VERIFIED` Promotion Gate (`canPromoteToReleaseVerified`)**: Requires signed artifact production, valid 64-hex SHA-256 digest, real install verification, upgrade/rollback verification, and physical hardware acceptance. Prevents false promotion of un-installed builds.
     - **6-Lane Target Matrix**: `android-arm64`, `android-x86_64`, `windows11-x64`, `windows11-arm64`, `linux-x86_64`, `linux-arm64` (separate ARM64 lanes never assumed from x64).
     - **Deterministic CycloneDX 1.5 SBOM Generator**: Byte-for-byte reproducible JSON listing project modules, runtime libraries, and explicit unbundled external asset notices (`zeroBundledWeights = true`).
     - **Privacy & Play Permissions Audit**: Verifies zero prohibited Creator Program permissions (0/12), zero broad/sensitive storage permissions (`MANAGE_EXTERNAL_STORAGE`, `READ_EXTERNAL_STORAGE`, `QUERY_ALL_PACKAGES`), `allowBackup="false"`, zero ad SDKs, zero Dynamic Code Loading (DCL), and offline-first defaults.
     - **Lifecycle Migration Audit**: Enforces monotonic `versionCode` progression (`28 -> 29`, blocking downgrades), Room `MIGRATION_1_2`, and atomic staging backup/rollback.
     - **Disclosed Known Issues Catalog**: Explicit entries for missing external Godot/.glb 3D avatar assets, missing upstream Vera `.py` archive, NDK/native build gates, and physical Galaxy A53 5G / signed MSI/DEB runner sign-off.

2. **Desktop JVM Host (`:desktop-app`)**
   - `QazDesktopReleaseHardeningRunner.kt` writes the deterministic CycloneDX SBOM to disk twice, verifies identical 64-hex SHA-256 digests, and confirms zero false `RELEASE_VERIFIED` claims.
   - Wired into `QazDesktopMain --headless-check`, `QazDesktopPlatformAdapters.kt`, and `QazDesktopHostStartupTest.kt`.

3. **Android App (`:app`)**
   - `QazRemasterV2Phase11ReleaseHardeningEngine.kt` inspects live `PackageManager.GET_PERMISSIONS` and `ApplicationInfo.FLAG_ALLOW_BACKUP`, validates `BuildConfig.VERSION_CODE`, and computes the SBOM SHA-256 digest.
   - `QazRemasterV2Phase11StudioCard.kt` (`RV2_PHASE_11` tab) surfaces the 6-lane honest release matrix, SBOM provenance, Privacy/Lifecycle/A11y sign-off, and known issues.
   - CLI `qaz-rv2-phase11 [audit|sbom|privacy|compat|full]` (aliases `rv2-phase11`, `qaz-release-gate`, `qaz-sbom-v2`, `qaz-compat`) and Python bridge `qaz_phase.rv2_phase11_audit()`.

## Verification
- `:shared-contracts:jvmTest` (`QazReleaseHardeningContractsTest` + all prior contracts)
- `:desktop-app:test` (`QazDesktopHostStartupTest` Phases 1–11)
- `:app:testDebugUnitTest` (`RemasterV2Phase11ReleaseHardeningTest` + Phases 0–10 + P9–P12 regression suite)
- Full Android APK build via `compile_applet`
