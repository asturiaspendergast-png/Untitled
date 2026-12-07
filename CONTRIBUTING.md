# Contributing

Three packages, one volume set, and a control folder. Every command below exists
because a check exists behind it; none is aspirational.

```bash
make release-gate # Vera, Stitch, QAZ, desktop, Linux, docs and workflow checks
make test        # 1,464 tests: Vera 718, StitchRIP 533, QAZ 200, docs 13
make plan-check  # documentation/ index, item counts and links
make validate    # the academy catalog: prerequisites and lesson specifications
make docs-check  # generated volumes and quoted counts match, writing nothing
make check       # the release gate plus the probes
```

`make test` runs **1,464** tests in the current working tree (Vera 718, StitchRIP
533, QAZ 200, docs 13), measured 2026-12-04. The Linux suite adds 192 tests
(190 pass, 2 skipped); with UE5's 83 the combined total is 1,739 run (1,732 pass,
7 skipped). Work is sequenced from
[`documentation/00_MASTER_PLAN.md`](documentation/00_MASTER_PLAN.md); a passing
suite proves the code, not that the content is reviewed or the OS is shipped.

Retired planning documents: every live Markdown file that names a retired
planner must carry a visible `Historical` banner linking
`documentation/00_MASTER_PLAN.md`. `documentation/` is the current authority, so
its references to what it supersedes are the one documented exemption; frozen
snapshots, imports and the separately versioned split repos are evidence and are
skipped. Run `python3 scripts/check_retired_refs.py` to verify the rule.

`make release-gate` is the clean-checkout gate, and CI runs it on 3.11 and 3.12,
plus the staged browser suite in the Playwright container. It covers the Vera,
Stitch, QAZ, desktop, Linux, docs and workflow suites. `make
check` adds the local probes: they need a corpus (`.corpus/`, git-ignored) and the
split-repo mirror (`split_repos/`, separately versioned), which a clean checkout
does not have. The workflow says the same thing; if this file and
`.github/workflows/check.yml` ever disagree, the workflow is right.

`docs-check` needs every tracked file to match the Git index. It takes the path
list from the index and the bytes from disk, so an unstaged edit — including a
freshly regenerated volume — is a tree it cannot vouch for. It stops before
comparing, lists the files, and says to stage or stash them. Stage the change,
regenerate, stage the volumes, and rerun. Untracked and ignored files never enter
the census, so a new file must be staged before `make docs` can see it. CI runs
the gate on a clean checkout, which is the authority.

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
  the generator because the numbers are recomputed from Git-tracked files; stage a
  new file first, or the census cannot see it.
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

## Skips in a clean checkout

As of 2026-11-15, a clean checkout with only the standard library skips 31 Vera
tests and the two Linux browser tests. None hides a failed assertion: each guard
names the missing capability, and the logic behind it is still exercised on
temporary fixtures (`MirrorComparisonTest`, the corpus unit tests, the algebra
refusal tests).

| Skipped tests | Why the input is optional | How to run them |
|---|---|---|
| 22 × qaz-persona integration (`test_qaz_binding`) | `split_repos/qaz-persona` is a separate repository, absent from this checkout by design | set `QAZ_PERSONA_HOME` to that checkout |
| 2 × durable corpus (`test_corpus`, `test_catalog_map`) | the corpus is built from `intake/` raw Drive material, which is git-ignored | `python -m vera_bishop.tools.corpus --rebuild` |
| 2 × split mirror (`test_mirror`) | `split_repos/vera-bishop` is separately versioned and git-ignored | `make check` where the mirror exists |
| 5 × algebra (`test_tools`) | `sympy` is an optional extra, not a runtime dependency | CI installs `sympy>=1.12`; locally `pip install -e ".[sympy]"` |
| 2 × Linux browser (`linux/tests`) | Playwright and Chromium are test-only dependencies | CI's `browser` job, which sets `QAZ_BROWSER_REQUIRED=1` and fails rather than skips |

CI installs sympy, so all five algebra tests that skip locally run there; the test
that asserts the missing-sympy path then skips by design, leaving 27 Vera skips in
CI. The persona, corpus and mirror inputs are deliberately outside the main
checkout and cannot be reconstructed from a clone, so the release gate leaves
them to `make check` and the machines that hold that state.

## Before you open a pull request

```bash
make check          # release gate plus local probes
```

Run it with every tracked change staged, or from a clean checkout: `docs-check`
refuses unstaged edits rather than describe a tree that will not be committed.
`git status --porcelain` should be empty afterwards, including the generated
volumes: if `make docs` changed something, that change belongs in your commit, not
in the next person's.
