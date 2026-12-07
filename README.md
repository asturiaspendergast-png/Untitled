# Untitled — current project and version archive

The repository root is the live working tree. The versioned folders are complete
snapshots of earlier releases; nothing is shared between them, so a regression can
be traced to the exact version that introduced it.

## Current working tree

- QAZ Academy: 4 tracks, 121 modules, 374 lessons, 373.2 learner hours.
- Core test baseline (measured 2026-12-04): `make test` runs **1,464** — Vera 718,
  StitchRIP 533, QAZ 200, docs 13. The frozen `v5.2.0` snapshot keeps its own
  historical counts.
- Linux suite: `make -C linux check` runs **192** (190 pass, 2 skipped without
  Playwright). With UE5's 83 the combined total is **1,739 run (1,732 pass,
  7 skipped)**.
- Start with [`documentation/00_MASTER_PLAN.md`](documentation/00_MASTER_PLAN.md)
  for the order of work, [`qaz_academy/README.md`](qaz_academy/README.md) for the
  curriculum, and [`CONTRIBUTING.md`](CONTRIBUTING.md) for the working rules.
- Application audit and migration registry: [`applications/README.md`](applications/README.md)
  records which applications are approved for later migration and which are still incomplete.
- Consolidated plan: [`documentation/`](documentation/README.md) is the single
  planning source — OS-first order, per-project roadmaps, 580-item embellishment
  backlog and a verifier (`make plan-check`). [`MASTER_ROADMAP.md`](MASTER_ROADMAP.md)
  is historical (v1.0, kept as evidence).
- Generated evidence: [`V03.03`](docs/volumes/V03_trees/V03.03_academy_tree.md)
  counts lesson packs; [`V100.05`](docs/volumes/V100_indexes/V100.05_test_matrix.md)
  counts tracked test functions. `make docs-check` verifies both against the tree.
- UE5 migration scaffold: [`ue5/`](ue5/README.md) records the PC-first decision,
  keeps the approved Godot shell as frozen reference/evidence, and states the
  unverified conditions and fallback. It is source-only; no UE5 build exists.

## Frozen release snapshots

| Folder | Release | Date | Contents |
| --- | --- | --- | --- |
| [`v0.4.0/`](v0.4.0/) | StitchReaperOS workspace v0.4.0 | 2026-10-24 | Terminal workspace, Vera Bishop limbs, Drive organisation records, v3 mathematics engine, visual-dictionary pack. |
| [`v5.2.0/`](v5.2.0/) | QAZ Academy v5.2.0 | 2026-10-25 | Everything in v0.4.0 plus the full QAZ Academy (4 tracks, 120 modules, 360 lessons), its mathematics bridge, release notes and explorer site. |

For the v5.2.0 release details, see
[`v5.2.0/qaz_academy/docs/RELEASE_NOTES_V5_2.md`](v5.2.0/qaz_academy/docs/RELEASE_NOTES_V5_2.md).

Earlier releases are never rewritten: fixes go into a new version folder, and the previous
folder stays exactly as it shipped.
