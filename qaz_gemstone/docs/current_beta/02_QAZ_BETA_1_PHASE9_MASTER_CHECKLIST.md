# QAZ GEMSTONE — Beta_Version 1.0 / Phase 9 Master Checklist (`145–260`)

**Active Canonical Version:** `Beta_Version 1.0` (`beta.releaseOrdinal = 100`, `android.versionCode = 21`)  
**Next Sequential Version:** `Beta_Version 1.01` (`beta.releaseOrdinal = 101`, `android.versionCode = 22`)  
**Immutable Package & Namespace:** `com.aistudio.qazgemstone.kxmpzq` / `com.example`

---

## 1. Carry-Forward Phase 8 Verification (`145–160`)
- [x] `145–149` Container Explorer, SAF mount health, atomic copy/move/trash, ZIP extraction guard, and `QAZBK1` encrypted backup (`QazHybridStorageEngine.kt`, `QazFileOperationsEngine.kt`, `QazSecurityAndReleaseCenter.kt`).
- [x] `150–160` `GemstonePlugin` lifecycle interface (`onLoad`, `onUnload`, `onExecute`) and `PluginManager` dynamic in-process registration with zero `.dex`/`.jar`/`.so` dynamic code loading (`GemstonePlugin.kt`, `PluginManager.kt`, `GemstonePluginLifecycleTest.kt`).

## 2. Phase 9A — Beta Identity Reset & Version Integrity (`161–173`, P0)
- [x] `161` Canonical version source at `/config/qaz-version.properties` (`beta.channel=Beta`, `beta.releaseOrdinal=100`, `android.versionCode=21`).
- [x] `162–164` Deterministic integer ordinal formatter (`100 -> Beta_Version 1.0`, `101 -> Beta_Version 1.01`, `199 -> Beta_Version 1.99`, `200 -> Beta_Version 2.0`), never floating-point arithmetic (`BetaVersionAuditLogger.formatBetaVersionLabel`).
- [x] `165` Monotonic `versionCode = 21` in `app/build.gradle.kts` above Play Console version `20`.
- [x] `166–168` `BetaVersionAuditLogger` append-only JSON Lines log in `files/version-audit/version-checks.jsonl` with 1 MB rotation to `version-checks.previous.jsonl` (`MATCH`, `VERSION_NAME_MISMATCH`, `VERSION_CODE_MISMATCH`, `MANIFEST_MISMATCH`, `UPGRADE_DETECTED`, `AUDIT_ERROR`).
- [x] `169` **About QAZ & Version History** UI card in Settings (`SettingsAboutQazVersionHistoryCard` in `QazBetaPhase9Panels.kt`).
- [x] `170–173` Read-only validator `/scripts/validate_beta_release.py` integrated into `/scripts/release_preflight.sh`; active documentation synchronized while `docs/old_version_records/` remains untouched.

## 3. Phase 9B — Hidden GEMS Mode: QAZ Shuttle Arcade (`174–195`, P1/P2)
- [x] `174–178` Isolated virtual arcade workspace (`HiddenGemsArcadeEngine` in `QazBetaPhase9Suite.kt`), crowded-desktop eligibility (`isHiddenGemsEligible`, never auto-launching), 4-tap orb gesture (`FourTapOrbGestureDetector`) + accessible Launch button (`hidden_gems_launch_btn`).
- [x] `179–188` Decorative `GameOnlyAppPlanet` copies with 5-hit capture meter (`applyAlienCaptureHit`, never mutating real `DesktopAppEntity` records), 4 original alien types (`BUBBLE_FRY_SWARM`, `PRISM_RAY`, `LANTERN_DRIFTER`, `CROWN_JELLYFISH_BOSS`), HP/SP HUD, Aegis Shield, and planet rescue on alien/boss defeat.
- [x] `189–195` Local session save/load (`files/hidden-gems/hidden-gems-session.json`), pause/resume, and clean exit to normal QAZ desktop.

## 4. Phase 9C — QAZ Mood Icon & Animated Persona Packs (`196–207`, P1)
- [x] `196–200` 8 graphical vector mood states (`NEUTRAL`, `HAPPY`, `EXCITED`, `SURPRISED`, `FRUSTRATED`, `DISAPPOINTED`, `SHIELDED`, `CELEBRATING`) rendered via `QazGraphicalMoodOrbAvatar` (no ASCII faces).
- [x] `201` HP/SP bars rendered ONLY when Hidden GEMS gameplay is active (`QazMoodIconRegistry.shouldShowGameplayVitalsOnOrb`).
- [x] `202–207` `QazMoodIconRegistry.validateCustomAsset` enforcing 2 MB byte cap, 60-frame cap, 512px dimension cap, magic-header checks, and fallback to built-in original vector pack on invalid assets.

## 5. Phase 9D — Companion Orb Physics & Control Refinement (`208–219`, P1)
- [x] `208–216` `QazCompanionOrbPhysicsEngine` direct finger drag ownership (`beginDirectDrag`), velocity clamping (`maxSpeedPxPerSec`), deterministic friction, settle threshold (`minSettleSpeedPxPerSec`), immediate freeze (`freezeImmediately`), palette edge flash, rate-limited sparks (`maxActiveSparks = 8`), and Reduced Motion / Battery Saver suppression.

## 6. Phase 9E — QAZ Bubble Ocarina (`220–230`, P2)
- [x] `220–230` `QazBubbleOcarinaEngine` 6 touch-only bubble note holes (`C5`..`C6`) playable out of the box with zero permissions, octave selector, and opt-in Microphone Breath Control (`microphoneBreathEnabled = false` by default) computing a short-lived scalar amplitude envelope in RAM only (`0` raw audio files persisted).

## 7. Phase 9 Reserve Additions & Shared QA (`231–260`)
- [x] `231–250` Workspace Scene Profiles (`QazWorkspaceSceneProfile`), Offline GEM Ledger achievements (`GemLedgerAchievement`), and non-destructive Desktop Arrangement preview (`DesktopArrangementProposal`).
- [x] `251–260` Automated unit & Robolectric verification (`Phase09Beta1VersionAndFeaturesTest.kt`); physical Samsung Galaxy A53 5G hardware gates remain honestly marked `NOT TESTED` until executed on handset.
