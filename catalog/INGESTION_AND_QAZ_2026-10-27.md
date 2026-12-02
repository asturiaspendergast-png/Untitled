# Ingestion and QAZ — 2026-10-27

> **Historical session record (2026-10-27); not a current plan.** Current planning: [documentation/00_MASTER_PLAN.md](../documentation/00_MASTER_PLAN.md).

**Question asked:** can Vera ingest files; can she learn from the Drive folder
of AI models; strengthen the scripts; read every QAZ file to build the persona.

This note records what was measured, what was built, and what was deliberately
not built. Versions 5.2.18–5.2.19.

## 1. Could she ingest files before this pass?

Not through her own port. The vendored codex has a careful text reader
(`vera_bishop/vendor/veracodex/ingestion.py`) and its CLI exposes it, but
`CodexBridge` — the object the loop actually holds as `MemoryPort` — exposed
only remember/recall/cycle/count. Teaching her a folder therefore meant reaching
around the memory branch into the vendor module. That is the gap 5.2.18 closes.

## 2. What she can ingest now

`branches/memory/ingestion.py` + `CodexBridge.ingest_folder` +
`python -m vera_bishop.tools.ingest`.

- **Text only.** The codex allow-list: Markdown, plain text, Python and other
  source, HTML, CSV/TSV, JSON/JSONL, YAML/TOML, SQL, shell, notebooks, `.proto`,
  and extensionless names such as `README`, `LICENSE`, `CHANGELOG`, `VERSION`,
  `Dockerfile`, `Makefile`.
- **Never executed.** The body is decoded strictly as UTF-8, NUL bytes are
  refused, and the content is stored verbatim with its SHA-256.
- **Refused:** symlinks, secret-like names (`credentials.json`, `*.pem`, `*.key`,
  `.env*`, names containing `password`/`credential`/`private_key`), binaries,
  empty files, hidden files unless `--include-hidden`.
- **Two caps:** 256 KB per file and 8 MB per run by default. A file that does
  not fit is counted under `skipped_by_reason`, not silently omitted. The CLI
  returns 0 when every accepted file was stored/unchanged, 1 when a file failed,
  2 when the root could not be scanned.
- **Idempotent:** the same body is detected by hash and reported `unchanged`; a
  changed file supersedes its old record, keeping the original.
- **Scoped:** a record written to `qaz-academy` is invisible to the default
  `vera-bishop` scope. That was asserted, not assumed.
- **Not automatic.** No tick calls ingestion. A path is an explicit host act.

### Measured QAZ run

Command (reproducible; the codex home is outside the repo on purpose):

```bash
rm -rf /tmp/qaz_codex_full
python -m vera_bishop.tools.ingest qaz_academy \
  --home /tmp/qaz_codex_full --scope qaz-academy \
  --max-files 500 --max-file-bytes 262144 --max-total-bytes 12000000 \
  --chunk-over-cap
```

Result:

| field | value |
|---|---|
| files discovered | 397 |
| created | 397 |
| failed | 0 |
| bytes stored | 10,132,172 |
| chunked files | 2 |
| parts created | 57 |
| records after | 452 |
| second run | 0 created, 397 files unchanged, 57 parts unchanged, 452 records |
| skipped | 1 `empty_file`, 2 `ignored_directory` |

The two formerly skipped files are now read in parts: `data/academy.json`
(3,463,529 B) in **29 parts** and `site/index.html` (3,315,602 B) in **28
parts**. Each part carries `part`/`parts`, exact `char_start`/`char_end`, its
own SHA-256 and the parent file's SHA-256; the source label ends
`#part-0001-of-0029`. A NUL or invalid UTF-8 fails the file before any part is
written. The 360 lesson packs, the docs and the Python remain one record each.
The empty file is `qaz_academy/tests/__init__.py`; the ignored directories are
`__pycache__` and the repository metadata. The six-byte `VERSION` file was
initially refused as an unknown extensionless name; the allow-list now includes
`VERSION`.

Recall from the `qaz-academy` scope, queried after the run:

| query | top source |
|---|---|
| `prerequisite graph` | `qaz_academy/docs/RELEASE_NOTES_V5.md` |
| `operator ladder U00` | `qaz_academy/lessons/programming/PROG-L1-01-01.md` |
| `assessment mastery evidence` | `qaz_academy/docs/ASSESSMENT_AND_MASTERY.md` |
| `QAZ` | `qaz_academy/README.md` |

The default `vera-bishop` scope returned **0** results for the same query.
Recall is lexical; no claim is made that these are the pedagogically best
passages, only that the content is stored and retrievable.

### HTML

QAZ does appear in HTML: `qaz_academy/site/index.html`, generated from
`data/academy.json`. Both exceed the 256 KB record cap and are now read with
`--chunk-over-cap` (29 and 28 parts respectively). Each chunk is stored with
its exact offsets; a query that hits a part can cite the part and the parent
hash rather than pretending it read the whole file. The other HTML in the
repository is the mathematics workbook/placement generators, not QAZ. No
unnamed QAZ HTML document was found beyond the generated site.

## 3. The Drive folder `Ai models to eat`

The folder exists in My Drive:

| field | value |
|---|---|
| name | `Ai models to eat` |
| id | `1Wsp5glhy_vrezEVYT8-EmRHna1gqZl6Y` |
| created | 2026-10-27T01:25:30.891Z |
| modified | 2026-10-27T01:25:30.891Z |
| parent | `0ADKv04mh3N7eUk9PVA` (My Drive) |

**It was empty at read time: zero children.** Both
`GOOGLEDRIVE_FIND_FILE` (`'1Wsp…' in parents`) and
`GOOGLEDRIVE_LIST_CHILDREN_V2` returned no items. Nothing was downloaded,
eaten, or skipped there — there was nothing in it. That is a fact about the
folder now, not a claim about what the owner intends to upload.

When it is populated, the distinction that matters is:

- **Text around a model** — README/model card, `config.json`, tokeniser
  vocabulary, licence, evaluation notes — is ingestible and useful as memory.
- **Weights** — `.gguf`, `.safetensors`, `.bin`, `.pt`, `.onnx` — are not text,
  are outside the allow-list, and are far over the caps. Eating weights would
  not give her knowledge; it would require an inference runtime, which is a
  separate design decision and is not present in this tree.

## 4. QAZ persona: read before the decision, then built

Every text file in `split_repos/qaz-persona` was read and ingested into a
separate `qaz-persona` scope: `README.md` (1,989 B) and
`QAZ_PERSONA_PRODUCT_BOUNDARIES.md` (2,832 B), 2 created, 0 failed. The `.git`
directory is ignored and `.gitignore` is hidden, as designed.

The two boundaries are explicit and both survive in the ingested text:

1. **She confirms she is an AI if a student sincerely asks.** Staying in voice
   by default is fine; unprompted fourth-wall breaks are not the goal.
2. **No romantic or flirtatious framing.** The education site cannot assume its
   students are adults. Demanding-mentor energy stays; romantic-coded energy
   does not.

The persona repository said, in its own words, **"It deliberately contains no
code yet"** and **"Nothing here should be built until that is answered"** —
where "that" is the open scope decision:

> Is QAZ a **tutor only**, or a tutor that also operates the security lab?

That maps to `catalog/RATIFICATION_2026-10-25.md` §P. **The owner answered on
2026-10-27: tutor plus the ROE-first security lab.** The initial pass correctly
wrote no persona code before that answer. The implementation is now in
§7.

| id | item | state after the decision |
|---|---|---|
| P01 | Persona module (voice, register, boundaries) | built |
| P02 | Terminal interactivity at the StitchRIP prompt | built — `qaz` builtin in `vera_bishop/limbs/qaz.py`, attached by `leaves/stitchrip.py` |
| P03 | Programming-tutor behaviour, "no script-kiddie tolerance" rules | built |
| P04 | QAZ ↔ Vera boundary: two personas, shared terminal, separate scopes | built — `ScopedSearch` allow-list (Vera side) + `ScopedMemory`/`VeraMemory` (persona side), proved by tests |
| P05 | Personal programming course track | built — `qaz_persona/academy.py`: the graph is reassembled from the ingested `academy.json` parts (`Academy.from_records`, fail-closed on a missing part or a gap), with the file on disk as fallback; 93 programming lessons of 360; completion records shorten it |

### 4a. The binding, measured (5.2.20)

Command (the already-measured corpus home from §2):

```bash
python -m vera_bishop.tools.qaz_probe --home /tmp/qaz_codex_full
```

Observed output, verbatim from the run:

- opening: QAZ's introduction plus the question, `scope qaz-persona`;
- one tutor turn: `move diagnose`, `cite qaz_academy/lessons/programming/PROG-L0-04-03.md`;
- `qaz next`: `PROG-L0-01-01 Everyday Algorithms`, resolved to
  `file:qaz_academy/lessons/programming/PROG-L0-01-01.md (8306 chars, verbatim)`
  and to `file:qaz_academy/data/academy.json#part-0007-of-0029` with stored
  offsets `char 760386..760401`;
- readable records: **452** (academy.json **29** parts);
- `qaz lab list` → exit 2, `disabled by default`; after `qaz lab enable`,
  exit 2, `no rules of engagement`; with `qaz lab roe roe-test lab://target
  student list read`, exit 0 and the two `lab://` fixtures;
- `vera-bishop` read → `refused: this persona may read qaz-persona, qaz-academy`;
- exit 0.

Completion is a record, not an inference. `qaz done PROG-L0-01-01` writes
`completed PROG-L0-01-01 — Everyday Algorithms` into `qaz-persona`, and the next
`qaz track` begins at `PROG-L0-01-02` with `(met: PROG-L0-01-01)`. An ingested
lesson pack never shortens the track — an early draft made that mistake and
emptied the track on the first run; availability and mastery are now separate
methods (`Academy.available` vs `Academy.personal_track`).

Scope reporting was fixed with the binding: `CodexBridge.count()` used to return
the whole codex file's total, so `vera status` claimed the 452 QAZ records as
hers. It is now scoped (`records` = this bridge's scope; `records_in_codex` =
the file). Vera reports **0** of the 452; QAZ reports the 452 she may read.

Suites: main repository **531 tests, OK, 5 skipped** (22 new in
`tests/test_qaz_binding.py`); persona repository **86 tests, OK**;
`recovery_smoke --check` exits 0.
| P06 | ROE-first lab harness (no host access) | built as a simulator |

## 5. Strengthening pass, and its limits

Fixed in the vendored reader while wiring the port:

- `Any` was used in annotations but never imported. Postponed evaluation hid it
  at runtime; `typing.get_type_hints(discover_text_files)` raised `NameError`.
  A regression test now resolves both public signatures.
- `max_files_limit` counted once regardless of how many candidates were
  dropped. It now counts each dropped file, and a test pins 5 files / limit 2 →
  `max_files_limit = 3`.
- `VERSION` was refused as an unknown extensionless name; it is now accepted.
- `MemoryPort.recall` now documents the `kind` keyword the loop already passes.

Not done, and not claimed:

- No blanket rewrite of every script. Rewriting working modules wholesale is a
  regression risk without a measured defect; the pass fixed the defects found
  in the path being changed and added tests around it.
- No PDF/DOCX/OCR extraction. Only UTF-8 text on the allow-list.
- No embeddings, no synonym layer, no inference. Recall remains lexical.
- No automatic folder watching, no background ingestion, no network.
- The measured codex lives in `/tmp/qaz_codex_full`; the 452 records (395
  whole files + 57 parts) are not committed. The command and the corpus are, so
  the state is reproducible.

## 6. Next decisions

1. **QAZ persona integration:** bind `QazSession` at the StitchRIP prompt (P02),
   connect `CurriculumPort` to `qaz_academy.retrieval` (P05), and add Vera's side
   of the scope contract (P04). The permission decision is no longer open.
2. **QAZ Phase 4:** synonym layer or embeddings — still the owner's choice,
   with the Phase 3 measurement in `catalog/BLOB_INDEX_PLAN.md`.
3. If the Drive folder is populated: put model cards/configs in it and run the
   command above; weights are intentionally refused.

## 7. QAZ persona implementation — 2026-10-27

The owner chose **tutor + ROE-first lab**. The code lives in the separate
`qaz-persona` repository, not in this Vera tree, so the curriculum and the
persona keep their own release cadence. **Commit `15d1c3c`** on `QAZ-Persona`
`main` (tree `8ebe3f2…`), pushed 2026-10-27; it follows the first core commit
`764a56e` with a fixture-scope guard.

| file | role |
|---|---|
| `qaz_persona/identity.py` | P01 voice, register, both boundaries |
| `qaz_persona/tutor.py` | P03 diagnose → hint → shape → demonstrate → challenge; finished-script refusal; citation seam |
| `qaz_persona/lab.py` | P06 ROE-first simulator; `list`/`read`/`scan` only; no subprocess, socket, host or network |
| `qaz_persona/scopes.py` | P04 `qaz-persona` vs `vera-bishop` scope contract |
| `qaz_persona/session.py` | P02 session core the terminal will call |

**47 tests pass** in that repo with `python -m unittest discover -s tests -t .`.
The lab test parses the module's imports and fails if any execution or network
library appears. The two boundaries are values on the identity object, not
prompt text. No QAZ Academy lesson is copied into the persona repo; a
`LessonRef` citation is supplied by the curriculum seam and never invented.

Still open there: the StitchRIP binding, the P05 track generator, and Vera's
side of the scope adapter. The lab is a simulator, not a real range; giving it a
target is a separate security decision.
