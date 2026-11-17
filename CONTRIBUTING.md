# Contributing

Three packages, one volume set, and a control folder. Every command below exists
because a check exists behind it; none is aspirational.

```bash
make release-gate # Vera, Stitch, QAZ, desktop, Linux, docs and workflow checks
make test        # 1,420 tracked test functions at HEAD; working-tree run: 1,446
make validate    # the academy catalog: prerequisites and lesson specifications
make docs-check  # the generated volumes match tracked files, writing nothing
make check       # the release gate plus the probes
```

`make test` discovers the working tree: the committed tree has 1,420 tracked
test functions, while the local test edits and untracked rig-detail tests
currently make the run 1,446. The tracked count is the reproducible baseline,
not a promise about a dirty working tree.

`make release-gate` is the clean-checkout gate, and CI runs it on 3.11 and 3.12.
It covers the Vera, Stitch, QAZ, desktop, Linux, docs and workflow suites. `make
check` adds the local probes: they need a corpus (`.corpus/`, git-ignored) and the
split-repo mirror (`split_repos/`, separately versioned), which a clean checkout
does not have. The workflow says the same thing; if this file and
`.github/workflows/check.yml` ever disagree, the workflow is right.

## Where a change goes

| Change | Lives in |
|---|---|
| agent behaviour, the loop, the senses | `vera_bishop/` |
| a lesson, the catalog, the syllabus | `qaz_academy/` |
| the terminal and its commands | `stitchreaperos/` |
| a dated control record | `catalog/` |
| an authored volume | `docs/volumes/V*/` |

## Ownership before copying

Read [`OWNERSHIP_AND_LICENSES.md`](OWNERSHIP_AND_LICENSES.md) before moving code
between packages, importing from a frozen snapshot or archive, or adding a
dependency. Every active package and the vendored MIT `veracodex` tree are
recorded there with their owner, licence, and provenance.

The short version: first-party code is proprietary; `vera_bishop/vendor/veracodex/`
is MIT and must keep its notice; external Debian, Python, Node, Android, and Godot
components keep their own licences. A new package or vendored directory must add
its own ledger entry in the same change. Never copy from `v0.4.0/`, `v5.2.0/`,
`archive_extract/`, `artifacts/`, or `vera_src/` without a provenance review.

Three rules that are enforced rather than encouraged:

- **Never edit a file with a GENERATED banner.** Run `make docs`. The banner names
  the generator because the numbers are recomputed from the filesystem.
- **Never edit `v5.2.0/` or `v0.4.0/`.** They are frozen snapshots; a fix lands in
  the working tree or in a new snapshot.
- **Never write a version literal.** `vera_bishop.__version__` reads
  `vera_bishop/VERSION`, and `tests/test_version.py` fails if a second copy
  appears. The changelog records the three times that drift happened.

Naming: `SCREAMING_TOPIC_DATE.md` for records, `lower_snake.py` for tools, ISO dates
(`2026-10-28`) always. `legacy/` is quarantined by directory, not renamed — renaming
a historical record destroys its provenance.

## The lesson standard

Every pack in `qaz_academy/lessons/<track>/` carries thirteen parts, in this order:

| # | Part | What it has to do |
|---:|---|---|
| 1 | Identity and prerequisite check | name the pack, its track, its level, and what must be known first |
| 2 | What | define the thing in one paragraph |
| 3 | Why | the reason it matters, in terms a beginner owns |
| 4 | How | the procedure, step by step |
| 5 | Worked example | one complete run, from input to result |
| 6 | Terminology and reference sheet | the words this pack uses, defined once |
| 7 | Guided laboratory | something to do, with the expected observation |
| 8 | Assignment | work the learner does alone |
| 9 | Acceptance test | how the learner knows it worked — a check, not a feeling |
| 10 | Troubleshooting | the three failures that actually happen |
| 11 | Mentor log | what a mentor should watch for, and what to say |
| 12 | Bibliography | sources a reader can open |
| 13 | Archive and next dependency | what this pack unlocks next |

Thirteen headings are not the standard. `python -m qaz_academy validate` checks the
catalog against the specification, and `qaz_academy/tests/test_safety.py` checks the
code inside the packs. Both must pass.

## Review, and what the words mean

The catalog records one status per lesson: `authored`, `candidate`, `reviewed`.

- **authored** — written to the thirteen-part standard and validated. Nobody has
  read it as a specialist.
- **candidate** — proposed for specialist review.
- **reviewed** — a named specialist signed it.

As of 2026-11-15, **0 of 374 lessons are `reviewed`**. Do not describe an authored
lesson as reviewed, and do not mark one reviewed without a name to attach to it.
That gap is the largest honest one in the project (V06.04, C10/C11).

A reviewer checks five things: the examples run on the stated Python version; the
acceptance test fails a wrong answer; every bibliography entry resolves; the "Why" is
true for someone who has not met the idea before; the track's language is used
accurately rather than decoratively.

## Code examples

The suites enforce these, so a pack that breaks them fails `make test`:

- examples write only inside `tempfile.TemporaryDirectory`, never the current
  directory and never an absolute path;
- no `unlink` of arbitrary paths and no shell command that deletes;
- a pack that teaches file handling ships its own remediation note.

If an example needs a file, create it in a temporary directory and say why in the
prose.

## Before you open a pull request

```bash
make check          # release gate plus local probes
```

`git status --porcelain` should be empty afterwards, including the generated
volumes: if `make docs` changed something, that change belongs in your commit, not
in the next person's.
