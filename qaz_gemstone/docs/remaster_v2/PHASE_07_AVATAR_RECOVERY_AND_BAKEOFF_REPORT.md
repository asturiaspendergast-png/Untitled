# QAZ GEMSTONE Remaster v2.0 — Phase 7 (`RV2.07`) Report
## Avatar Renderer Asset Recovery, 39-Bone Rig Contract & Godot/Filament Bake-Off Gate

**Status:** COMPLETE (Unit, Desktop Live Workspace Scanner, and Robolectric Verified)  
**Priority:** P1  
**Spec Reference:** `/public/assets/aistudio/QAZ_GEMSTONE_REMASTER_SPEC_V2_54354940.md` (§7, §16.5, Phase 7)

---

### 1. Versioned `AvatarRigContract` v1.0.0 (`:shared-contracts`)
- **39-Bone Canonical Skeleton:** Maps Kotlin rig names (`root`, `pelvis`, `spine_01..03`, `neck_01`, `head`, `jaw`, `eye_l/r`, arms, fingers, legs, toes, `hair_root`, `brow_l/r`) explicitly to Vera Bishop Python/Godot aliases (`Root`, `Hips`, `Spine`, `Chest`, `Head`, `Jaw`, `LeftEye`, etc.) with verified parent graph, bind-pose zero-drift check, and per-joint pitch/yaw/roll clamping.
- **Coordinate Conversion:** Pure Z-up ↔ Y-up right-handed conversion (`(x, y, z)_Zup <-> (x, z, -y)_Yup`) verified via round-trip tests.
- **Expression & Viseme Surface:** 7 facial channels (`jaw_open`, `eye_blink_l/r`, `brow_raise`, `brow_furrow`, `lip_smile`, `lip_pucker`), 17 FACS Action Units (`AU01..AU45`), and 10 TTS visemes (`SIL`, `MBP`, `FV`, `TH`, `L`, `EE`, `IH`, `OU`, `OH`, `AA`).
- **Known Asset Defects Preserved Honestly:** Missing eyelid geometry and limited finger articulation are disclosed at the asset/rig level and never masked with inflated animation multipliers.

### 2. Renderer-Neutral Avatar Modes & Live Pixel Companion Fallback
- All 4 modes (`PIXEL_COMPANION`, `PORTRAIT_2_5D`, `MOBILE_3D`, `DESKTOP_3D`) consume the identical `QazAvatarStateFrame` contract.
- Low-memory mode and missing external `.glb` assets gracefully fall back to `PIXEL_COMPANION` across Android, Windows 11, and Linux without losing persona identity or viseme state.
- Background/thermal pause zeroes FPS (`targetFpsCap = 0`), and `reducedMotion` forces optional VFX to `QazVfxQualityPreset.OFF` so text legibility is never compromised.

### 3. External Asset Recovery & Godot 4.x vs Filament Bake-Off Gate
- Both the Desktop live workspace scanner (`QazDesktopAvatarBakeoffRunner`) and Android asset probe (`QazRemasterV2Phase7AvatarBakeoffEngine`) verify disk/APK contents honestly: **0 external Godot (`.gd`/`.tscn`/`project.godot`) and 0 `.glb` files** are currently present in the workspace.
- Pure binary glTF 2.0 `.glb` magic/version validation (`"glTF"`, version `2`) is active and tested for immediate intake once external assets are supplied.
- Prototype A (**Godot 4.x**, documenting Android single-engine-per-process & resize/orientation lifecycle testing) and Prototype B (**Google Filament glTF 2.0**) both stay strictly gated (`realFrameCaptured = false`, `PENDING_EXTERNAL_ASSET_RECOVERY`) — no renderer winner is fabricated without real GPU frame evidence.
- **Next Phase:** `RV2.08` (Phase 8 — UI/UX Remaster: QAZ Neural Cyberdeck).
