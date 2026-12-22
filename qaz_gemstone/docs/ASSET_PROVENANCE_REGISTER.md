# QAZ GEMSTONE — Visual, Audio, Font & Model Asset Provenance Register (`v17.0`)

**Roadmap Reference:** Phase 7 Addendum Tasks `116`, `117`, `118`, `119`  
**Automated Validator:** [`scripts/check_branding_assets.py`](../scripts/check_branding_assets.py)  
**Visual Contact Sheet:** [`docs/ASSET_CONTACT_SHEET.html`](./ASSET_CONTACT_SHEET.html)

---

## 1. Provenance Policy (`116`, `117`)

Every distributed icon, wallpaper, companion portrait, vector badge, font, audio cue, motion curve, and starter model catalog reference in QAZ GEMSTONE has a documented origin, license/permission basis, and attribution status. Zero third-party proprietary logos, ripped console/OS icons, copied character art, or unattributed audio files are shipped in the APK.

---

## 2. Distributed Drawable, Mipmap & Font Assets (`app/src/main/res/` — 44 Assets)

| Asset Path | Asset Category | Creator / Source | License / Permission Basis | Attribution Required | Intended Distribution |
|---|---|---|---|---|---|
| `drawable/ic_launcher_background.xml` | Adaptive Icon Background | Original QAZ Vector XML (`QAZ Project`) | Project-owned original code | None | Bundled in APK |
| `drawable/ic_launcher_foreground.xml` | Adaptive Icon Foreground | Original QAZ Vector XML (`QAZ Project`) | Project-owned original code | None | Bundled in APK |
| `drawable/img_login_portal_bg_1797381377591.jpg` | Cyberdeck Session Login Backdrop | Original QAZ Generated Artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `drawable/img_neon_district_remaster_1797381375840.jpg` | Remastered Wallpaper (`neon_district`) | Original QAZ Generated Wallpaper (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `drawable/qaz_icon_ai_lab.png` | QAZ Semantic App Icon (`ai_lab`) | Original QAZ Medallion Artwork (`scripts/generate_qaz_coin_icon.py` / `QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `drawable/qaz_icon_app_library.png` | QAZ Semantic App Icon (`app_library`) | Original QAZ Medallion Artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `drawable/qaz_icon_browser.png` | QAZ Semantic App Icon (`browser`) | Original QAZ Medallion Artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `drawable/qaz_icon_developer.png` | QAZ Semantic App Icon (`developer`) | Original QAZ Medallion Artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `drawable/qaz_icon_devices.png` | QAZ Semantic App Icon (`devices`) | Original QAZ Medallion Artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `drawable/qaz_icon_diagnostics.png` | QAZ Semantic App Icon (`diagnostics`) | Original QAZ Medallion Artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `drawable/qaz_icon_files.png` | QAZ Semantic App Icon (`files`) | Original QAZ Medallion Artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `drawable/qaz_icon_games.png` | QAZ Semantic App Icon (`games`) | Original QAZ Medallion Artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `drawable/qaz_icon_help.png` | QAZ Semantic App Icon (`help`) | Original QAZ Medallion Artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `drawable/qaz_icon_home.png` | QAZ Semantic App Icon (`home`) | Original QAZ Medallion Artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `drawable/qaz_icon_learning.png` | QAZ Semantic App Icon (`learning`) | Original QAZ Medallion Artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `drawable/qaz_icon_media.png` | QAZ Semantic App Icon (`media`) | Original QAZ Medallion Artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `drawable/qaz_icon_network.png` | QAZ Semantic App Icon (`network`) | Original QAZ Medallion Artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `drawable/qaz_icon_power.png` | QAZ Semantic App Icon (`power`) | Original QAZ Medallion Artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `drawable/qaz_icon_rescue.png` | QAZ Semantic App Icon (`rescue`) | Original QAZ Medallion Artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `drawable/qaz_icon_settings.png` | QAZ Semantic App Icon (`settings`) | Original QAZ Medallion Artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `drawable/qaz_icon_storage.png` | QAZ Semantic App Icon (`storage`) | Original QAZ Medallion Artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `drawable/qaz_icon_system.png` | QAZ Semantic App Icon (`system`) | Original QAZ Medallion Artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `drawable/qaz_icon_terminal.png` | QAZ Semantic App Icon (`terminal`) | Original QAZ Medallion Artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `drawable/qaz_icon_updates.png` | QAZ Semantic App Icon (`updates`) | Original QAZ Medallion Artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `drawable/qaz_launcher_foreground.png` | QAZ Crest Foreground Emblem | Original QAZ Artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `drawable-nodpi/img_companion_neural_core.jpg` | Companion Neural Core Badge | Original QAZ Generated Artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `drawable-nodpi/img_terminal_cyberdeck_banner.jpg` | Terminal Cyberdeck Header Art | Original QAZ Generated Artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `drawable-nodpi/qaz_companion_avatar.webp` | QAZ Floating Mascot / Companion Portrait | Original QAZ Generated Artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `drawable-nodpi/qaz_wallpaper_classic.webp` | Wallpaper (`classic`) | Original QAZ Generated Wallpaper (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `drawable-nodpi/qaz_wallpaper_midnight.webp` | Wallpaper (`midnight`) | Original QAZ Generated Wallpaper (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `drawable-nodpi/qaz_wallpaper_neon_cat.webp` | Wallpaper (`neon_cat`) | Original QAZ Generated Wallpaper (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `drawable-nodpi/qaz_wallpaper_neon_fuji.webp` | Wallpaper (`neon_fuji`) | Original QAZ Generated Wallpaper (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `drawable-nodpi/stitchreaper_os_logo.webp` | StitchReaper OS Boot Crest | Original QAZ Generated Artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `mipmap-anydpi-v26/ic_launcher.xml` | Adaptive Launcher Manifest XML | Original QAZ XML (`QAZ Project`) | Project-owned original code | None | Bundled in APK |
| `mipmap-anydpi-v26/ic_launcher_round.xml` | Adaptive Round Launcher Manifest XML | Original QAZ XML (`QAZ Project`) | Project-owned original code | None | Bundled in APK |
| `mipmap-mdpi/ic_launcher.png` | Launcher Icon (`mdpi`) | Original QAZ Artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `mipmap-mdpi/ic_launcher_round.png` | Round Launcher Icon (`mdpi`) | Original QAZ Artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `mipmap-hdpi/ic_launcher.png` | Launcher Icon (`hdpi`) | Original QAZ Artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `mipmap-hdpi/ic_launcher_round.png` | Round Launcher Icon (`hdpi`) | Original QAZ Artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `mipmap-xhdpi/ic_launcher.png` | Launcher Icon (`xhdpi`) | Original QAZ Artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `mipmap-xhdpi/ic_launcher_round.png` | Round Launcher Icon (`xhdpi`) | Original QAZ Artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `mipmap-xxhdpi/ic_launcher.png` | Launcher Icon (`xxhdpi`) | Original QAZ Artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `mipmap-xxhdpi/ic_launcher_round.png` | Round Launcher Icon (`xxhdpi`) | Original QAZ Artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `mipmap-xxxhdpi/ic_launcher.png` | Launcher Icon (`xxxhdpi`) | Original QAZ Artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `mipmap-xxxhdpi/ic_launcher_round.png` | Round Launcher Icon (`xxxhdpi`) | Original QAZ Artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `font/fira_code.ttf` | Bundled Monospace Font (`Fira Code`) | Nikita Prokopov (Google Fonts) | SIL Open Font License 1.1 (`OFL-1.1`) | `THIRD_PARTY_NOTICES.md` | Bundled in APK |
| `font/inter.ttf` | Bundled Sans-Serif Font (`Inter`) | Rasmus Andersson (Google Fonts) | SIL Open Font License 1.1 (`OFL-1.1`) | `THIRD_PARTY_NOTICES.md` | Bundled in APK |
| `font/jetbrains_mono.ttf` | Bundled Monospace Font (`JetBrains Mono`) | JetBrains s.r.o. (Google Fonts) | SIL Open Font License 1.1 (`OFL-1.1`) | `THIRD_PARTY_NOTICES.md` | Bundled in APK |
| `font/roboto_mono.ttf` | Bundled Monospace Font (`Roboto Mono`) | Christian Robertson (Google Fonts) | Apache License 2.0 (`Apache-2.0`) | `THIRD_PARTY_NOTICES.md` | Bundled in APK |
| `font/source_code_pro.ttf` | Bundled Monospace Font (`Source Code Pro`) | Paul D. Hunt / Adobe (Google Fonts) | SIL Open Font License 1.1 (`OFL-1.1`) | `THIRD_PARTY_NOTICES.md` | Bundled in APK |
| `font/space_grotesk.ttf` | Bundled Display Font (`Space Grotesk`) | Florian Karsten (Google Fonts) | SIL Open Font License 1.1 (`OFL-1.1`) | `THIRD_PARTY_NOTICES.md` | Bundled in APK |
| `font/ubuntu_mono.ttf` | Bundled Monospace Font (`Ubuntu Mono`) | Dalton Maag / Canonical (Google Fonts) | Ubuntu Font Licence 1.0 (`UFL-1.0`) | `THIRD_PARTY_NOTICES.md` | Bundled in APK |
| `drawable/img_rootless_sword_arena_1797457533991.jpg` | Rootless Sword Spire RPG Battle Stage Backdrop | Generated original QAZ GEMSTONE asset | Project-owned original artwork | None | Bundled in APK |
| `drawable/img_qaz_store_banner_1797457535264.jpg` | QAZ Store Holographic Bazaar Hero Banner | Generated original QAZ GEMSTONE asset | Project-owned original artwork | None | Bundled in APK |
| `drawable/img_qaz_academy_banner_1797457534305.jpg` | QAZ Academy Observatory Library Hero Banner | Generated original QAZ GEMSTONE asset | Project-owned original artwork | None | Bundled in APK |
| `drawable/img_qaz_math_banner_1797457536207.jpg` | QAZ Math Engine Fractal Lab Hero Banner | Generated original QAZ GEMSTONE asset | Project-owned original artwork | None | Bundled in APK |
| `drawable/img_vera_bishop_sanctuary_1797457534971.jpg` | Vera Bishop Botanical Conservatory & Möbius Sanctuary Banner | Generated original QAZ GEMSTONE asset | Project-owned original artwork | None | Bundled in APK |
| `drawable/img_qaz_store_coin.png` | QAZ Store Procedural Holographic Coin Icon (`scripts/generate_qaz_coin_icon.py`) | Project-owned Python generator (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `drawable/img_rootless_sword_coin.png` | Rootless Sword Procedural Holographic Coin Icon (`scripts/generate_qaz_coin_icon.py`) | Project-owned Python generator (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `drawable-nodpi/img_avatar_anime_eyes_chart.jpg` | QAZ & Vera Virtual Anime Avatar 168-Eye Reference Sheet (`14x12`) | Owner-supplied original QAZ / Vera artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `drawable-nodpi/img_stitchreaper_anim_9frames.webp` | StitchReaper OS 9-Frame Animated Terminal Palette Board (`3x3`, `4.0s` loop) | Owner-supplied original StitchReaper OS artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `drawable-nodpi/img_stitchreaper_terminal_welcome.webp` | StitchReaper OS Terminal Neofetch Welcome Palette Board | Owner-supplied original StitchReaper OS artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `drawable-nodpi/img_stitchreaper_uefi_violet.webp` | StitchReaper OS UEFI v1.0.0 Violet Reaper Palette Board | Owner-supplied original StitchReaper OS artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `drawable-nodpi/img_stitchreaper_bios_cobalt.webp` | StitchReaper OS BIOS v0.3.0 Cobalt Firmware Palette Board | Owner-supplied original StitchReaper OS artwork (`QAZ Project`) | Project-owned original artwork | None | Bundled in APK |
| `drawable-nodpi/brand_qaz_studio_records_crest.png` | Official QAZ Studio Records Inc. Brand Crest | Owner-supplied official QAZ Studio Records Inc. brand sheet (`StitchReaper___QAZ_logos_4daa7800.jpg`) | Project-owned original artwork | None | Bundled in APK |
| `drawable-nodpi/brand_stitchreaper_crest.png` | Official StitchReaper Brand Crest | Owner-supplied official StitchReaper brand sheet (`StitchReaper___QAZ_logos_4daa7800.jpg`) | Project-owned original artwork | None | Bundled in APK |

---

## 3. Procedural Audio, 4K Icon Atlas Pack & Starter Model Catalog Provenance (`116`, `Q14.011`)

| Component | Source / Creator | License | Attribution Location | Distribution Mode |
|---|---|---|---|---|
| Procedural UI Audio & Synth Tracks (`QazSoundManager`, `QazMediaEngine`) | Pure Kotlin procedural PCM synthesis (`AudioTrack`, zero external audio files) | Project-owned original code | None | Compiled in APK |
| `assets/icon_atlas/01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45.png` (`3840x1600`, 45 entries) | Original QAZ 4K Ultra-Wide Atlas (`QAZ Project`, SHA-256 `80708c79...`) | Project-owned original artwork | None | Bundled in APK assets |
| `assets/icon_atlas/02_QAZ_CLASSIC_RETRO_FANTASY_GEARPUNK_25.png` (`3840x1600`, 25 entries) | Original QAZ 4K Ultra-Wide Atlas (`QAZ Project`, SHA-256 `54280741...`) | Project-owned original artwork | None | Bundled in APK assets |
| `assets/icon_atlas/03_QAZ_MODERN_NEON_GLASS_30.png` (`3840x1600`, 30 entries) | Original QAZ 4K Ultra-Wide Atlas (`QAZ Project`, SHA-256 `6c74c41d...`) | Project-owned original artwork | None | Bundled in APK assets |
| `assets/icon_atlas/04_QAZ_MASCOT_EXPRESSIONS_25.png` (`3840x1600`, 25 entries) | Original QAZ 4K Ultra-Wide Atlas (`QAZ Project`, SHA-256 `19350ee3...`) | Project-owned original artwork | None | Bundled in APK assets |
| `assets/icon_atlas/05_QAZ_MASCOT_STYLE_VARIANTS_25.png` (`3840x1600`, 25 entries) | Original QAZ 4K Ultra-Wide Atlas (`QAZ Project`, SHA-256 `08c02e72...`) | Project-owned original artwork | None | Bundled in APK assets |
| `assets/icon_atlas/06_QAZ_BUBBLE_SHIP_TRANSFORMATIONS_20.png` (`3840x1600`, 20 entries) | Original QAZ 4K Ultra-Wide Atlas (`QAZ Project`, SHA-256 `1f629dae...`) | Project-owned original artwork | None | Bundled in APK assets |
| `assets/icon_atlas/07_QAZ_LASER_BLAST_IMPACT_EFFECTS_20.png` (`3840x1600`, 20 entries) | Original QAZ 4K Ultra-Wide Atlas (`QAZ Project`, SHA-256 `f083b100...`) | Project-owned original artwork | None | Bundled in APK assets |
| `assets/icon_atlas/ICON_ATLAS_MANIFEST.json` & `ICON_LABEL_AND_CROP_INDEX.csv` (190 entries) | Original QAZ Atlas Manifest & Crop Coordinate Index (`QAZ Project`) | Project-owned original metadata | None | Bundled in APK assets |
| Starter Model Catalog (`qaz_starter_model_catalog.json`) | Metadata references to `HuggingFaceTB/SmolLM2-360M-Instruct-GGUF` (Apache-2.0), `tensorblock/TinyLlama-1.1B-Chat-v1.0-GGUF` (Apache-2.0), `microsoft/Phi-3-mini-4k-instruct-gguf` (MIT) | Apache-2.0 / MIT | `THIRD_PARTY_NOTICES.md` & in-app AI Model Foundry card | **Zero model weights bundled in APK**; opt-in user download only |

---

## 4. Pre-Release Name & Mark Clearance Log (`118`)

- **Reviewed Marks:** `QAZ`, `QAZ GEMSTONE`, `QAZ Desktop Mode`, `QAZ Orb Folders`, `Nebula Orb Launcher`, `QAZ Workspace Bar`, `QAZ Media Hub`, `SkullGems`, `QAZ Glass Medallion Pack`, `Neon Outline Glyph Pack`, `Rescue Utility Pack`.
- **Internal Reference Separation:** All third-party reference terms used during initial planning (`PS Vita`, `Winamp`, `VLC`, `Windows-style`) have been removed from QAZ-owned UI labels and confined to factual compatibility or historical planning notes (`docs/QAZ_TERMINOLOGY_REGISTRY.md`).
- **Clearance Status & Legal Disclaimer (`118`):** Preliminary internal naming hygiene and asset provenance verification completed for engineering handoff (`2026-12-05`). Formal USPTO federal/state/common-law trademark clearance and trade-dress review by qualified legal counsel remains required prior to commercial or public store distribution; **no claim of guaranteed legal safety is made by this engineering register**.
