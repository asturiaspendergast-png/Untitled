# Ingestion and QAZ — 2026-10-27

**Question asked:** can Vera ingest files; can she learn from the Drive folder
of AI models; strengthen the scripts; read every QAZ file to build the persona.

This note records what was measured, what was built, and what was deliberately
not built. Version 5.2.18.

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
rm -rf /tmp/qaz_codex
python -m vera_bishop.tools.ingest qaz_academy \
  --home /tmp/qaz_codex --scope qaz-academy \
  --max-files 500 --max-file-bytes 262144 --max-total-bytes 12000000
```

Result:

| field | value |
|---|---|
| files discovered | 395 |
| created | 395 |
| failed | 0 |
| bytes stored | 3,352,254 |
| records after | 395 |
| second run | 0 created, 395 unchanged, 395 records |
| skipped | 2 `over_size_limit`, 1 `empty_file`, 2 `ignored_directory` |

The two oversized files are generated artefacts, not sources:
`qaz_academy/data/academy.json` (3,463,529 B) and `qaz_academy/site/index.html`
(3,315,602 B). The 360 lesson packs, the docs, the Python and the catalogs that
produce them were ingested. The empty file is `qaz_academy/tests/__init__.py`;
the ignored directories are `__pycache__` and the repository metadata. The
six-byte `VERSION` file was initially refused as an unknown extensionless name;
the allow-list now includes `VERSION`, which is why the count is 395 rather
than 394.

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
`data/academy.json`. Both files exceed the 256 KB per-file cap and are reported
as skipped; the lesson packs they are generated from were ingested, so skipping
the generated copy loses no source text. The other HTML in the repository is
the mathematics workbook/placement generators, not QAZ. No unnamed QAZ HTML
document was found beyond the generated site.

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

## 4. QAZ persona: read, blocked, not invented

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

The persona repository says, in its own words, **"It deliberately contains no
code yet"** and **"Nothing here should be built until that is answered"** —
where "that" is the open scope decision:

> Is QAZ a **tutor only**, or a tutor that also operates the security lab?

That maps to `catalog/RATIFICATION_2026-10-25.md` §P:

| id | item | state |
|---|---|---|
| P01 | Persona module (voice, register, boundaries) | not built |
| P02 | Terminal interactivity at the StitchRIP prompt | not built |
| P03 | Programming-tutor behaviour, "no script-kiddie tolerance" rules | not built |
| P04 | QAZ ↔ Vera boundary: two personas, shared terminal, separate scopes | not built |
| P05 | Personal programming course track | not built |
| P06 | ROE-first lab harness (no host access) | not built |

The answer changes what the persona is *allowed to do*, not only how she
sounds, so writing the module now would be guessing a permission boundary. No
persona code, terminal builtin, lab harness or "hacked terminal" intro was
written. What exists now is the evidence needed for that decision: the
boundaries are stored, the curriculum is searchable, and the scope question is
named rather than silently resolved.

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
- The measured codex lives in `/tmp/qaz_codex`; the 395 records are not
  committed. The command and the corpus are, so the state is reproducible.

## 6. Next decisions

1. **QAZ persona scope:** tutor only (P01–P05, no lab) or tutor plus ROE-first
   security lab (P06)? Until this is answered, no persona code is written.
2. **QAZ Phase 4:** synonym layer or embeddings — still the owner's choice,
   with the Phase 3 measurement in `catalog/BLOB_INDEX_PLAN.md`.
3. If the Drive folder is populated: put model cards/configs in it and run the
   command above; weights are intentionally refused.
