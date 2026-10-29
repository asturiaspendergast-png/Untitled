# Drive pull, 2026-10-29 — eight archives diffed against this tree

The pull list in `drive_organization/VERA_FILES_INDEX.md` ranked fifteen archives as not
re-downloadable. Eight were fetched and compared **before** anything was adopted, and the
comparison changes the ranking: **4 of the eight were already here in full.**

Every file was matched by basename against the 6,181 files in this tree. Only names with no
counterpart were extracted, into `intake/drive_pull_2026-10-29/` — 231 files, unreviewed.

| Archive | Files | "Already here" (by basename) | New | Artifacts skipped |
|---|---|---|---|---|
| `QAZ_v1_7_Key_Recovery_AntiRollback_Storage_and_Metadata_Migration` | 77 | 2 | 75 | 0 |
| `QAZ_v2_1_Computing_IT_Curriculum_Build` | 51 | 48 | 0 | 3 |
| `QAZ_v2_3_CI02_Programming_Complete_Lesson_Pack` | 33 | 3 | 30 | 0 |
| `StitchReaperguildOS_VeraBridge_0_6_1` | 338 | 245 | 93 | 0 |
| `VERA_BISHOP_BUILD_211_RUNTIME_KERNEL` | 226 | 226 | 0 | 0 |
| `VERA_FULL_REVIEWED_SCRIPT_BUNDLE` | 435 | 223 | 0 | 212 |
| `Vera_Bishop_Codex_Mobius_0.1.0` | 30 | 30 | 0 | 0 |
| `vera_remaining_66_files` | 67 | 34 | 33 | 0 |

## What each one turned out to be

**Already mirrored — nothing to pull.** `VERA_BISHOP_BUILD_211_RUNTIME_KERNEL` (226 of 226
present) and `Vera_Bishop_Codex_Mobius_0.1.0` (30 of 30) are this repository's own
content, zipped. So is `QAZ_v2_1_Computing_IT_Curriculum_Build` (48 of 51); its three absent files are
`.pyc` bytecode. All three come off the pull list.

**A bundle of compiled output.** `VERA_FULL_REVIEWED_SCRIPT_BUNDLE` holds 435 files, 212 of them
`.pyc` beside the `.py` they were built from. The sources are already here; the bytecode is
worth nothing and was skipped.

**Genuinely new — the reason to keep pulling.**

- `QAZ_v1_7_Key_Recovery_AntiRollback_Storage_and_Metadata_Migration` — 75 of 77 files absent: the
  `qaz_v1_7_package` with key lifecycle, storage permissions, governance contracts and the
  v1.6 architecture plan. None of the QAZ storage and key-recovery line is in this tree.
- `QAZ_v2_3_CI02_Programming_Complete_Lesson_Pack` — 30 of 33 absent: lesson specifications, question
  bank, practice workbook, instructor answer guide, gap register, external source register,
  release manifest and the v2.3 explorer.
- `StitchReaperguildOS_VeraBridge_0_6_1` — 93 of 338 absent, including four ADRs
  (`0001-android-host-first` … `0004-vera-capability-broker`), the architecture baseline,
  dependency rules, module map and 18 Kotlin files of the host.
- `vera_remaining_66_files` — 33 of 67 absent, all generated variants
  (`types__variant_b_VP69.py`, `configuration__variant_a_VP48.py`): a scored variant pack,
  not duplicates wearing different names.

## What this does not settle

`Vera stuff.zip` is not in this pull. It stays sealed for the reasons recorded in the index:
the download stage refuses 5.2 GiB, and the file is not anonymously readable. Nothing here
speaks to its contents.

Nothing extracted has been read, judged or adopted. It sits in `intake/` with each source
archive's md5 in `PROVENANCE.json`, so a later pass can tell what came from where.

## Correction, same day — the selection rule was basename-only

"Only names with no counterpart were extracted" is true, and it is also the defect:
a counterpart meant a file with the same *basename* anywhere in the tree. So
`android-library/README.md` was dropped because 42 other `README.md` files exist,
`android-library/storage/src/main/AndroidManifest.xml` because
`android_host/android/AndroidManifest.xml` exists, and
`integrations/vera_legacy_v4_7/source/core/brain.py` because
`drive_dl/restored_core/brain.py` exists.

The first two are named by the QAZ package's own SHA-256 manifest, which therefore
cannot verify them. The third makes `test_vera_cli` fail with
`ModuleNotFoundError: No module named 'core.brain'`.

**231 is a lower bound, not a count of what is absent here.** For VeraBridge, 245 files
were treated as already present on the strength of a shared basename alone.
`catalog/INTAKE_2026-10-29_TRIAGE.md` records what was run.

## Resolved, same day — re-pulled by relative path

Both archives were re-fetched by file id and matched the md5s in `PROVENANCE.json`
exactly, then matched against the tree by relative path: QAZ gained **2** files (77/77
present) and VeraBridge gained **245** (338/338), with **0 content mismatches** in
either. Of those 245, 128 are byte-identical to a file already elsewhere in the tree
and 117 were genuinely absent. Both packages' own manifests now verify completely —
76/76 and 336/336, exit 0 — and both suites pass: 235 tests for QAZ, 11 for
VeraBridge. The three files named above are among the restored. `intake/` is
gitignored, so the files stay on disk and this note is the tracked record.

## The six, audited by content

The other six archives were checked entry by entry against the tree and against
`intake/`, by digest rather than by name: **842 entries, 223 packaging artifacts,
537 matched in the tree, 82 already under `intake/`, 0 absent.** Nothing needed
restoring, so "already here" holds for all six.

[catalog/INTAKE_2026-10-29_SIX_ARCHIVES.md](INTAKE_2026-10-29_SIX_ARCHIVES.md)
holds the per-archive table, the pinned archive digests, and one correction: all
537 tree matches live under `v5.2.0/`, and `vera_remaining_66_files` is
duplicates of that extract rather than the "scored variant pack" described
above.
