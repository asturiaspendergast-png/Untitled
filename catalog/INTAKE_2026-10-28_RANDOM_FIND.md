# Intake — `Random find`, 2026-10-28

**Read:** 2026-10-28 04:57–05:05 UTC. **Source:** `asturiaspendergast@gmail.com`
(`googledrive_tarau-torous`). **Folder:** `Random find`,
`1dzebMHpVAHdhV4jTW_z6BkzFRy4yTkoF` (unchanged id; the second `Random find` is
still in the trash).

The folder gained **61 items**, all with a Drive `modifiedTime` of
2026-10-28T04:31. This note records what was opened, what was judged, what was
adopted, and what was deliberately left alone. Downloads live in
`intake/random_finds_2026-10-28/` (ignored by Git, like the rest of `intake/`);
this note is the durable record.

One item was adopted because it is a newer release of code Vera already runs on.
Everything else is reference material and is named as such below.

---

## 1. Adopted — `Vera_Bishop_Codex_Mobius_0.3.0.zip`

`4ef326391abadb45111fa4a59733181c872dce49d933362acec1da11e4dfc26c`,
121,124 B, 47 files. Standard library only (`requirements.txt` says so; the
imports in the package are `json`, `sqlite3`, `hashlib`, `argparse`, `math`,
`re`, `uuid`, `dataclasses`, `pathlib`, `datetime`, `collections`, `typing`).

This is the same MIT-licensed package already vendored at
`vera_bishop/vendor/veracodex/`, two releases newer than the copy in this tree
(`0.1.0` → `0.3.0`). It adds:

| Module | Lines | What it adds |
|---|---:|---|
| `retrieval.py` | 77 → 180 | `ConceptExpandedRetriever`: curated concept groups, disclosed expansions, original and expanded matches scored separately |
| `evidence_graph.py` | new, 270 | named claims, supporting/contradicting evidence links, explicit status changes with a reason and a prior-state revision |
| `library.py` | new, 783 | 37 typed artifact forms with content policies (`immutable_body`, `append_only`, `sealed`, `versioned`, `revisable`) |
| `explorer.py` | new, 253 | self-contained offline HTML/SVG export of the graph |
| `spellbook.py` | 243 → 405 | declared spells for the new operations, with permissions and mana |
| `cli.py` | 264 → 477 | `evidence`, `lore`, `explore` command groups |

**What the upgrade did not take:** the release's own `ingestion.py` is *older*
than this tree's. It lacks `MAX_DISCOVERY_BYTES`, the chunked reader and the
`version` extensionless name added here for the QAZ corpus. Copying the release
wholesale would have regressed a shipped capability, so the upgrade copied every
module **except** `ingestion.py` and kept the local file. `test_codex_03.py`
fails if a future copy replaces it.

**Verification, actually run:**

```
$ python -m vera_bishop.tools.codex_probe          # exit 0
engine                veracodex 0.3.0 (16 exports, 37 artifact types)
query                 'recall'
  baseline lexical    0 hits []
  concept-expanded    1 hits ['The archive keeps every record; persistence survives a restart.']
  matched original    [] (no shared word)
  matched aliases     ['archive', 'record', 'persistence', 'restart']
  through CodexBridge 1 hits ['The archive keeps every record; persistence survives a restart.']
claim                 'The observatory orbit is stable.'
  evidence linked     support=1 contradiction=1 -> mixed evidence
  status              unresolved (links changed it: no)
  explicit change     unresolved -> contested at revision 2
  blank reason        refused
artifact body edit    refused
  lifecycle           active -> archived
kept reader           discovery cap 64,000,000 B > record cap 1,000,000 B -> True

$ python -m unittest vera_bishop.tests.test_codex_03 -v
Ran 8 tests ... OK

$ # the 0.3.0 package's own tests, run against the vendored copy
test_expanded_features.py  Ran 8 tests  OK
test_library.py            Ran 23 tests OK
test_veracodex.py          Ran 12 tests OK

$ python -m unittest discover -s vera_bishop/tests -t .
Ran 539 tests ... OK (skipped=5)
```

**Wired or exported — stated precisely.** Concept expansion is reached by every
recall, including the tick's, because `MemoryService` constructs it by default;
the probe proves it through `CodexBridge`, which is the port the loop holds. The
evidence graph and the artifact library are exported, tested and probed but
**nothing in the tick calls them yet**. `EvidenceGraph` also does not enforce
memory scopes inside itself (`link_evidence` and `get_claim` take ids, not a
scope), so it is deliberately not exposed to the QAZ persona, whose read surface
is scope-scoped. That is a limit, not an oversight to paper over.

---

## 2. Read, not implemented — `VERA_BISHOP_V2_ARCHITECTURE_CONSIDERATIONS.md`

`6aa3dbcd587120bcf6ca3d8f870c40b4cb4c6853ae8cec6deb6dcd8e683df484`, 21,827 B,
508 lines. An architecture working note: it separates reality / observation /
model / claim / belief, makes time and provenance first-class, and proposes five
gates — A contracts and provenance, B event and state-transition contract, C one
perception-to-observation vertical slice, D verification and replay, E expand
from measurements.

It is honest about itself ("does not claim that the proposed components are
implemented, benchmarked, validated, or production-ready"). Several of its
invariants already hold in this tree (`bark/contracts.py`, the tick commit
journal, conflict records that are never auto-resolved). It proposes nothing that
can be adopted as code without a design pass, so nothing was adopted.

**Useful next time:** its Gate C is a smaller slice than what already exists
here, and its Gate B is partly satisfied by `trunk/commit.py`. A future pass
should diff the gates against the tree before building any of them.

## 3. Read, not implemented — the tutor dialogue system

Two artifacts describe the same system:

* `VERA_DIALOGUE_STATE_MACHINE.md`
  (`b876d2bb3991baaf2558d27d1273c3b2c5a80059244a4d9974c27f649df94bab`,
  37,907 B, 573 lines) — relationship dimensions, mastery evidence, quest
  branches, hint ladder, ten scripted scenes, 18 acceptance criteria, a
  seven-phase implementation sequence.
* `VERA_BISHOP_RPG_TUTOR_NPC_v1.2.0_DIALOGUE_STATE_MACHINE.zip`
  (`c610db30d9d8c89beb6c5a6b4080e6b99d0a6fda834f734a42b5977384de25ab`,
  154,239 B, 13 files): master profile, NPC profile JSON, the same FSM JSON,
  a knowledge-domain registry, `MATHEMATICS_KNOWLEDGE_MODULE.md`, an
  implementation note, a source manifest and a CHANGELOG.

The design is for a *tutor NPC inside an RPG*, with mastery evidence, save/resume
and quest outcomes. Its own status section says no runtime engine exists. Its
proposed folder layout is TypeScript; this tree is Python. It also depends on a
permission decision this project has not made: whether the QAZ persona is
tutor-only or also runs the ROE-first security lab.

**Not implemented.** Adopting it is a QAZ-persona decision, not a Vera-engine
change, and half of it would be inventing the other half.

## 4. Read, judged as curriculum material — the mathematics corpus

| File | SHA-256 | What it is |
|---|---|---|
| `Thomas_Compendium_Recovery_Pack.md` | `f33de953…7ed7d2` | 1,788 lines: a field manual for sections 16–26 (differential equations, complex analysis, Fourier, vector calculus, tensors, quantum mechanics, QFT, group theory, manifolds, topology, category theory) with notation tables, plus recovery notes |
| `MATHEMATICS_KNOWLEDGE_MODULE.md` | `694dfdb8…6e551fd` | 262 lines: a knowledge-domain module for the tutor (concepts, notation, common errors) |

Both are **teaching content**, not runtime code. They belong in the QAZ corpus,
which is already ingested from its own repository into the `qaz-academy` scope;
adding them is one `python -m vera_bishop.tools.ingest … --scope qaz-academy`
call and an explicit decision about which math corpus is canonical. Not ingested
this pass, because two math corpora in one scope would make citation resolution
ambiguous without a rule for which wins.

## 5. Read, judged as superseded — the QAZ compendium series

`Project_QAZ_Science_Master_Compendium_All_Files_v1/v2/v6/v7.md`
(479 KB → 3.27 MB), `…Mathematics…v1.md` (250 KB),
`…Literature_Writing…v1.md` (217 KB), and the four
`Project_QAZ_*_Verification_Pack_v1/v5/v6.zip` / `…Starter_Pack_v1.zip`
archives. These are successive snapshots of the same compendiums. Only the
newest of each family is a candidate; the rest are history and were **not read
in full** — the largest is 3.27 MB, over the per-record cap, and reading seven
generations would not change a decision. `SHA256SUMS_QAZ_v1_4.txt` and
`qaz_test_results_combined_v1_6.txt` (27 KB) are the package's own manifests and
logs.

## 6. Read, not imported — the GUI prototype

`main.py`, `main_window.py`, `brain.py`, `memory.py`, `tokenizer.py`,
`settings.json`, `log_setup.py`, `log_setup(1).py`, `file_learner.py`,
`file_learner(1).py`, `brain_v5_integration_example.py`, `personality.py`,
`personality_v5.py`, `vera_gui_standalone.py`, `vera_integrated_gui.py`,
`vera_upgrade_notes.txt`, `README_QAZ_v1_5.md`,
`qaz_storage_quickstart_v1_4.py`, `codex-explorer-demo.html` (×2).

This is a small Tkinter desktop prototype with its own `brain.py`/`memory.py`
pair — a different architecture from this tree's eleven-layer one, and it
duplicates concepts (`personality_v5.py`, 26,989 B, 926 lines) that this tree
already implements under `branches/affect/`. `vera_upgrade_notes.txt` (449 B) is
its own to-do list ("memory_view.py, plugin_manager.py, knowledge_graph.py,
context_manager.py"). Nothing was imported; importing it would fork the agent for
a window frame. `README_QAZ_v1_5.md` and `qaz_storage_quickstart_v1_4.py` are
QAZ packaging notes already covered by the QAZ migration record.

## 7. Not read — size or format

| File | Size | Why not read |
|---|---:|---|
| `Realm_Character_Art_Book_25pct_Upscaled.pdf` | 94,983,381 B | art plates; nothing to verify |
| `Realm_ArtBook_Expanded_25pct_Masters.zip` | 75,595,819 B | same |
| `Vera_Bishop_Clean_Artbook_Pages.zip` | 3,400,713 B | images |
| `StitchReaper_OS_concept_board.png` | 2,072,200 B | image |
| `QAZ_CHARTER_MASTER_ARCHIVE_VERA_UPDATE_UPGRADE.pdf` | 1,510,101 B | PDF; no extractor in this runner, and the charter is already summarised in `catalog/` |
| `Vera_Script_Workbook.pdf` | 213,161 B | PDF; the `_REBUILT` 24,463 B version was fetched instead and is a page list |
| `StitchReaper_Technical_Education_Manual.docx` | 57,439 B | DOCX would need the cap on chunks; not read this pass |
| `Vera_Long_Horizon_Cognitive_Platform_Roadmap_v2.pdf` | 395,580 B | PDF; roadmap direction, no runtime content |

The roadmap and the workbook remain candidates for a read-only pass with an
extractor; nothing in this note depends on them.

## 8. What this pass changed

* `vera_bishop/vendor/veracodex/` upgraded to 0.3.0, keeping the local
  `ingestion.py`, with `LICENSE` refreshed from the release.
* `vera_bishop/tests/test_codex_03.py` — 8 tests.
* `vera_bishop/tools/codex_probe.py` — the A/B and the graph/library checks.
* CHANGELOG 5.2.21, README codex section, TREE vendor line and counts.
* Nothing else was imported, rewritten or deleted. No dependency was added.

## 9. Reproduce

```bash
python -m vera_bishop.tools.codex_probe
python -m unittest vera_bishop.tests.test_codex_03 -v
python -m unittest discover -s vera_bishop/tests -t .
# the release's own tests, against the vendored copy
cd intake/random_finds_2026-10-28/x_Vera_Bishop_Codex_Mobius_0.3.0/Vera_Bishop_Codex_Mobius_0.3.0
PYTHONPATH=<repo>/vera_bishop/vendor python tests/test_library.py
```

`intake/` is ignored, so a fresh checkout must re-download from Drive first. The
hashes above are the identity check; Drive's own `md5Checksum` for the release
zip is `4ef326391abadb45111fa4a59733181c872dce49d933362acec1da11e4dfc26c`'s
source file, size 121,124 B.

## 10. Open items this intake created

1. ~~The split repository is behind.~~ **Closed 2026-10-28.**
   `split_repos/vera-bishop` was a 5.2.5 snapshot: 95 paths differed, whole
   branches were missing (goals, causal, anatomy, lifecycle, points,
   recollection, consolidation, ingestion), and its codex was 0.1.0.
   `vera_bishop/` there is now byte-identical to this tree — `diff -rq` reports
   no differences outside `__pycache__` — and that repository's own suite runs
   **539 tests, OK (skipped=64)** from its root. Commit `516a765`
   (tree `6807580…`); `origin/main` is the same commit and tree, 0 ahead /
   0 behind, clean. GitHub reports the repository moved to
   `asturiaspendergast-png/Vera-Bishop` (a case change); the old remote URL
   still redirects. The mirror is now **enforced, not remembered**:
   `python -m vera_bishop.tools.mirror_check` is read-only and exits 1 naming
   every differing, missing or extra path; `--apply` restores the copy and
   re-checks; `vera_bishop/tests/test_mirror.py` runs the same comparison in
   the suite, so drift fails a test. It compares 194 files by SHA-256 and
   ignores only `__pycache__` and `*.pyc`.
2. `EvidenceGraph` needs scope enforcement before the QAZ persona may read it.
3. The tutor dialogue design (§3) is blocked on the persona-scope decision, not
   on code.
4. The math corpus (§4) needs a canonical-source rule before ingestion.
