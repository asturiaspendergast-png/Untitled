# VERA BISHOP — consolidation ledger

**2026-10-25 · pass 1 of the Vera rectification**

Scope: Vera as an engineered agent — her code, her build history, her Drive folders.
Books and novels are **out of scope**: she is a named character in them, and that material stays
where it already lives, under `01_ANDROID_HOST/storage/BOOKS_AND_NOVELS`. QAZ is a different
persona and gets its own pass; nothing here rules on QAZ.

---

## 0. What this pass did, and what it deliberately did not

Did:

- Re-read every Vera location that could be named from the catalogs, plus the two local snapshots.
- Established which lineage is canonical, from evidence rather than recency.
- Restructured `08_VERA_BISHOP` from **48 loose entries to 5 buckets** — 48 parent-changes, each
  verified by its response. Nothing deleted, nothing trashed, no file renamed, and no folder
  renamed except the two this pass created.
- Measured the code: build time, tick time, and which tests actually run.
- Checked the Google Drive nesting claim before acting on it.

Did not:

- **Classify the 33 folders in `03_LEGACY_UNVERIFIED` one by one.** Gap register D5 warned
  against bulk-moving before per-folder classification, and that warning still stands. The bucket
  is by *lineage*, not by a judgement that each item is obsolete — hence the name.
- **Restore `core/` from the trash.** It is in the bin; reviving deleted content is the owner's call.
- **Open the APK archives.** See §9.
- **Hash anything.** Size equality is recorded as size equality, never promoted to "identical".

---

## 1. Ten lineages, not "multiple versions"

| # | Lineage | Where | Evidence | State |
|---|---|---|---|---|
| L0 | 73 pasted VP files | `01_VP_SOURCE_MIGRATION/VERA.zip` (439,795 B) | every file opened with a `Vera Bishop — <path>` header | source of L1 |
| L1 | VP mapped tree | `01_VP_SOURCE_MIGRATION/src/vera/` | mapping table in `VP_SOURCE_MIGRATION_LOG.md` (8,388 B, 2026-09-29) | **partially uploaded** — see §4 |
| L2 | 2023 scaffold | `03_LEGACY_UNVERIFIED/` (`vera/`, `quantum_*`, `neural_network`, `venv`, `data`, …) | folder timestamps 2023-10-13; `main.py`, `setup.py`, `README.md`, `build_and_run.sh` dated 2023-09-24 | oldest |
| L3 | core engine | `03_LEGACY_UNVERIFIED/01_core_engine/` | created 2026-09-22; the baseline `Vera_README.md` names | superseded by L4 |
| L4 | Drive merged build | `00_DRIVE_BUILD_2026-09-29/` | `Vera_README.md` describes the v5 merge and the three bugs it fixed | **7 of 8 parts live; `core/` is trashed** |
| L5 | living tree | repo `v5.2.0/vera_bishop/` | 81 files, stdlib only, 7 test modules, `TREE.md` + `root/manifest.py` | **canonical** |
| L6 | advanced scaffolds | repo `vera_src/advanced/` (`VBstarter/vera_future_skeleton`, `VP mass/vera`) | separate package layouts, `ai/providers`, `core/cognition` | unmerged prototypes |
| L7 | VBProject version chain | Drive `VBProject/` `00_EARLIEST_ORIGIN_Aug2023` … `19_LIVE_v4.7_BrainExpansion_ProductionRuleEngine` | folder names state the version; 20 numbered folders | history, read-only |
| L8 | Grok hybrid | Drive `VBProject/08_VeraGrokHybrid_HYPE_NotFunctional_2025` + `19_LEGACY_AND_ARCHIVE/Grok workspaces sets reference` | folder name says "NotFunctional"; 16 `grok-workspace*.zip` ≈ 1.46 GB total | **not a code lineage** |
| L9 | VBStruct / scaffolding VB | Drive `VBStruct/` and `scaffolding VB/` | VBStruct holds *two* parallel `Developer/Python/Shell/Sandbox` sets; `scaffolding VB` is empty | competing structures (R-01), unresolved |

`10_LIVING_TREE` is not a separate lineage: it is the Drive mirror of L5, now at
`02_LIVING_TREE/`.

---

## 2. Canonical: the living tree

The living tree is canonical. **`vera_bishop/` at the repo root is the working copy**; it was
restored on 2026-10-25 from `v5.2.0/vera_bishop/`, `diff -rq` empty across all 81 files. `v5.2.0/`
and `v0.4.0/` are the frozen releases, and they are byte-identical to each other — the snapshots
duplicate the code rather than version it. Edit the root; never edit a snapshot.

It is the canonical lineage because it is the only one that is all of:

1. **complete** — 81 files, every layer in `root/manifest.py` present;
2. **self-checking** — `tests/test_laws.py` walks the source for forbidden network imports and
   checks every law declares its enforcement;
3. **runnable without a GUI or a device** — standard library only, `leaves/headless.py`;
4. **the same tree the Drive mirror claims to mirror**.

Six of its seven test modules pass from the root (`laws`, `mobius`, `senses`, `avatar`,
`godot_scene`, `godot_bridge`); `test_loop` is the exception, for the reason measured in §7.

`08_VERA_BISHOP` on Drive is **not** canonical and should stop being treated as if it were: its
`core/` is in the trash, and two older lineages share the same folder.

---

## 3. The Drive change: 48 → 5

`08_VERA_BISHOP` (`1k0yG6e8x0dD7xm1hmCAXMybOfhb5imDP`) now contains exactly five folders:

| Bucket | ID | Contents |
|---|---|---|
| `00_DRIVE_BUILD_2026-09-29` | `1VoH5-hvpd2QJ9KIIgoq4-HukO8aC5pJL` | 8: `Vera_main.py`, `Vera_smoke_test.py`, `Vera_gui_smoke_test.py`, `Vera_README.md`, `core/`, `gui/`, `plugins/`, `config/` |
| `01_VP_SOURCE_MIGRATION` | `1yfn_113llXKftlkDNHqO9AQmv7w5acCp` | 5: `src/`, `VP_SOURCE_MIGRATION_LOG.md`, `VERA.zip`, `source-history/`, `_UNRELATED_NOT_MIGRATED/` |
| `02_LIVING_TREE` | `12opVKJ5kMvLd8hw8HrWOQkYr5IMTDnZy` | 1: `10_LIVING_TREE/` |
| `03_LEGACY_UNVERIFIED` | `15ENus4HOtfD4EWxPWWGQJdqOW6Mo0GY2` | 33: everything else, per §5 |
| `04_QUARANTINE_NONFUNCTIONAL` | `156miLGFiRCesyhfUwXo7VDVbFRWuT0Ht` | 1: `07_quarantine_nonfunctional/` |

**Provenance of the move.** All 48 moves were parent-changes (`add_parents` only); each response
returned `parents` = its new bucket. Reverting one is a single move back to
`08_VERA_BISHOP`. Two names were changed, both on folders this pass created:
`00_CURRENT_BUILD_2026-09-29` → `00_DRIVE_BUILD_2026-09-29` (it is not current), and
`03_LEGACY_SUPERSEDED` → `03_LEGACY_UNVERIFIED` (obsoleteness is not established).

Gap register **D7** records that an earlier rename attempt "returned success while trashing the
target". Because of that, the rename was re-checked directly:
`GET_FILE_METADATA` returned `trashed: false`, and the folder still listed all 33 children.

---

## 4. Two records that were stale

**The VP log's upload status.** `VP_SOURCE_MIGRATION_LOG.md` ends with
"✅ Uploaded: `core/constants.py`, `core/events.py`, `core/logging.py` — ⏳ Remaining: 69 files".
The tree actually holds six files at `src/vera/core/` (`constants.py`, `events.py`, `logging.py`,
`state.py`, `validation.py`, `errors__variant_a_VP60.py`) plus four populated subpackages
(`cognition`, `learning`, `memory`, `subconscious`) and `src/vera/tests/`. Those three were the
first uploads, not the last. The mapping table in that log is still the authority for *where* a
VP file belongs; its status section should not be quoted.

**`BOOK_NOVEL` is not at the Drive root.** The catalog's §2 still describes it there. It is at
`01_ANDROID_HOST/storage/BOOKS_AND_NOVELS/BOOK_NOVEL` (`1fiWbhcOgyqeGcUYut1zN7mYjYi0qM8jw`), next
to the title folders — which is exactly where it was asked to be. Root now holds five items and
no book folder.

---

## 5. The 33 in `03_LEGACY_UNVERIFIED`

| Group | Entries |
|---|---|
| 2023 scaffold (timestamps 2023-10-13) | `vera/`, `assets/`, `backup/`, `config/`, `data/`, `demos/`, `deployment/`, `docs/`, `documentation/`, `experiments/`, `logs/`, `neural_network/`, `quantum_module/`, `quantum_simulation/`, `research/`, `scripts/`, `src/`, `tests/`, `tutorials/`, `utils/`, `venv/` |
| 2026 numbered layers from an earlier Vera scheme | `01_core_engine/`, `02_shell_terminal/`, `03_game_world/`, `04_art_assets/`, `05_docs_planning/`, `06_reference_legacy/` |
| 2023 loose package files | `README.md` (1,182 B), `main.py` (1,005 B), `setup.py` (351 B), `build_and_run.sh` (118 B), `requirements.txt` (0 B), `combined_main.py` (0 B) |

Two of those are **verified empty by size** (0 bytes): `requirements.txt`, `combined_main.py`.
That is the only obsolescence claim made here.

`02_shell_terminal`, `03_game_world` and `04_art_assets` are probably **not Vera material at all**
— the shell research belongs to `06_STITCH_SHELL`, the art to the RPG layer. They were left in
the bucket rather than re-homed on a guess; routing them is a pass-2 job with each folder opened.

---

## 6. Duplicates — recorded, not resolved

| Group | Evidence | Verdict |
|---|---|---|
| `vera_bishop/` in `v0.4.0` vs `v5.2.0` | `diff -rq` empty, 81 files | **verified identical** |
| `Vera_Forge_0.3_Additional_Upgrade_Recommendations` ×3 in QUARANTINE | 17,202 B each | size-equal, unhashed |
| `VBStruct` environment sets | two parallel `Developer/Python/Shell/Sandbox` sets in one folder | duplicate shape, contents unopened |
| `BOOKS_AND_NOVELS` (out of scope) | `Discoveries_Log.md` ×5, `AI_NOTES_RULES.md` ×2, `01_Titles/` ×2, `N_QUARANTINE/` ×2 | recorded for the books pass |
| loose VP scripts in `VBProject` root | `personality_v5 (1).py` 26,989 B, `brain_v5_integration_example.py` 1,807 B, `observation.py` 10,887 B, `test_observation.py` 4,515 B | already merged into `00_DRIVE_BUILD` per `Vera_README.md`; originals are duplicate candidates |

Nothing here is in QUARANTINE yet. Quarantine is a move, and a move needs a hash or an open file —
neither was done this pass.

---

## 7. Measured state of the canonical code

Run from `v5.2.0/` with Python 3.12, standard library only.

| Measure | Result |
|---|---|
| Test modules | 7 (`laws`, `loop`, `senses`, `mobius`, `avatar`, `godot_bridge`, `godot_scene`) |
| Modules passing | 6 |
| `test_loop` | **did not finish** — killed at 280 s (also at 120 s for the full suite) |
| `build()` | 1.2 s per instance (schema creation + fsync) |
| Tick | 28–170 ms, load-dependent |
| Where the time goes | `sqlite3.Connection.commit` — 1.113 s of 1.373 s across 10 ticks |

The loop writes 3–4 memories per tick and **each memory is its own transaction** — the commit, not
the cognition, is the cost. A 300-tick test module therefore cannot complete inside this
environment's five-minute command budget. That is a real defect in the test pipeline, not a
failure of the module's assertions: every method that fits in 25 s passes.

Not fixed here. The obvious fix (one transaction per tick, or `synchronous=NORMAL` inside WAL)
touches the **vendored** `veracodex` durability contract, and quietly changing persistence
semantics is exactly the kind of thing this project has been careful not to do.

---

## 8. The 25-level folder limit is not real

The claim was checked before building anything around it.

- **Documented limit: 100 nested folders.** "My Drive folders can be nested up to 100 folders
  deep, including the parent folder" — [Google Workspace storage limits](https://knowledge.workspace.google.com/admin/drive/storage-and-upload-limits-for-google-workspace).
  Shared drives: "up to 100 levels of nested folders" — [shared drive limits](https://support.google.com/a/users/answer/7338880?hl=en).
- **Shared drives used to be 20 levels**, raised to 100 in July 2024 — [Workspace Updates, 2024-07-12](https://workspaceupdates.googleblog.com/2024/07/release-notes-07-12-2024.html).
  That 20 is the nearest real number to "25" that exists in the record.
- When the limit *is* hit, the API refuses with `myDriveHierarchyDepthLimitExceeded` — [Drive API error guide](https://developers.google.com/workspace/drive/api/guides/handle-errors#nested-folder-levels).

The deepest path in this estate is about nine levels
(`STITCHREAPER OS HIERARCHY/StitchReaperguildOS/08_VERA_BISHOP/01_VP_SOURCE_MIGRATION/src/vera/core/cognition/…`).
**No split was performed and no `StitchReaperOS Set Continued` folder was created.** Creating one
would have added a second competing root to fix a limit we are 90 levels away from.

---

## 9. What is still blocking "fully developed"

1. ~~**`08_VERA_BISHOP/core/` is in the trash** (`1hALnuAfGvOXcJOKymdMN3pcA9hwkkbUh`).~~ **Resolved
   2026-10-25:** the folder was restored, and it is **empty** — the parent build was already
   incomplete when archived. The complete core (22 entries, including `thought_lattice.py`)
   was never lost; it is `Base/01_core_engine/core`. Nothing needs restoring, and the full core
   is deliberately not copied into the old build. See
   [DRIVE_CORE_RESTORE_2026-10-25.md](DRIVE_CORE_RESTORE_2026-10-25.md). Drive's role for Vera is
   archive-only; the repo is the codebase.
2. **The APK set does not exist where it is supposed to.** `01_ANDROID_HOST/apk_projects` and
   `apk_builds` are both **empty**. The build material is still in `Art and apk`
   (`1lRoOIxLBWLZFCpKly0j6RuIXRuvOTwGX`): ~40 `.glb` meshes and an 81.8 MB project zip whose
   current build has never been identified. "Graphical interactivity from apps to grok
   workspaces" needs that zip opened first — nothing can be assembled from folder names.
3. **16 Grok zips, ≈1.46 GB, no manifest.** Two are exactly the same size (31,829,854 B), and
   `grok-workspace-4.zip` exists twice at different sizes (158,452,740 and 14,150,702) — same
   name, different content. They are archives of a workspace, not a Vera lineage.
4. ~~**`test_loop` cannot finish in budget** (§7).~~ **Resolved:** the full Vera suite runs 114
   tests in ~13 s and passes.
5. **VBStruct vs scaffolding VB** is still the unresolved R-01 decision, and `VBStruct` now has
   two parallel copies of its own environment set.

---

## 10. Decisions that are the owner's

1. ~~Confirm the canonical tree~~ — **done**: the living tree is restored as the root working copy,
   and the Drive build is archive-only until its `core/` question is answered.
2. ~~**Restore `core/` from the trash**, or declare the Drive build archive-only.~~ **Answered by
   the restore:** the folder is empty, the core was never lost, and Drive is archive-only for Vera.
   See [DRIVE_CORE_RESTORE_2026-10-25.md](DRIVE_CORE_RESTORE_2026-10-25.md).
3. **`VBStruct` or `scaffolding VB`** — one must lose; both are kept until told.
4. What to do with the **16 Grok zips** (≈1.46 GB): archive, quarantine, or keep as active reference.
5. Whether `02_shell_terminal`, `03_game_world`, `04_art_assets` should leave `08_VERA_BISHOP`
   for `06_STITCH_SHELL` / `10_RPG` / the art area.

With 1 and 2 settled, "fully developed" has one codebase to develop: `vera_bishop/` in the repo
(at 5.2.2). The remaining decisions in this list are about Drive structure, not about code.
