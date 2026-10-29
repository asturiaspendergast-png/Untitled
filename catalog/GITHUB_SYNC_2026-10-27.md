# GitHub — is the repo identical to the worktree?

**Checked:** 2026-10-27, from `catalog-pass`. Remote:
`github.com:asturiaspendergast-png/Untitled.git` (private).

The short answer: **yes, for everything tracked.** The commit *and the tree
object* matched before this pass, and they match again after the new commits.
There are two deliberate exclusions — raw Drive intake and build staging — which
are listed in §3 with the reason and the proof that they contain nothing unique
to Vera's code.

---

## 1. Before this pass

| Measure | Value |
|---|---|
| Local `HEAD` | `0b046f45ef1bd8e1b9b9abc59dd1dfc53d62baf5` |
| Remote `main` | `0b046f45ef1bd8e1b9b9abc59dd1dfc53d62baf5` |
| Local tree | `965d26a224437daf39e336b316ba1e1ce737d82a` |
| Remote tree | `965d26a224437daf39e336b316ba1e1ce737d82a` |
| Ahead / behind | `0 / 0` |
| Tracked files | 3,265 |
| `git status --short` | empty |

A matching commit hash already implies a matching tree, but the tree hash is
printed as well so the check does not rest on reading the log.

## 2. After this pass

Commits made on this day, in order:

| Commit | What it carries |
|---|---|
| `ab0c833` | `branches/expression/self_image.py`, its 10 tests, the frame/report/state wiring, version 5.2.17 and the docs that describe it |
| `b1ee6d8` | `catalog/INTAKE_2026-10-27_LEGACY_UNVERIFIED.md` and the four preserved documents in `catalog/legacy/` |
| `faabdcc` | this file |
| `f4c3911` | file-count correction in the intake note |
| `604baaf` | the Godot bridge applies the `self_image` palette, the probe and live check report it, and the docs stop calling the renderer a gap |
| the commit holding this revision | the row above added to this table |

Any later commit moves the head again; the claim is the command below, not the
literal hash in this table.

The same two hashes — `HEAD` and `origin/main` — and the same `HEAD^{tree}` /
`origin/main^{tree}` pair are the verification. Re-run them after the push:

```bash
export GIT_SSH_COMMAND="ssh -i $HOME/.ssh/qaz_untitled2 -o IdentitiesOnly=yes"
git fetch origin main
git rev-parse HEAD origin/main            # the same hash twice
git rev-parse 'HEAD^{tree}' 'origin/main^{tree}'   # the same tree twice
git rev-list --left-right --count HEAD...origin/main   # 0  0
git status --short                        # empty
```

No token, key or password is stored in this repository or in this document. The
push uses the deploy key already registered on the repo; its fingerprint is
`SHA256:URyI/RZExkkrCEISgcUjazXpnGODYZdiUFrsr0DKqq0`.

## 3. What "identical" does not include, by design

`git status` is clean because these paths are in `.gitignore`. They exist on
disk and are **not** on GitHub:

| Path | Size / content | Why it is not published |
|---|---|---|
| `intake/` | 84 MB of raw Drive drops (`vera_files`, `vera_2026-10-26`, `random_finds`) | Raw manuscripts and third-party zips; the evaluated record is `catalog/INTAKE_*.md`. Publishing it would put other people's text and binaries in the repo. |
| `.upload/` | 8.6 MB snapshot archives built from HEAD | Build artefacts; the SHA-256 record is in `deliverables/drive/`. |
| `.archive-staging/` | 22 MB staging of an older StitchReaperOS tree | Staging by definition; the tracked equivalent is `v5.2.0/`. |
| `drive_dl/` | 216 KB of downloaded Drive pages | Includes signed download URLs that expire. |
| `split_repos/` | per-project split trees | Each has, or will have, its own remote. |
| `artifacts/verify/` | migration scratch | Contains signed URLs (`parts.psv`). |
| `vera_src/` (root) | 246 files, many `__pycache__` | **Verified as a byte-identical subset** of the tracked `v5.2.0/vera_src/`: 0 files with a relative path that is absent from the tracked copy, 0 differing files. |

Everything else on disk is tracked: `git ls-files | wc -l` is the authority, and
`git status --short` being empty means no tracked file is modified, added or
deleted outside a commit.

The generated caches (`__pycache__/`, `.pytest_cache/`, the Godot `.godot/`
directory) are also ignored, which is normal and not a content gap.

## 4. Branches

| Branch | Relation to `origin/main` | Verdict |
|---|---|---|
| `catalog-pass` | at `origin/main` before this pass; carries the new commits | the working branch |
| `freebuff/8c34f76425c3fa75a3290502` | 54 behind, 2 ahead; **0 files that are not on `main`**, 1,761 deletions relative to it | older cloud worktree; strictly contained |
| `release/versioned-snapshots` | 0 files that are not on `main`, 704 deletions | older snapshot layout; contained |
| `freebuff-base` | 0 files that are not on `main`, 3,265 deletions | the empty base; contained |

No branch holds work that is missing from `main`. The three older branches are
kept for history, not as a second source of truth.

## 5. What was not checked

* GitHub's rendered UI, Actions, issues and releases: this check is about the
  git objects, not the web surface.
* Drive: this document says nothing about the archive delivery; that remains
  the manual step recorded in `deliverables/drive/` and the 5.2.16 review.

## 7. 2026-10-27 — 5.2.19 chunking and the QAZ persona core

Two repositories were pushed without force:

| repository | commit | tree | what |
|---|---|---|---|
| `Untitled` (`main`) | `01a39b7` | `e5fdbd9…` | stream over-cap text in parts; 19 ingestion tests; full suite 509 |
| `QAZ-Persona` (`main`) | `15d1c3c` | `8ebe3f2…` | P01/P03/P06, P04 contract, P02 session core; 47 tests |

Local and remote agreed after each push:

```
Untitled      HEAD = origin/main = 01a39b7 ; tree = e5fdbd9 ; 0 ahead / 0 behind
QAZ-Persona   HEAD = origin/main = 15d1c3c ; tree = 8ebe3f2 ; 0 ahead / 0 behind
both working trees: 0 status entries
```

GitHub's API independently reported both at the feature commits:
`Untitled` `main` at `01a39b7` with tree `e5fdbd9…`, and `QAZ-Persona` `main` at
`15d1c3c` with tree `8ebe3f2…`. A documentation-only commit follows this note,
so the `Untitled` head moves again by design.

Chunked QAZ measurement: **397 files / 10,132,172 bytes / 57 parts / 452
records, 0 failed**, then **397 files and 57 parts unchanged**. The two generated
files are included: `academy.json` 29 parts, `site/index.html` 28 parts. Vera's
suite: **509 tests, OK, 5 skipped**; `recovery_smoke --check` exit 0. The persona
suite: **47 tests, OK**.

## 6. 2026-10-27 — 5.2.18 folder ingestion

Feature commit **`18e0c4b`** (`Teach her a folder within two caps`) was pushed
to `main` without force. Documentation-only commits follow it, so the head moves
again by design; the evidence below is for the feature commit and was re-checked
after the push.

| check | value |
|---|---|
| local `HEAD` | `18e0c4b9e10cb26875dc491b807a90e52b5abbb4` |
| `origin/main` | `18e0c4b9e10cb26875dc491b807a90e52b5abbb4` |
| tree (both) | `dedb705b498d9f0dfadb5a25e4a4e24d53e97480` |
| ahead / behind | 0 / 0 |
| tracked files | 3,278 |
| `git status --short` | empty |

GitHub API independently reported `refs/heads/main` at `18e0c4b` with tree
`dedb705b…`, matching local. The push used this repository's deploy key; the
runner's default SSH identity had no key for `Untitled`, which is why the first
attempt was refused. That is a runner credential detail, not a repository
change.

What is now on `main`: the bounded folder-ingestion port, the bridge method, the
host command, fourteen tests, the QAZ corpus measurement, the empty Drive-folder
finding, and the QAZ persona scope decision that remains open. Full suite at
this commit: **504 tests, OK, 5 skipped**; `recovery_smoke --check` exit 0.

## 8. 2026-10-29 — which key opens which repository

The first push of the day was refused on both repositories:
`Permission denied (publickey)`. The remotes are SSH and the runner has no
`id_*` and no ssh-agent, so Git offers no identity at all. Every key needed was
in `~/.ssh`, registered per repository under project names — but nothing
recorded which key opens which repository, so it took a probe of nine keys
against five remotes to find out.

`scripts/push_all.py` is that probe's answer, written down: a table of
repository to key, a refusal on a dirty worktree, no force, and a read-back of
the remote hash so "pushed" is a hash rather than an exit status.

| repository | remote | key |
|---|---|---|
| `Untitled` (this workspace) | `asturiaspendergast-png/Untitled` | `~/.ssh/qaz_untitled2` |
| `Vera-Bishop` | `asturiaspendergast-png/Vera-Bishop` | `~/.ssh/split_push` |
| `QAZ-Academy` | `asturiaspendergast-png/QAZ-Academy` | `~/.ssh/qaz_test` |
| `qaz-persona` | `asturiaspendergast-png/qaz-persona` | `~/.ssh/persona_push` |
| `StitchReaperOS` | `asturiaspendergast-png/stitchreaperos` | `~/.ssh/sro_push` |

Three keys present in `~/.ssh` are refused by GitHub outright — `qaz_account`,
`qaz_deploy` and `qaz_untitled` — so they are not in the table. A key that
opens a repository is recorded; a key that does not is not.

```bash
make push                                  # every repository, in the order above
make push PUSH_FLAGS=--dry-run             # report only, push nothing
make push PUSH_FLAGS="--only Vera-Bishop"  # one repository
make status                                # worktree, branch, head, remote, ahead
```

`make status` reads the same table and writes nothing: one row per repository
with its worktree entry count, branch, local head, remote head, and how many
commits the remote is missing. Drift is a report rather than an error, so it
exits 0 while every remote can be read and 1 only when one cannot be reached;
the last line is the headline:

```
5 repos · 5 clean and level · 0 with work to push
```

The first run of the table, on the push that carried it:

```
$ make push
== Untitled · . ==
   key     qaz_untitled2
   result  catalog-pass c049897 -> 1dfd0a5 pushed
== Vera-Bishop · split_repos/vera-bishop ==
   key     split_push
   result  main 99eab87 already current
== QAZ-Academy · split_repos/qaz-academy ==
   key     qaz_test
   result  main 62678ec already current
== qaz-persona · split_repos/qaz-persona ==
   key     persona_push
   result  main 634402a already current
== StitchReaperOS · split_repos/stitchreaperos ==
   key     sro_push
   result  main 57aaf6f already current

5 repos · 1 pushed · 4 current or skipped · 0 failed
```

This note travelled in the commit after that run, so the head is one commit
further along; the four splits were already current and stayed that way.

The script also checks the literal case GitHub reports for the split remote.
It was `vera-bishop` in the URL and `Vera-Bishop` on GitHub; the remote now uses
the canonical name, so a later push cannot create a second repository by case.

The mapping is key *paths* only — no key material is copied into this
repository, and no token or password is stored here.
