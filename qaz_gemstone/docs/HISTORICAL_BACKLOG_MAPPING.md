# QAZ GEMSTONE — Historical Backlog Mapping (`v7.0` -> `v16.0` -> `v17.0` / `v17.1`)

**Cross-Era Traceability & Archive Mapping Record (Roadmap `003`, `011`)**

All earlier planning documents are preserved intact inside [`docs/old_version_records/v16.0_vc16/`](./old_version_records/v16.0_vc16/):

| Era | Version Baseline | Preserved Artifact(s) | Current Role |
|---|---|---|---|
| Early Snapshot (`v7.0 / Phase 6.0`) | `FUTURE_UPGRADES_500.md` (520 items) | [`FUTURE_UPGRADES_500_v7.0_archive.md`](./old_version_records/v16.0_vc16/FUTURE_UPGRADES_500_v7.0_archive.md) | Historical reference |
| Consolidated Platform (`v16.0 / vc16`) | `QAZ_GEMSTONE_500_UPGRADE_ROADMAP.md` (500 items, Phases 01–10) + `v16.0` docs | [`QAZ_GEMSTONE_500_UPGRADE_ROADMAP_v16.0.md`](./old_version_records/v16.0_vc16/QAZ_GEMSTONE_500_UPGRADE_ROADMAP_v16.0.md), [`HISTORICAL_BACKLOG_MAPPING_v16.0.md`](./old_version_records/v16.0_vc16/HISTORICAL_BACKLOG_MAPPING_v16.0.md), `MASTER_PLAN_v16.0.md`, `RELEASE_MANIFEST_v16.0.md`, `CHANGELOG_v16.0.md` | Preserved `v16.0` archive baseline |
| Stabilization & Native AI (`v17.0` -> `v17.1 / vc18`) | `QAZ_GEMSTONE_v17_1_STABILIZATION_AI_MASTER_ROADMAP_PHASE7.md` (Tasks `001–144`) + `QAZ_GEMSTONE_PHASE7_DESKTOP_MODE_IMPLEMENTATION_BRIEF.md` | [`QAZ_GEMSTONE_v17_1_STABILIZATION_AI_MASTER_ROADMAP_PHASE7.md`](./QAZ_GEMSTONE_v17_1_STABILIZATION_AI_MASTER_ROADMAP_PHASE7.md), [`QAZ_GEMSTONE_PHASE7_DESKTOP_MODE_IMPLEMENTATION_BRIEF.md`](./QAZ_GEMSTONE_PHASE7_DESKTOP_MODE_IMPLEMENTATION_BRIEF.md), [`QAZ_GEMSTONE_STARTER_MODEL_CATALOG.json`](./QAZ_GEMSTONE_STARTER_MODEL_CATALOG.json) | **Active authoritative execution plan** |

---

## Era-to-Era Mapping (`v16.0` Phases 01–10 -> `v17.1` Stabilization & Phase 7)

| `v16.0` Domain | Legacy `v16.0` Reference | `v17.1` Stabilization / Continuation Scope | Notes |
|---|---|---|---|
| App Identity, Packaging, Preflight, CI | `001–050` | **Tasks `001–034`** (Phases 00–02) | Upgrades preflight to parse `app/build.gradle.kts` (`v17.0` / `vc17`), stops CI NDK `|| echo` failure masking, adds `gradlew.bat`, and hardens lint gate |
| Galaxy A53 5G Hardware Validation | `011–020`, `174`, `303`, `402`, `489` | **Tasks `035–046`** (Phase 03) | Consolidates hardware smoke, rotation, SAF revocation, thermal, audio/TalkBack, and airplane-mode acceptance |
| Embedded Native GGUF Runtime | `255–263` *(previously unbundled)* | **Tasks `047–064`** (Phase 04) | Replaces external-loopback-only execution with pinned `llama.cpp` ARM64 CMake/JNI runtime while keeping loopback optional |
| Starter Model Foundry & Profiles | `251–300` *(manual SAF import & old static profiles)* | **Tasks `065–100`** (Phases 05–06) | Adds opt-in `DownloadManager` catalog installer (`PIN_REQUIRED` SHA/commit security), fixes TinyLlama Zephyr template & non-guessing fallback |
| Desktop Mode, Icon Packs & Floating Mascot | `051–150`, Phase 6.10 bubble arcade | **Tasks `113–144`** (Phase 07 P2 Addendum) | Formalizes strict `MobileMode` vs `DesktopMode`, 3 selectable presets, 3 independent semantic icon packs, damped mascot bounds/physics, and asset provenance/terminology lint |
