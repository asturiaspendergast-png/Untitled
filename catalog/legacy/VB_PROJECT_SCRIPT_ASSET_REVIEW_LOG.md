# VB Project — Script & Asset Review Log
**Date:** 2026-09-18  
**Session Goal:** Pick up previous work, improve art direction (away from blob/blocky 3D toward Genshin-style 2D with 3D illusion / cel-shading), name the hybrid Terminal, review scripts/assets from Google Drive `VBProject` folder, and track progress in artifacts.

---

## 1. Google Drive `VBProject` Overview

Folder ID: `1PxxvYebZMAJHlcYlh_slQXHgMfOLWerW`  
Owner: Vera Bishop  

### Numbered Subfolders (chronological / versioned)
| # | Folder Name | Notes |
|---|-------------|-------|
| 00 | 00_EARLIEST_ORIGIN_Aug2023 | Origins |
| 01 | 01_Vera_Bishop_Core_Engine | Core |
| 02 | 02_NetHeartz_Game_CyberpunkFF | Game (Cyberpunk FF) |
| 03 | 03_NetHeartz_Story_Worldbuilding | Story / lore |
| 04 | 04_Vera_Minigames | Minigames |
| 05 | 05_AI_LLM_Reference_Docs | LLM refs |
| 06 | 06_Legacy_Drafts_2023_ToReview | Legacy |
| 07 | 07_VeraOP_NCA_LegitimateBuild_2026 | NCA build |
| 08 | 08_VeraGrokHybrid_HYPE_NotFunctional_2025 | Hybrid (noted non-functional) |
| 09 | 09_VeraBishopAI_AltMemoryArchitecture | Alt memory |
| 10 | 10_MASTER_ARCHITECTURE_AND_CODE_IMPROVEMENTS_v2 | Architecture v2 |
| 11 | 11_Subconscious_Loop_NCA_ThoughtLattice_v3 | Thought Lattice |
| 12–19 | LIVE_MERGED_v3.1 → v4.7 | Progressive live versions (brain, personality, production rules, 2D mood model, etc.) |
| — | skribli | Recent (2026-09-18): Lerk pet save data + README |

### Key Root Files (recent / relevant)
- `VERA_UPGRADED_COMPLETE_SOURCE.md` — Full source dump of Vera (Markov + personality + memory + file learner). Clean, dependency-light Python.
- `lerk.html` + `LerkApp-1.zip` + `skribli/` — Cute 2D SVG virtual pet (Lerk). Already excellent stylized 2D, mood-driven hues, faces, stats. Perfect foundation for “not blob-blocky”.
- `grok-workspace.zip`, `grok-workspace-3.zip`, `grok-workspace-4.zip` — Workspace packages (large).
- `konsole-master.zip`, `terminator-master.zip` — Source for hybrid Terminal attempt.
- Multiple PDFs: core types, roadmap architecture, script workbook.
- Python modules: `brain_v5_integration_example.py`, `observation.py`, `personality_v5.py`, etc.
- `rebuilt.exp.rar` (very large), various other zips.

**Discovery:** Project is a long-running Vera Bishop AI companion + NetHeartz game universe with progressive LIVE versions focusing on cognitive architecture (mood, personality Big Five/Plutchik, working memory, production rules, NCA/Thought Lattice). Recent addition is Lerk — a lightweight, pure-JS SVG pet that already embodies good stylized 2D.

---

## 2. Art Direction Decision — Move Away from Blob/Blocky 3D

**User feedback:**  
> “I think 3d is great but I dont like blob blocky environments and characters maybe we can do something better 2d with 3d illusion like genshin impact”

**Genshin-style principles to adopt (from user + industry knowledge):**
- Flat textures & solid colors (no heavy pore/leather/brick maps → low VRAM).
- Custom Cel-Shader for fake shadows / hard light bands.
- Baked-in lighting & ambient occlusion into textures (pre-computed, not real-time).
- Clean silhouettes, readable shapes, strong color separation.
- Soft “3D illusion” via careful shading, rim lights, and camera perspective rather than high-poly realism.
- Characters: stylized proportions, expressive faces, anime-inspired but readable at phone scale.

**Current strong asset:**  
`lerk.html` already does this well:
- Pure SVG, CSS variables for hue (mood-driven).
- Soft glow, float animation, cheek blush, antenna glow.
- Face groups switched by mood (curious / excited / content / sleepy / hungry / lonely).
- Zero 3D engine cost — perfect for mobile / web.

**Recommendation for next assets / environments:**
1. Keep Lerk as the pet prototype; evolve it or create companion characters in same SVG + CSS cel-shaded language.
2. For environments (NetHeartz / rooms / overworld): use layered 2D parallax + baked shadow maps + simple gradient skies. Avoid voxel/blob meshes.
3. If any 3D is still desired later: use low-poly + toon shader + baked lightmaps only (Unity/Godot URP/Toon or Three.js with custom cel materials). Priority remains 2D-first.

**Action items logged:**
- [ ] Extract Lerk SVG / CSS into reusable component library.
- [ ] Create style guide sheet: color palette, line weight, shadow bands, mood hues.
- [ ] Prototype one environment background in the same flat + cel language.

---

## 3. Hybrid Terminal Naming & Status

**User note:**  
Workspace 1–4 terminal functionality is *not* a complete hybrid of Konsole + Terminator.  
Mistake: never properly named the hybrid.  
Likes the workspace UI / workflow.  

**Suggested names from user:**
- StitchReaper’s Guild
- Stitch Shell
- Reape in Progress

**Recommended name (strongest):**  
**Stitch Shell**  
(Short, clean, evokes “stitching” Konsole features + Terminator tiling + custom Grok workspace UI. “Reaper” variants feel heavier / darker; “Guild” is more social.)

Alternatives ranked:
1. **Stitch Shell** ← preferred
2. StitchReaper Shell
3. Reaper Shell (or “Reape” as internal codename)

**Current state (from Drive):**
- `konsole-master.zip` = KDE Konsole (C++/Qt, full-featured emulator).
- `terminator-master.zip` = Terminator (Python/GTK, excellent multi-pane tiling).
- Grok workspaces 1–4 contain partial UI/workflow that user likes, but terminal backend is incomplete hybrid.

**Review actions:**
- [x] Downloaded both source zips into `/home/workdir/artifacts/`.
- [ ] Deep dive: identify which features from each were intended to be merged (tabs, splits, profiles, search, etc.).
- [ ] Map existing workspace UI components that already work well.
- [ ] Produce a minimal viable Stitch Shell scaffold that reuses the good workspace chrome + a solid terminal backend (prefer Python/JS for easier iteration over full Konsole rebuild).

---

## 4. Script Review Highlights (Vera Core)

From `VERA_UPGRADED_COMPLETE_SOURCE.md` (partial read, full content available in Drive):

**Strengths:**
- Extremely clean, zero heavy ML deps.
- Clear separation: `VeraBrain`, `VeraMemory`, `Personality`, `FileLearner`, tokenizer.
- Mood system + flavor text + fact extraction + Markov generation + QA reinforcement.
- Autosave, rotating logs, conversation history as JSONL.
- Personality is lexicon-based (easy to expand / hand-tune).

**Opportunities for improvement (logged for later passes):**
- Expand FACT_PATTERNS and sentiment lexicons.
- Add simple working-memory buffer (recent context window) before pure Markov.
- Tie mood more tightly to long-term affection / traits.
- Export a “script workbook” style review of every LIVE_v4.x change so we know what was intentional vs experimental.
- Consider porting the clean core into the same lightweight style as Lerk (browser-friendly) if a web companion is desired.

**Other scripts noted:** `observation.py`, `personality_v5.py`, `brain_v5_integration_example.py`, production-rule engine from v4.7, 2D Mood Model from v4.4 — all candidates for deeper review in future sessions.

---

## 5. Artifacts Created This Session

| Path | Purpose |
|------|---------|
| `/home/workdir/artifacts/review/VB_PROJECT_SCRIPT_ASSET_REVIEW_LOG.md` | This living log |
| `/home/workdir/artifacts/konsole-master.zip` | Source reference |
| `/home/workdir/artifacts/terminator-master.zip` | Source reference |
| `/home/workdir/artifacts/terminals/` | Unzip workspace (ready for deeper inspection) |

---

## 6. Immediate Next Steps (Proposed)

1. **Name confirmation** — Lock “Stitch Shell” (or user’s preferred variant) and update any workspace docs / UI strings.
2. **Art style guide** — Produce a short MD + example SVGs showing the Genshin-inspired cel language for characters & environments.
3. **Lerk evolution** — Decide whether Lerk stays a standalone pet or becomes a companion character inside the larger NetHeartz / Vera world.
4. **Terminal hybrid plan** — Short design doc: which Konsole features + which Terminator features + which workspace UI pieces = Stitch Shell MVP.
5. **Script audit pass 2** — Systematically open LIVE_v4.x folders and produce a changelog table of what each version added.

---

*Log will be appended in future sessions. All discoveries and decisions stay here so we never lose track.*

---

## 7. Cel Shading & SVG Optimization Research (2026-09-18)

Two new dedicated research documents were created:

- **`CEL_SHADING_TECHNIQUES.md`** — Full breakdown of cel/toon shading (quantization, ramps, outlines, face tricks, Genshin-specific features) plus practical application to pure 2D/SVG (our preferred path). Includes code snippets and recommendations for Lerk / characters / environments.

- **`SVG_OPTIMIZATION_GUIDE.md`** — SVGO best practices, production config, ranked techniques, delivery methods (inline vs sprite vs external), performance tips for animated SVGs, and a shipping checklist.

These form the technical foundation for the flat + cel-shaded art direction going forward.

**Key takeaways applied to project:**
- Prefer baked hard-shadow shapes and discrete color bands over real-time lighting.
- Keep Lerk’s pure SVG approach; extend with optional shadow path groups.
- Always run SVGO (keep viewBox, multipass, 2–3 decimal precision) before shipping any new SVG asset.
- Use CSS variables for mood/hue + layered fills for shadows.


---

## 8. Terminal Hybrid — Fully Elaborated (2026-09-18)

**Source:** Grok Workspace 4 (`src/os/StitchReaperOS.tsx`, `shell.ts`, `terminal/*`)

The hybrid is already substantially implemented under the names **StitchReaperOS** / **stitchterm** and is explicitly described in code as “Konsole + Terminator hybrid”.

Key document created:
- `STITCH_SHELL_FULL_SPEC.md` — complete feature mapping, GUI analysis (why Workspace 4 chrome is excellent), missing pieces, architecture, and phased roadmap to fully realized status.

**User preference locked:** Keep and elevate the graphical user interface style from Workspace 4 (refined dark editorial aesthetic, left dock, window frames, boot/login sequence, no neon/emoji spam).


---

## 9. Persistence Design + VERA World Integration (2026-09-18)

Detailed design for terminal session persistence and a deep exploration of the VERA cognitive loop + memory palace + VFS mirroring.

**Canonical document:**
- [`STITCH_SHELL_PERSISTENCE_AND_VERA.md`](./STITCH_SHELL_PERSISTENCE_AND_VERA.md)

Key findings:
- Current `save.ts` only persists game world state (entities, palace, door, affection). Terminal state is ephemeral.
- Full design provided for versioned save of tabs / splits / schemes / history / broadcast / osUser.
- VERA runtime (`diagnose`, `patch`, `rollback`, `veraReply`) + Palace + VFS form a unique “cognitive workstation” that should remain first-class.

All major review documents now cross-link each other.


---

## 10. VERA Cognitive Trace + VFS Spatial Memory (2026-09-18)

Deep exploration of both cognitive layers and how memory is projected into the filesystem.

**Canonical document:**
- [`VERA_COGNITIVE_TRACE_AND_VFS_SPATIAL_MEMORY.md`](./VERA_COGNITIVE_TRACE_AND_VFS_SPATIAL_MEMORY.md)

Key findings:
- Two distinct systems: (A) explicit CognitiveTrace in stitchterm runtime for explainable diagnose/patch, (B) continuous ThoughtLattice + five Cognitive Regions + SubconsciousLoop for background “thinking”.
- Memory Palace (drawers/wings/rooms) is spatially mapped into the VFS so `ls` / `cat` / `diagnose` share the same path language as world objects.
- Observation contract formalizes the immutable input bridge for the longer-horizon platform.
- Searched Drive folders 11, 16 (v4.4), 19 (v4.7), root observation.py, and Workspace 4 sources for all relevant details.


---

## 11. Vera Bishop Journey · ThoughtLattice CA Rules · Production-Rule Explainability (2026-09-18)

Explored full Google Drive landscape (Project Bishop, Project_Vera, LumeSaga, older folders), then returned focus to VBProject as the single source of truth.

**Canonical document:**
- [`VERA_BISHOP_JOURNEY_THOUGHTLATTICE_RULES.md`](./VERA_BISHOP_JOURNEY_THOUGHTLATTICE_RULES.md)

Key findings:
- ThoughtLattice is a deliberate Conway-style cellular automaton (24×24, 8-neighbor Moore, decay 0.92, toroidal) designed for continuous low-power background thought — explicitly not a neural net.
- v4.7 replaced the imperative dispatch chain with a classic production-rule engine that records a full consideration trace for every reply (true XAI).
- Vera Bishop concept is ~3 years old; Project Bishop audit (Sep 2026) confirms the architecture is strong and recommends the same “one source of truth” discipline that the numbered VBProject tree already practices.
- LumeSaga supplies optional narrative seeds for the Imagination region; older Project_Vera is historical.

