# Intake — `03_LEGACY_UNVERIFIED`, read end to end

**Read:** 2026-10-27. **Folder:** `03_LEGACY_UNVERIFIED`
(`15ENus4HOtfD4EWxPWWGQJdqOW6Mo0GY2`), inside `08_VERA_BISHOP`
(`1k0yG6e8x0dD7xm1hmCAXMybOfhb5imDP`). **Owner account:** `googledrive_tarau-torous`.

The bucket holds **33 top-level entries**: 27 folders and 6 loose files. The
earlier consolidation pass named it but deliberately did not classify it one
folder at a time (`catalog/VERA_BISHOP_CONSOLIDATION.md` §0 and §5). This pass
does that: every entry was listed, the documents and code samples were opened,
and the empty scaffolding was proved empty by size or by child listing.

Nothing in Drive was moved, renamed, trashed or edited. No file was hashed, so
"duplicate" below means same name and same byte size, never "verified
identical".

---

## 1. The result in one table

| Entry | What it actually is | Decision |
|---|---|---|
| `01_core_engine/` | The 2026 predecessor core: 23 files and a `contracts/` subfolder (brain, memory, personality, thought lattice, subconscious loop, regions, tokenizer, file learner, self-image, observation) | **One module integrated** (`avatar_self_image`), the rest already superseded |
| `02_shell_terminal/` | A Kotlin/Chaquopy Android terminal, one small Grok workspace sample, and two third-party terminal emulators | Not Vera; Android/shell route stays a user decision |
| `03_game_world/` | NetHeartz RPG content: character dumps, 300+ story titles, classes, encounters, minigames | A different product; archived, not merged |
| `04_art_assets/` | `skribli_lerk_pet`: an SVG mood pet, its app zip and save file | A separate pet project; art reference only |
| `05_docs_planning/` | Four real documents: review log, lineage notes, mind build plan, v4.7 changelog | **Copied into `catalog/legacy/`** |
| `06_reference_legacy/` | The 2023 origin: world builder, module manager, master vision PDFs, raw chat exports | Historical reference; no code imported |
| 21 folders of the 2023 scaffold | An auto-generated **Quantum Image Processing Project** skeleton, not Vera | Environment only; archived |
| `vera/` (inside the scaffold) | ~30 raw ChatGPT exports from 2023-10-14 | Reference only; three of them are already in `intake/vera_files/` |
| `venv/`, `logs/`, `backup/`, `assets/` | Environment / run output / unknown 2023 leftovers | Never publish an environment |

**Net:** one new native module, four preserved documents, and a written reason
for every entry that was not imported.

---

## 2. What was actually integrated

### 2.1 The self-image spec (code)

The only module in the bucket with no live equivalent was
`01_core_engine/core/avatar_self_image.py` (4,645 B). It derived a mood palette
and an appearance description, but it hardcoded her biography and read `mood`
off a mock object. That ownership is wrong for this tree, where only the root
may state identity.

`vera_bishop/branches/expression/self_image.py` is the native rewrite:

* the biography comes from `root.identity` (`IDENTITY.appearance`, `voice`,
  `favourite_animal`), not from a copy;
* the mood comes from `branches.affect.personality`, using the nine-mood palette
  set (seven hex values recovered from the original; `content` and `alarmed`
  are new because the live model has moods the mock did not);
* it is deterministic, has no clock and no state;
* it states what it is: a structured description, **not rendered artwork**. The
  original's procedural SVG preview is deliberately not ported — the renderer
  owns drawing, and a wrong preview is worse than an honest spec.

Wiring, all through the real tick:

| Surface | Where | What appears |
|---|---|---|
| Renderer frame | `branches/expression/avatar.py` → `protocol_message()` | `"self_image"` beside `bones` and `face`; the mood arrives via `update_affect(..., mood=...)` from `trunk/loop.py` |
| Tick report | `trunk/loop.py` → `TickReport.mobius["self_image"]` | mood, palette, appearance, motif |
| State | `VeraLoop.state()["self_image"]` | the full spec |
| Manifest | `root/manifest.py` | `branches.expression.self_image` is a verified node |
| Package surface | `vera_bishop/__init__.py` | `MOOD_PALETTES`, `self_image_spec` |

Tests: `vera_bishop/tests/test_self_image.py`, **10 tests** — palette
completeness and hex validity, root-ownership of the biography, mood→palette
difference, neutral fallback, determinism, and a loop test asserting the frame,
the tick report and `state()` all carry the same spec for the same mood.

The renderer reads it now. `vera_bridge.gd` applies the palette as a 45% tint on
the room's existing moonlight (the light is put in the `vera_palette_light` group
by `main.gd`), falls back to the same neutral values as Python when the field is
missing, and reports what it applied through `describe()`. Godot 4.3 was installed
in the workspace and the real scene ran headless against her loop: **exit 0**,
220 frames, 166 replies and arrivals, 5 poses, 2.11 units moved, chest swing
2.6°, jaw swing 7.7°, and the scene reported mood `content`, primary `#7FA87F`,
light `#B2C7C5`. The live check now fails if no palette reaches the light or if a
primary is not one of the Python palettes. No rendered frame was inspected —
headless has no display, so materials and shadow appearance remain visually
unverified.

### 2.2 The four documents (provenance)

Copied to `catalog/legacy/` and indexed there, with BOM/CRLF normalised and
nothing else changed:

| Document | Why keep it |
|---|---|
| `VB_PROJECT_SCRIPT_ASSET_REVIEW_LOG.md` (12,849 B) | The 2026-09-18 review of the whole `VBProject`: ten lineages, the 2D/cel-shaded art decision, per-folder notes |
| `LINEAGE_NOTES_Vera_2023_to_2026.md` | Maps the 2023 exports onto today's modules; records what was verified empty |
| `VERA_MIND_SUBSYSTEM_BUILD_PLAN.md` | The eleven-part Thought Lattice plan (performance manager, concept cell, diffusion, regions, finalizer, speech, orchestrator) |
| `CHANGELOG_v4.7_Brain_Expansion.md` | v4.7's own record: production-rule engine and consideration trace |

---

## 3. `01_core_engine/` — the only Vera code in the bucket

23 files and a `contracts/` subfolder (four more files). This is lineage **L3** in the consolidation ledger,
superseded by L4 (Drive merged build) and L5 (the living tree, now canonical).
The repo already carries frozen copies at `v5.2.0/vera_src/engine/` and native
rewrites in the live tree:

| Legacy module | Where its behaviour lives now |
|---|---|
| `thought_lattice.py` (7,332 B) | `branches/cognition/lattice.py`, `thought_lattice_adapter.py` |
| `subconscious_loop.py` (10,040 B) | the tick in `trunk/loop.py`; no background thread, by design |
| `personality.py` (8,255 B), `Vera_personality_v5.py` (28,017 B) | `branches/affect/personality.py` (OCEAN, Plutchik, relationship) |
| `memory.py` (8,917 B), `Vera_memory.py` | `branches/memory/` (working, lifecycle, codex bridge) |
| `brain.py` (10,408 B), `Vera_brain.py` | the loop's ordered assembly, not a single `brain` object |
| `cognitive_regions.py` (5,622 B) | five sense branches + appraisal + attention |
| `tokenizer.py`, `file_learner.py`, `log_setup.py` | no live equivalent; utilities of the old GUI build |
| `contracts/observation.py` (11,234 B) + two test copies | the Observation contract, already tracked at `v5.2.0/vera_src/advanced/observation.py` |
| `avatar_self_image.py` (4,645 B) | **`branches/expression/self_image.py` — new this pass** |

`README_v3.1.md` and `run_vera.py` describe the old build's entry point. The
`Vera_*` prefixed files that duplicate the unprefixed ones (brain, memory,
personality, tokenizer, log setup) and the two `Vera_brain_v5_integration_example.py`
copies are iteration snapshots, not modules. Nothing was copied: the live tree
is the codebase, and the old core is a reference to diff against.

## 4. `02_shell_terminal/` — shell, not Vera

| Entry | Size | What it is |
|---|---|---|
| `VeraTerminal-android-v1.zip` | 36,823 B | Kotlin Android Studio project, native terminal, brain bundled through Chaquopy; its README says it cannot be compiled outside Android Studio |
| `grok-workspaceR_SAMPLE_opened-and-inspected.zip` | 815,135 B | The one Grok export small enough to open: Vite + React + TypeScript shell, the reference for the Kotlin rewrite |
| `konsole-master.zip` | 5,152,310 B | Third-party KDE Konsole source |
| `terminator-master.zip` | 1,333,907 B | Third-party Terminator source |
| `stitchreaperos-boot-concepts.html` | 11 B | A stub, not a page |
| `00_README_shell_terminal.md` | 2,251 B | The folder's own honest note: what is real, what is not, and why the large Grok zips were left alone |

No code imported. The two emulators are other people's work; the originality rule
forbids lifting them, and there is already a shell in `stitchreaperos/`. The
Android route (Kotlin vs loopback client) is still the owner's decision, and this
workspace has no JDK or Android SDK to verify a build — so nothing here is
claimed as compiled.

## 5. `03_game_world/` and `04_art_assets/` — a different product

`03_game_world/` holds the NetHeartz content: four design documents
(character FSM, NPC mood system, requirements, UState stub), a 78,871 B
multi-character dump, a 156,411 B creature/villain roster, a 57,916 B world/NPC
file, 39,920 B of player classes, 48,095 B of blind-hero combat, a 300+ story
title document (20,899 B) and a 30,154 B teacher-archetype PDF. `vera_minigames/`
adds a 6,092 B game entry point, an earlier draft, a companion recruitment
scenario, pygame key mapping, an RPG class document and a 687 B loop stub.

This is game content for the NetHeartz universe, not cognition for the agent.
The live world is `sandbox/world.py` and the Godot scene; merging class dumps
would add a second, competing world model. Archived.

`04_art_assets/` contains only `skribli_lerk_pet/`: `lerk.html` (18,693 B), a
11,926 B app zip, a 154 B save and a 728 B README. Lerk is a mood-driven SVG pet
— good evidence for the 2D/cel-shaded art direction, but it is a web pet, not
her body. The Godot rig is her body. Archived as art reference.

## 6. `06_reference_legacy/` — the 2023 origin

`00_earliest_origin_2023/`: `module_manager.py` (7,352 B), `module_manager.sh`
(7,711 B), the PreVeraSeed chat export (4,409 B) and
`virtual_world_builder_TRUE_ORIGIN_Aug6_2023.py` (37,711 B) — the first world
builder. `01_legacy_drafts_2023_toreview/`: the 2.87 MB master vision PDF, the
2.37 MB class-based teaching-platform/anime-avatar PDF, a 78.7 KB CyberQuest
document, a 30.9 KB SimpleRPG seed, a 29.5 KB **concept-only** security-risk
document, and three raw ChatGPT exports (35,031 / 20,945 / 10,771 B) that
duplicate the `vera/` folder.

These are origin documents. The builder is a Python console/pygame world, not
the Godot scene, so importing it would fork the world; the PDFs are design
history. The security-risk document is explicitly labelled concept-only and is
not revived. Archived.

## 7. The 2023 scaffold — a quantum image project, not Vera

The root `README.md` (1,182 B) says **"Quantum Image Processing Project"**: a
quantum simulator, a quantum image processor and a GUI. That explains the
folder names that never matched Vera.

| Folder / file | Contents | Evidence |
|---|---|---|
| `src/` | `ai_models/`, `ai_training/`, `data_processing/`, `main.py` | the three subfolders are empty; `main.py` is 356 B |
| `tests/` | `test_model.py` | 194 B |
| `scripts/` | three shell scripts | 103 / 66 / 152 B |
| `config/` | `model_config.py`, `hyperparameters.py`, two subfolders | 125 / 126 B; subfolders hold generated config |
| `deployment/` | `deploy_model.py` | 139 B |
| `data/` | six storage folders | all empty |
| `experiments/` | `experiment_1/`, `experiment_2/` | both empty |
| `documentation/` | README, project generator, `bash.py`, `module_manager.sh` | 142 / 4,276 / 1,638 / 7,711 B — a project scaffolder |
| `utils/`, `research/`, `tutorials/`, `demos/`, `docs/design_notes/`, `backup/` | — | empty |
| `neural_network/` | `main.py`, `README.md` | both 0 B (recorded in the lineage notes) |
| `quantum_module/`, `quantum_simulation/` | six `.py` files | all 0 B (recorded in the lineage notes) |
| `venv/` | a Python environment | not source |
| `logs/`, `assets/` | 2023 run output / images | untouched, not opened as code |
| loose `main.py`, `setup.py`, `build_and_run.sh` | entry point, package metadata, launcher | 1,005 / 351 / 118 B |
| `requirements.txt`, `combined_main.py` | — | **0 B, verified empty** |

Nothing here is a missing Vera module. It is an abandoned skeleton, and
importing it would add a second, dead project to the tree.

## 8. `vera/` — the 2023 chat exports

About 30 files dated 2023-10-14 with names like *vera need brains*, *mood gen*,
*vera personality*, *vera bash*, *vera's voice synthesis*, *vera bishop guide
1.1* and *steps I need to take*. They are raw ChatGPT transcript pastes, not
source: the word `python` appears as bare text where a code fence was flattened.
`vera_bash` (35,031 B), `mood_gen` (29,210 B) and `vera_bishop_ai` (13,811 B)
already exist in `intake/vera_files/` and were judged in
`catalog/INTAKE_2026-10-26_VERA_FILES.md`: several generations of the same
functions pasted end to end, a record of iteration rather than a library.
Reference only; nothing lifted.

---

## 9. What this pass found that was not known

1. **The bucket is not 33 unknowns.** 27 of the 33 entries are one 2023 quantum
   skeleton plus its environment; 6 are the 2026 layers. Only one layer has Vera
   code, and it is the superseded copy the consolidation ledger already named.
2. **The 2023 root README explains the mismatch.** It is a quantum image
   processing project, so `quantum_*`, `neural_network`, `src/ai_*` and the
   config stubs belong to *that* project, not to a lost Vera build.
3. **`playful` is an unreachable mood label.** `Personality._label` tests
   `joy > 0.25 → content` before `joy > 0.25 and anticipation > 0.3 → playful`,
   so the playful branch can never fire. A grid over six emotion dimensions did
   not produce it once (`alarmed 48, annoyed 24, happy 8, content 8,
   affectionate 4, curious 1, neutral 3`). The palette is kept for the fix; the
   ordering bug is **not** fixed in this pass because changing it would change
   her mood labels and is a separate decision.
4. **`self_image` is the one legacy module that had no live equivalent.** The
   rest of the old core is already represented, frozen or rewritten.

## 10. What this pass did not do

* **No hash, no move, no deletion in Drive.** The bucket and its contents are
  exactly where they were.
* **No import of the 2023 scaffold, the game content, the shell zips, the PDFs
  or the third-party emulators.** The reasons are above, per group.
* **No Android/Kotlin work.** `VeraTerminal-android-v1.zip` is real material
  for that route, but the route is a user decision and there is no JDK/SDK here.
* **No rendered frame of `self_image`.** The scene was run headless and the
  applied palette was read back out of the light, but there is no display here,
  so how the tint looks (materials, shadows, skin tone) is not verified.
* **`assets/`, `logs/`, `backup/` and `venv/` were not opened file by file.**
  They are an environment and 2023 run output; listing them is enough to rule on
  them, and nothing in them is imported.

## 11. Reproduce

```bash
python -m unittest vera_bishop.tests.test_self_image -v     # 10 tests, OK
python -m unittest discover -s vera_bishop/tests -t .       # 490 tests, OK, 5 skipped
python -m vera_bishop.tools.recovery_smoke --check          # exit 0
```

The Drive reads used
`GOOGLEDRIVE_FIND_FILE` with `folder_id=15ENus4HOtfD4EWxPWWGQJdqOW6Mo0GY2`
for the top level, then one call per child folder named above. Sizes in this
document are the API's `size` field; a size equality is never called a hash.
