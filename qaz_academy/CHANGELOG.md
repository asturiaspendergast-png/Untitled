# QAZ Academy — version record

## 5.3.2 — 2026-10-29 · the CI-02 question bank, carried as drafts

67 items from the superseded v2.3 pack now live in `data/ci02_bank.json`, each
attached to an academy lesson through the authored map in
`catalog/CI02_ID_MAP.csv` — 59 mapped, 8 with no counterpart. `bank.py` loads them
and **refuses any status other than `draft_item_needs_review`**, so the file cannot
be read as reviewed material and a future review has to change the data, not the
code.

Sidecar only: `academy.json` is untouched, the 360 lessons and 120 modules are
unchanged, and nothing in the bank is reachable from the catalog's own lesson walks.

## 5.3.1 — 2026-10-29 · the nine CI-02 labs, carried over

The v2.3 CI-02 pack is superseded as curriculum and is not imported: its 67
records, question bank and explorer stay in intake. Its nine labs are a different
case — standalone stdlib scripts with assertions, and the catalog had no `labs/` at
all. They now sit in `qaz_academy/labs/`, **byte-identical to the archive**, with
`PROVENANCE.json` pinning each digest and `tests/test_labs.py` running the pack's
own assertions under `make test-qaz`.

No catalog change: `academy.json` is generated, the 360 lessons and 120 modules are
untouched, and `Module.lab` stays the prompt string it already was. The pack's gap
register still lists 12 review gates, so the labs carry the pack's status —
candidate, not reviewed teaching material.

## 5.3.0 — 2026-10-28 · the syllabus is data, and every citation resolves

The catalog already said what is taught and in what order. It did not say, for
any one of the 360 lessons, what the learner should be able to do afterwards,
which part of this package the lesson exercises, or which stored record the
lesson cites. That layer now exists as `data/syllabus.json`, generated from the
catalog by `qaz_academy.syllabus.build_syllabus` and validated on load.

```
$ python -m qaz_academy syllabus
QAZ Academy syllabus 5.2.0
4 tracks · 120 units · 360 lessons · 357.8 learner hours
10 package surfaces · 360 distinct citations
```

Each of the 120 units carries its module's big idea and outcomes, the package
surfaces its lessons use — all importable from this package: `Academy`,
`Academy.search`, `Academy.prerequisites`, `Academy.module_for`,
`load_catalog`, `retrieval.search`, `Retriever`, `sitegen.build`,
`docsgen.build_docs`, `cli.main` — and a catalog citation. Each of the 360
lessons carries its objective (the catalog's own `focus`), one of those package
targets, and `file:qaz_academy/lessons/<track>/<id>.md`: the exact string the
Codex stores as a record source, so a citation resolves by source lookup rather
than by convention.

Validation refuses a syllabus that drops a lesson, names an undeclared package,
points a citation anywhere else, or puts a prerequisite after the lesson that
needs it. Sixteen tests in `tests/test_syllabus.py` cover the counts, referential
integrity, ordering, the negative cases, and the CLI.

The ingested corpus was rebuilt for this release: **400 files → 455 records, 0
failed** (`academy.json` in 29 parts). `python -m vera_bishop.tools.qaz_probe
--home /tmp/qaz_codex_full` exits 0 and its new syllabus check shows the first
lesson resolving to a stored record:

```
-- qaz syllabus --
units 120, lessons 360, first lesson LANG-L0-01-01
  citation file:qaz_academy/lessons/languages/LANG-L0-01-01.md
  resolves to a stored record: True
```

Not claimed: this release adds no new lesson text, and the package targets are
this package's own surfaces. `math_engine` is JavaScript and the persona is a
separate repository, so neither is named as importable here.

## 5.2.0 — 2026-10-25

The v5 catalog: 4 tracks, 120 modules, 360 lessons, 47 sources, the offline
explorer, the retrieval layer and the mathematics bridge notes.
