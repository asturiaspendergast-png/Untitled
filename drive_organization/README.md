# Drive organization — 2026-10-24

## What this folder is

The paperwork for one organizing pass over `asturiaspendergast@gmail.com`'s Google Drive. The Drive changes themselves are already applied; these files are the audit trail the Drive's own charter requires but that Drive's tooling cannot write (the connected Drive tools can create folders, move and rename files, but cannot author new document content).

- **[DRIVE_INVENTORY.md](DRIVE_INVENTORY.md)** — what exists at the top two levels, with IDs, and the duplicate registry. Re-read from the live tree on 2026-10-29 (5.2.35); §5 lists what moved since the 2026-10-24 capture.
- **[MASTER_INDEX_RECONCILIATION.md](MASTER_INDEX_RECONCILIATION.md)** — the two files called `MASTER_INDEX.md`, what each holds, which answers which question, and the owner actions that would fix the name collision.
- **[MIGRATION_LOG.md](MIGRATION_LOG.md)** — every folder created, rename and move, with the original parent so each one can be reversed.
- **[REVIEW_QUEUE.md](REVIEW_QUEUE.md)** — nine decisions that are the owner's to make, with the evidence and the cost of getting each wrong.

## What governed the changes

Four reference documents were found in the Drive and read before anything was touched:

| Document | Where it now lives |
|---|---|
| `AI_MULTI_DRIVE_MASTER_PLAN_ROADMAP_CHARTER_v2.0.md` | `00_CONTROL/00_CHARTER` |
| `WORKSPACE_5_FILESYSTEM_ORGANIZATION.md` | `00_CONTROL/14_MIGRATION_POLICY` |
| `WORKSPACE5_HIERARCHY_REFERENCE_AND_SCAFFOLD_GUIDE.md` | `00_CONTROL/14_MIGRATION_POLICY` |
| `MASTER_ROADMAP_AND_INDEX.md` · `KAT_MASTER_HIERARCHY_CATALOG.md` | `00_CONTROL/16_MANIFESTS` |
| `MASTER_INDEX.md` | hierarchy root (living map) |

The charter's rules that shaped this pass: preserve every source artifact; never delete or overwrite; move only when the original location is recorded; classify duplicates rather than discarding them; queue uncertainty for human review instead of guessing; keep the existing hierarchy authoritative rather than inventing a new one.

## What changed, in one paragraph

The four governance charters, two migration/architecture guides and three master indexes were pulled out of the legacy dump and the documentation folder and filed into the `StitchReaperguildOS/00_CONTROL` layers that already existed for exactly those purposes. The archive layers under `19_LEGACY_AND_ARCHIVE` (`experiments/ricehybrid`, `vera_related`, `large_dumps`, `misc`) were created per the Workspace 5 target tree, and eight legacy zips moved into them. The older of two `MASTER_INDEX.md` revisions was renamed and filed as superseded, leaving the current one as the living map. `Kat` was restored to Drive root, which is where its own index says it belongs. A trailing space was trimmed from the hierarchy folder name. Nothing was deleted; `Base` went from 47 entries to 38.

## What was deliberately not done

No project folder was moved. `VBStruct` vs `scaffolding VB` is an unresolved structural decision in the Drive's own roadmap, and `Base`'s remaining contents mix project code, novels, personal legal documents and unfinished references. Guessing at those would have been the destructive move, not the careful one. See [REVIEW_QUEUE.md](REVIEW_QUEUE.md) R-01 and R-02.

Nothing below the administrative layer was enumerated. No claim of completeness is made for `VBProject` 00–19, `VBStruct`, `QAZ Academy`, `QUARANTINE` or `BOOK_NOVEL`.

## The inventory is no longer a snapshot copy

Three of the five files here are byte-identical to `v0.4.0/` and `v5.2.0/`.
`DRIVE_INVENTORY.md` and this README are not, and deliberately so: S46 asked for
the inventory to be refreshed, so it was re-read from the Drive on 2026-10-29, and
this README then had to say so. Both digests are re-recorded in `PROVENANCE.json`
with the reason attached. `make drive` verifies
the current bytes, not the 2026-10-24 ones. A record that kept the old hash would
have passed while describing a tree that no longer exists.

## One correction worth knowing about

Renaming the superseded index through the v2 metadata-patch tool also trashed the file as an unrequested side effect. It was caught in the tool response, restored, and verified untrashed within seconds. A post-pass search confirmed zero files in trash. Future renames should use the v3 update tool.
