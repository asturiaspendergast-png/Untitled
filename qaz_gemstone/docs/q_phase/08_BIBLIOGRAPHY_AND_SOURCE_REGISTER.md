# QAZ GEMSTONE — Bibliography & Source Register

**Research checked:** 7 December 2026. Re-check version-sensitive pages before implementation or release. Sources below separate official vendor documentation from project-derived findings and engineering recommendations.

## A. Project-source documents inspected

1. Latest supplied `qaz-gemstone (1).zip` archive, 42,648,722 bytes, 546 entries, extracted for review.
2. `README.md` — current beta/version baseline, build instructions, offline-first and immutable project rules.
3. `docs/CHANGELOG.md` — 27 named section headings in total: six v17/Beta continuation headings plus 21 legacy Phase 5.1 through Phase 10.2 headings.
4. `docs/MASTER_PLAN.md` — active source baseline and task-range context.
5. `docs/HISTORICAL_BACKLOG_MAPPING.md` — v7.0 520-item, v16.0 500-item and v17 mapping.
6. `docs/old_version_records/v16.0_vc16/QAZ_GEMSTONE_500_UPGRADE_ROADMAP_v16.0.md` — 500-item plan in ten phases.
7. `docs/old_version_records/v16.0_vc16/FUTURE_UPGRADES_500_v7.0_archive.md` — original 520-item backlog.
8. `docs/QAZ_GEMSTONE_v17_1_STABILIZATION_AI_MASTER_ROADMAP_PHASE7.md` and `docs/QAZ_GEMSTONE_PHASE7_DESKTOP_MODE_IMPLEMENTATION_BRIEF.md` — native AI, desktop, icon and mascot scope.
9. `docs/QAZ_GEMSTONE_STARTER_MODEL_CATALOG.json` and matching app asset catalog — model definitions and verification placeholders.
10. `settings.gradle.kts`, `app/build.gradle.kts`, `app/src/main/cpp/CMakeLists.txt`, `QazMultiPlatformSupportEngine.kt`, `QazMultiPlatformSupportPanel.kt` — actual module structure, version declarations, Android-only build configuration, native targets and platform selector behavior.

## B. Official platform and framework documentation

**R1 — Kotlin Multiplatform overview**  
https://kotlinlang.org/docs/multiplatform-intro.html  
Use: shared Kotlin logic and platform-target overview.

**R2 — Compose Multiplatform supported platforms**  
https://www.jetbrains.com/help/kotlin-multiplatform-dev/compose-multiplatform-supported-platforms.html  
Use: framework support matrix and maturity caveats; not a substitute for QAZ device testing.

**R3 — Kotlin Multiplatform migration from existing Android application**  
https://kotlinlang.org/docs/multiplatform/migrate-from-android.html  
Use: incremental migration strategy and platform-specific code separation.

**R4 — Compose Multiplatform native distributions**  
https://www.jetbrains.com/help/kotlin-multiplatform-dev/compose-native-distribution.html  
Use: Windows/Linux packaging formats, build host and distribution notes.

**R5 — Android ABI management**  
https://developer.android.com/ndk/guides/abis  
Use: ABI packaging and native library compatibility.

**R6 — Android minimum SDK behavior**  
https://developer.android.com/guide/topics/manifest/uses-sdk-element  
Use: minSdk/install compatibility interpretation.

**R7 — Android Emulator system requirements**  
https://developer.android.com/studio/run/emulator  
Use: desktop emulator hardware requirements; USB-connected physical devices may be more practical on limited hardware.

**R8 — ChromeOS Android app compatibility**  
https://support.google.com/chromebook/answer/7021273  
Use: only supported Chromebooks can install/run Android apps; validate exact model.

**R9 — Microsoft Windows Subsystem for Android end of availability**  
https://learn.microsoft.com/en-us/windows/android/wsa/  
Use: do not base Windows distribution on WSA; confirm lifecycle/status before relying on this path.

## C. Google AI Studio / Gemini documentation

**R10 — Google AI Studio Build Mode**  
https://ai.google.dev/gemini-api/docs/aistudio-build-mode  
Use: separate web and native Android build workflows and GitHub import. It is not a Windows/Linux desktop packaging system.

**R11 — Gemini Apps file uploads**  
https://support.google.com/gemini/answer/14903178  
Use: general file/ZIP upload constraints. Product limits can differ from AI Studio Build Mode and API usage.

**R12 — Gemini API document processing**  
https://ai.google.dev/gemini-api/docs/document-processing  
Use: API document/PDF processing. Do not confuse API limits with Gemini Apps or AI Studio Build Mode limits.

## D. Freebuff / Codebuff workflow references

**R13 — Codebuff / Freebuff official documentation**  
https://www.codebuff.com/docs  
Use: current product modes, CLI and agent workflow. Verify feature names and supported platforms before use.

**R14 — Codebuff privacy policy**  
https://www.codebuff.com/privacy  
Use: evaluate data handling before supplying source repositories, secrets or private files. Re-read current policy and product settings.

## E. Evidence distinctions and research caveats

- Project-derived facts describe the uploaded source snapshot, not necessarily the user's currently installed APK or later unuploaded branch.
- Framework support statements are upstream toolchain facts, not QAZ compatibility claims.
- Gemini Apps, AI Studio Build Mode and Gemini API have different file/import limits. Do not apply one product's upload rules to another.
- Google's published file-size/file-count rules do not establish a universal 100-page PDF ceiling across all Gemini products. This handoff deliberately keeps each PDF volume under 100 pages as a practical context-management choice.
- A `platform selector`, generated path or bridge script does not prove a native target exists.
- A model file downloaded or indexed does not prove inference works; only successful local generation proves the runtime path.
- External Codebuff/Freebuff code is optional candidate material and must pass provenance, license, security and regression review.
