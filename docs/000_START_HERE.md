# 000 — Start here

> **Historical estate description (2026-11).** This set describes what exists; it does
> not order work. Current planning: [documentation/00_MASTER_PLAN.md](../documentation/00_MASTER_PLAN.md).
> Counts in the volumes are as of their dates; the verified baseline is in
> [documentation/01_PROJECT_REGISTER.md](../documentation/01_PROJECT_REGISTER.md).

This directory is the readable account of the StitchReaperOS / Vera Bishop /
QAZ estate. It exists because the project's knowledge is real but scattered across
42 control documents, 11 academy docs, 5 Vera docs, two frozen snapshots, a Drive
corpus, a Notion workspace and a raw intake folder — and a reader cannot tell from
any one of those what is true today.

**The rule of this set:** every claim names its evidence, and where a claim cannot
be checked, it says so. A volume that guesses is worse than a volume that is
missing.

## How to read it

| If you want to know | Read |
|---|---|
| What to do next, and in what order | [documentation/00_MASTER_PLAN.md](../documentation/00_MASTER_PLAN.md) |
| What the folder structure is and why | Volume 1, Hierarchies |
| What scaffolding exists and what is missing | Volume 2, Scaffoldings |
| What the tree literally contains | Volume 3, Trees |
| Which file is where, and how big | Volume 4, Files |
| How the documents relate and overlap | Volume 5, Layerings |
| What is done, partial, untouched, blocked | Volume 6, Checklist |
| Which engine, which OS, how it installs | Volume 10, parts 7–9 |
| What the project is for | Volume 12, Mission |
| Who Vera is | Volume 13 |
| Who QAZ is | Volume 14 |
| What QAZ Academy teaches | Volume 15, 52 parts |
| Every index, catalogue, chart and gap | Volume 100 |

## Status of this set

| Volumes | Parts | State |
|---|---:|---|
| 000 | 1 | complete |
| 1 Hierarchies | 8 | complete |
| 2 Scaffoldings | 11 | complete |
| 3 Trees | 6 | generated |
| 4 Files | 8 | generated |
| 5 Layerings | 7 | complete |
| 6 Checklist | 8 | complete |
| 7 Introduction | 5 | complete |
| 8 What is done | 6 | complete |
| 9 Folder contracts | 10 | complete |
| 10 Problem solving | 9 | complete |
| 11 Truncated | 10 | complete |
| 12 Mission | 5 | complete |
| 13 Vera Bishop | 5 | complete |
| 14 QAZ | 5 | complete |
| 15 QAZ Academy | 52 | 24 generated, 28 authored |
| 100 Catalogues and indexes | 8 | generated |

Volumes 3, 4, 15.01–15.24 and 100 are **generated** and carry a banner naming the
script that produced them. Do not edit them by hand. The two generators count each
other's output, so a single pass of each is always one pass behind; one driver runs
the pair until the set stops changing:

```bash
make docs          # or: python docs/build_all.py
```

To prove the set matches the tree without touching it:

```bash
make docs-check         # local working-tree verification
make docs-check-strict  # clean Git-index verification
```

`--check` renders every part in memory, compares it byte for byte with the file
on disk, names any part that is missing or stale, and exits 1. It writes
nothing, so it cannot paper over the drift it was asked to report. Local
`make docs-check` renders the working tree and names its uncommitted tracked
inputs; CI environments automatically require a clean index. A stale generated
part, a count drift or a malformed input still fails in either mode.

### Putting a pull in

`intake/` is git-ignored, but volumes 3 and 4 and the size census count it, so a
pull written by hand leaves `make docs-check` failing on pages nobody edited.
One command writes the pull and refreshes the census in the same step:

```bash
make intake INTAKE_ARGS="--label drive_pull_2026-11-02 --archive a.zip b.zip"
```

Files keep the archive's own relative paths, byte-identical ones are left alone,
and the census is regenerated before the command returns. It then prints the
pages that moved, so they can be committed with the pull record.

Every other part is authored and carries its date.

## The three spines

The estate evolved along three independent lines, and most confusion comes from
mixing them:

1. **Drive** holds the original operating vision — a 20-layer control scaffold, the
   QAZ 3.0 charter, the Workspace5 tree, the GROK log, the novel archive.
2. **Notion** holds the learning-science layer — four catalogs, node specification,
   prerequisite graph, learner state, event ledger, eligibility rules.
3. **GitHub** holds what runs — the Academy catalog and 374 packs, the mathematics
   engine, the StitchReaperOS terminal, the Vera package, four split repositories.

The gap between them is not missing content. It is missing connective scaffolding,
which Volume 2 enumerates as G1–G12.

## Vocabulary used consistently

| Term | Means |
|---|---|
| **working tree** | the repository root, excluding the frozen snapshots |
| **snapshot** | `v0.4.0/`, `v5.2.0/` — immutable, never edited |
| **split repo** | one of the four repositories under `split_repos/`, each with its own remote |
| **control document** | a dated record under `catalog/` that states what was done and what proved it |
| **probe** | a tool under `vera_bishop/tools/` that exits non-zero when a claim is false |
| **generated** | produced by a script from the tree; cannot drift because it is recomputed |
| **authored** | written by a person; can drift, so it carries a date |

## What this set does not do

- It does not replace the control documents; it indexes and reconciles them.
- It does not claim the curriculum is correct — 374 lessons remain review candidates.
- It does not claim the Drive is fully enumerated; 6–9 further API passes remain.
- It does not contain a secret, a token or a credential, and never will.
