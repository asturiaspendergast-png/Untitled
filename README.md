# Untitled — current project and version archive

The repository root is the live working tree. The versioned folders are complete
snapshots of earlier releases; nothing is shared between them, so a regression can
be traced to the exact version that introduced it.

## Current working tree

- QAZ Academy: 4 tracks, 121 modules, 374 lessons, 373.2 learner hours.
- Tracked test functions: 1,420 in the committed tree. With local test edits and
  the untracked rig-detail tests, `make test` currently runs 1,446; the tracked
  figure is not the run count.
- Start with [`qaz_academy/README.md`](qaz_academy/README.md) for the curriculum,
  [`CONTRIBUTING.md`](CONTRIBUTING.md) for the working rules, and
  [`MASTER_ROADMAP.md`](MASTER_ROADMAP.md) for the integration plan.
- Generated evidence: [`V03.03`](docs/volumes/V03_trees/V03.03_academy_tree.md)
  counts lesson packs; [`V100.05`](docs/volumes/V100_indexes/V100.05_test_matrix.md)
  counts tracked test functions. `make docs-check` verifies both against the tree.

## Frozen release snapshots

| Folder | Release | Date | Contents |
| --- | --- | --- | --- |
| [`v0.4.0/`](v0.4.0/) | StitchReaperOS workspace v0.4.0 | 2026-10-24 | Terminal workspace, Vera Bishop limbs, Drive organisation records, v3 mathematics engine, visual-dictionary pack. |
| [`v5.2.0/`](v5.2.0/) | QAZ Academy v5.2.0 | 2026-10-25 | Everything in v0.4.0 plus the full QAZ Academy (4 tracks, 120 modules, 360 lessons), its mathematics bridge, release notes and explorer site. |

For the v5.2.0 release details, see
[`v5.2.0/qaz_academy/docs/RELEASE_NOTES_V5_2.md`](v5.2.0/qaz_academy/docs/RELEASE_NOTES_V5_2.md).

Earlier releases are never rewritten: fixes go into a new version folder, and the previous
folder stays exactly as it shipped.
