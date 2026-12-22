# QAZ GEMSTONE — Official Terminology & Brand Hygiene Registry (`v17.0`)

**Roadmap Reference:** Phase 7 Addendum Tasks `113`, `114`, `115`, `119`, `120`  
**Enforcement Script:** [`scripts/check_branding_assets.py`](../scripts/check_branding_assets.py) (automated CI & preflight gate)

---

## 1. Purpose & Scope (`113`, `120`)

Internal design notes and historical roadmaps occasionally used familiar third-party platform or application names (for example, *"PS Vita-style bubble layout"*, *"Windows-style taskbar"*, *"Winamp/VLC-like media player"*) solely as explanatory shorthand during planning. Those third-party names are **not** QAZ product names, theme names, logos, feature labels, or claims of affiliation.

Furthermore, **QAZ Desktop Mode** is an **in-app desktop-style workspace rendered inside the Android QAZ application** (`120`). It is not a replacement Android system home launcher and does not, by itself, turn Android into a full Linux kernel desktop. Local shell (`/system/bin/sh` or optional C++20 `libqazpty.so`) and 4-tier logical sandbox capabilities (`L1–L4`) are described truthfully and separately from the visual workspace mode.

---

## 2. Official QAZ Product & Feature Terminology (`113`, `114`)

| Internal / Historical Reference Shorthand (Prohibited in User-Facing UI Labels) | Official QAZ Product Terminology (Required in UI, Accessibility & Docs) | Primary Implementation Module |
|---|---|---|
| “PS Vita-style bubble/folder layout” / “Vita Folder Deck” | **QAZ Orb Folders** / **Nebula Orb Launcher** | `QazVitaFolderBubble.kt`, `DesktopShellScreen.kt` |
| “PS Vita bubble icons” / “PS Vita Holo Coin” | **QAZ Glass Medallion Pack** / **Nebula Glass Medallion Pack** | `QazModels.kt` (`IconPackStyle.VITA_HOLO`), `QazPhase7DesktopModels.kt` |
| “Windows-style bottom taskbar” | **QAZ Workspace Bar** | `QazPhase7DesktopComponents.kt` (`QazWorkspaceBar`), `LinuxDesktopModeLayout.kt` |
| “VLC-like built-in media player” / “VLC Studio” | **QAZ Media Hub** / **QAZ Media Player** / **QAZ Media Studio** | `MediaPlayerScreen.kt`, `QazModels.kt` (`SkullGemsSkin.VLC_DARK`) |
| “Winamp Classic” skin label | **QAZ Amber Classic** (in **SkullGems Media Player**) | `QazModels.kt` (`SkullGemsSkin.WINAMP_AMBER`) |
| “Linux desktop-style mode” | **QAZ Desktop Mode** (in-app desktop workspace inside Android) | `QazModels.kt` (`UiLayoutMode.LINUX_DESKTOP`), `QazPhase7DesktopModels.kt` |
| “Android portrait mode” | **Mobile Mode (Touch-First)** | `QazModels.kt` (`UiLayoutMode.ANDROID_PORTRAIT`), `AndroidPortraitModeLayout.kt` |
| “Floating QAZ avatar / slingshot” | **QAZ Floating Mascot** (in-app constrained widget; sole Mobile Mode movable exception) | `QazInteractiveBubbleArena.kt`, `QazPhase7DesktopModels.kt` (`QazFloatingMascotController`) |

---

## 3. Official Desktop Compositions & Independent Icon Packs (`132–136`)

### 3.1 Desktop Composition Presets (`QazDesktopLayoutPreset` — Select One at a Time)
1. **Neon Canvas (`NEON_CANVAS`)**: Open wallpaper canvas, thin neon-outline circular glyphs default, compact collapsible left shortcut rail, single bottom **QAZ Workspace Bar**, right status panel hidden by default.
2. **Glass Medallion (`GLASS_MEDALLION`)**: Glossy dimensional coin/orb badges default, stronger left category rail, single bottom **QAZ Workspace Bar**, optional theme-preview card.
3. **Rescue Status (`RESCUE_STATUS`)**: Larger icon grid on the left, prominent QAZ wallpaper space, collapsible right-side device status & rescue-tools panel visible by default, single bottom **QAZ Workspace Bar**.

### 3.2 Official QAZ Icon Packs (`QazIconPackId` — Independent of Layout Preset)
1. **QAZ Neon Outline Glyph Pack (`NEON_OUTLINE_GLYPH`)**: High-contrast line pictograms inside circular cyan/magenta neon rings.
2. **QAZ Glass Medallion Pack / Nebula Glass Medallion Pack (`NEBULA_GLASS_MEDALLION`)**: Original QAZ convex glass/metal coin badges with controlled specular reflections.
3. **QAZ Rescue Utility Pack (`RESCUE_UTILITY`)**: Function-first high-contrast utility symbols with semantic color coding and monochrome readability.
4. **QAZ Signature Pack (`QAZ_SIGNATURE`)**: Original QAZ crest, mascot badge, and core brand identity marks.

### 3.3 Visual Reference Board Provenance & Duplicate Check (`118`)
- Reference artwork files `1001048803.png` (Preset A / Neon Canvas), `1001048804.png` (Preset B / Glass Medallion), and `1001048806.png` (Preset C / Rescue Status) are treated solely as layout and art-direction reference mockups.
- Duplicate check: `1001048805.png` is byte-identical to `1001048804.png`; it does not represent a fourth desktop layout preset.

---

## 4. Factual Compatibility & Open-Source Notice Allowlist (`115`, `119`)

Renaming QAZ-owned UI labels never removes required third-party open-source notices or factual compatibility attributions. The following factual references are explicitly allowlisted in [`THIRD_PARTY_NOTICES.md`](../THIRD_PARTY_NOTICES.md), [`docs/QAZ_GEMSTONE_STARTER_MODEL_CATALOG.json`](./QAZ_GEMSTONE_STARTER_MODEL_CATALOG.json), and developer documentation:

- **`ggml-org/llama.cpp` & `ggml`** (MIT License) — C/C++ GGUF inference engine target (`libqazllama.so`).
- **`HuggingFaceTB/SmolLM2-360M-Instruct-GGUF`** (Apache-2.0) — Starter model catalog option 1.
- **`tensorblock/TinyLlama-1.1B-Chat-v1.0-GGUF`** / **`TinyLlama/TinyLlama-1.1B-Chat-v1.0`** (Apache-2.0, community quantization by TensorBlock) — Starter model catalog option 2.
- **`microsoft/Phi-3-mini-4k-instruct-gguf`** (MIT License) — Starter model catalog option 3.
- **Google Fonts (`JetBrains Mono`, `Space Grotesk`, `Rajdhani`)** (OFL-1.1) — Bundled local `.ttf` typography in `app/src/main/res/font/`.
- **Android Jetpack, Kotlin, Coroutines, Room, DataStore, Material 3** (Apache-2.0).
